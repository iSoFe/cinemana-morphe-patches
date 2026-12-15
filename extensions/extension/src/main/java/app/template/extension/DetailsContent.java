package app.template.extension;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.ShapeDrawable;
import android.graphics.drawable.shapes.PathShape;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * Details page, tablet landscape: one column at the start side of the hero with the title logo, info line,
 * category chips, description and the three actions. The app's own views stay the source of the texts and
 * do the clicks, so its logic keeps working.
 */
final class DetailsContent {

    private static final String TMDB_KEY = "ca5b3d61e09a8f6ce14e5d1c10bffc83";
    private static final String PREFS = "cinemana_tmdb_logo";
    private static final String COLUMN_TAG = "details-column";
    /** View.setTag key (needs an app-style id): keeps our column on the page root even if the page drops it. */
    private static final int COLUMN_KEY = 0x7f7f0c01;
    private static final String[] HIDDEN = {
            "video_info_views", "video_info_dot_separator5", "video_info_imdb_rating", "video_info_year",
            "video_info_dot_separator6", "video_info_categories", "video_info_dot_separator7",
            "video_info_duration", "season_and_episode_txt", "video_info_play_button",
            "video_info_download_text", "video_info_description",
            "video_info_parental_rating", "imageView6", "likes_dislikes"};

    private DetailsContent() {
    }

    static void apply(final View root, String imdb, String kind, String title, String story) {
        try {
            View host = byName(root, "video_info_top_actions");
            if (!(host instanceof ViewGroup)) return;
            Context context = root.getContext();
            View existing = host.findViewWithTag(COLUMN_TAG);
            Column column = existing instanceof Column ? (Column) existing : null;
            DebugLog.log(context, "apply: root=" + System.identityHashCode(root)
                    + " host=" + System.identityHashCode(host) + " column=" + (column != null ? "found" : "none"));
            if (column == null) {
                Object kept = root.getTag(COLUMN_KEY);
                if (kept instanceof Column) {
                    // The page dropped our column. It still holds the app's own buttons, so put the same one back.
                    column = (Column) kept;
                    detach(column);
                    ((ViewGroup) host).addView(column, new ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
                    DebugLog.log(context, "column: put back");
                    report(column, root);
                } else {
                    column = build(root, (ViewGroup) host);
                    DebugLog.log(context, "column: built " + (column != null));
                }
            }
            if (column == null) return;
            if (title != null) column.titleText.setText(title);
            if (story != null && story.trim().length() > 0) column.story = story.trim();
            column.refresh();
            if (imdb != null && !imdb.equals(column.imdb)) {
                column.imdb = imdb;
                column.logo.setImageDrawable(null);
                column.logo.setVisibility(View.GONE);
                column.titleText.setVisibility(View.VISIBLE);
                loadLogo(column, imdb, kind);
            }
        } catch (Throwable ignored) {
        }
    }

    /** The column and the app views it mirrors. */
    private static final class Column extends LinearLayout {
        View root;
        ImageView logo;
        TextView titleText;
        TextView info;
        LinearLayout chips;
        TextView description;
        String imdb;
        String story;
        String shownCategories;

        Column(Context context) {
            super(context);
        }

        void refresh() {
            for (String name : HIDDEN) {
                View v = byName(root, name);
                if (v != null && v.getVisibility() != View.GONE) v.setVisibility(View.GONE);
            }
            StringBuilder line = new StringBuilder();
            String rating = textOf(root, "video_info_imdb_rating");
            if (rating.length() > 0) line.append("\u2066\u2605 ").append(rating).append("\u2069");
            add(line, textOf(root, "video_info_year"));
            add(line, textOf(root, "season_and_episode_txt"));
            info.setText(line);

            String categories = textOf(root, "video_info_categories");
            if (!categories.equals(shownCategories)) {
                shownCategories = categories;
                chips.removeAllViews();
                int count = 0;
                for (String part : categories.split("[|,\u060C]")) {
                    String name = part.trim();
                    if (name.length() == 0 || count++ >= 4) continue;
                    chips.addView(chip(getContext(), name));
                }
            }
            // The full story from the video itself: the app's view only holds a shortened one.
            String full = story != null ? story : textOf(root, "video_info_description");
            description.setText(full);
            description.setVisibility(full.length() == 0 ? View.GONE : View.VISIBLE);
        }

        private static void add(StringBuilder line, String part) {
            if (part.length() == 0) return;
            if (line.length() > 0) line.append("     ");
            line.append(part);
        }
    }

    private static Column build(final View root, ViewGroup host) {
        final View play = byName(root, "video_info_play_button");
        View later = byName(root, "video_info_add");
        View download = byName(root, "video_info_download");
        if (play == null) return null;
        Context context = root.getContext();

        final Column column = new Column(context);
        column.root = root;
        column.setTag(COLUMN_TAG);
        root.setTag(COLUMN_KEY, column);
        // Debug: if the page removes the column, show which code did it (first three times).
        column.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            private int shown;

            @Override
            public void onViewAttachedToWindow(View v) {
            }

            @Override
            public void onViewDetachedFromWindow(View v) {
                if (shown++ >= 3) return;
                try {
                    StackTraceElement[] trace = new Throwable().getStackTrace();
                    StringBuilder sb = new StringBuilder("column detached by:");
                    int count = 0;
                    for (int i = 0; i < trace.length && count < 6; i++) {
                        String cls = trace[i].getClassName();
                        String method = trace[i].getMethodName();
                        if (cls.startsWith("app.template.extension") || method.contains("DetachedFromWindow")) continue;
                        sb.append(' ').append(cls.substring(cls.lastIndexOf('.') + 1)).append('.').append(method);
                        count++;
                    }
                    DebugLog.log(v.getContext(), sb.toString());
                } catch (Throwable ignored) {
                }
            }
        });
        column.setOrientation(LinearLayout.VERTICAL);
        column.setPaddingRelative(dp(context, 16), 0, dp(context, 16), dp(context, 8));

        column.logo = new ImageView(context);
        column.logo.setAdjustViewBounds(true);
        column.logo.setMaxWidth(dp(context, 340));
        column.logo.setMaxHeight(dp(context, 96));
        column.logo.setScaleType(ImageView.ScaleType.FIT_START);
        column.logo.setVisibility(View.GONE);
        column.addView(column.logo, params(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0));

        column.titleText = text(context, 36f, 0xFFFFFFFF, 2);
        column.titleText.setTypeface(Typeface.DEFAULT_BOLD);
        column.addView(column.titleText, params(dp(context, 520), ViewGroup.LayoutParams.WRAP_CONTENT, 0));

        column.info = text(context, 14f, 0xFFD3D6E2, 1);
        column.addView(column.info, params(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(context, 10)));

        column.chips = new LinearLayout(context);
        column.addView(column.chips, params(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(context, 10)));

        column.description = text(context, 15f, 0xFFD3D6E2, Integer.MAX_VALUE);
        column.description.setEllipsize(null);
        column.description.setLineSpacing(0f, 1.2f);
        column.addView(column.description, params(dp(context, 520), ViewGroup.LayoutParams.WRAP_CONTENT,
                dp(context, 10)));

        // Attach the column first: whatever fails below, the text part stays on the page.
        host.addView(column, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout actions = new LinearLayout(context);
        actions.setGravity(Gravity.CENTER_VERTICAL);
        column.addView(actions, params(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(context, 16)));
        LinearLayout second = new LinearLayout(context);
        second.setGravity(Gravity.CENTER_VERTICAL);
        column.addView(second, params(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(context, 12)));

        // Every piece on its own: one failing piece must not take the others with it, and the panel says why.
        try {
            actions.addView(playButton(context, play), params(ViewGroup.LayoutParams.WRAP_CONTENT, dp(context, 48), 0));
        } catch (Throwable t) {
            fail(context, "play", t);
        }
        try {
            moveHeart(context, root, actions);
        } catch (Throwable t) {
            fail(context, "heart", t);
        }
        try {
            moveLater(context, later, actions);
        } catch (Throwable t) {
            fail(context, "later", t);
        }
        try {
            moveDownload(context, download, actions);
        } catch (Throwable t) {
            fail(context, "download", t);
        }
        try {
            fillSecondRow(context, root, second);
        } catch (Throwable t) {
            fail(context, "second row", t);
        }
        DebugLog.log(context, "build: later=" + (later != null) + " download=" + (download != null));

        TextWatcher watcher = new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                column.post(new Runnable() {
                    @Override
                    public void run() {
                        try {
                            column.refresh();
                        } catch (Throwable ignored) {
                        }
                    }
                });
            }
        };
        String[] watched = {"video_info_imdb_rating", "video_info_year", "video_info_categories",
                "season_and_episode_txt", "video_info_description", "video_info_parental_rating"};
        for (String name : watched) {
            View v = byName(root, name);
            if (v instanceof TextView) ((TextView) v).addTextChangedListener(watcher);
        }

        report(column, root);
        return column;
    }

    /** Debug: after the page is laid out, shows where each moved button is and how big it is. */
    private static void report(final Column column, final View root) {
        column.postDelayed(new Runnable() {
            @Override
            public void run() {
                try {
                    Context context = root.getContext();
                    String[] names = {"video_info_add", "video_info_download", "video_info_likes",
                            "video_info_dislikes", "video_info_trailer"};
                    for (String name : names) {
                        DebugLog.log(context, name.replace("video_info_", "") + ": " + describe(byName(root, name)));
                    }
                    for (int i = 0; i < column.getChildCount(); i++) {
                        View child = column.getChildAt(i);
                        if (!(child instanceof LinearLayout) || child == column.chips) continue;
                        LinearLayout row = (LinearLayout) child;
                        StringBuilder line = new StringBuilder("row" + i + ":");
                        for (int j = 0; j < row.getChildCount(); j++) {
                            line.append(' ').append(describe(row.getChildAt(j)));
                        }
                        DebugLog.log(context, line.toString());
                    }
                } catch (Throwable t) {
                    try {
                        DebugLog.log(root.getContext(), "report failed: " + t);
                    } catch (Throwable ignored) {
                    }
                }
            }
        }, 2500L);
    }

    private static String describe(View v) {
        if (v == null) return "missing";
        int vis = v.getVisibility();
        String state = vis == View.VISIBLE ? "V" : vis == View.INVISIBLE ? "I" : "G";
        String parent = v.getParent() == null ? "none" : v.getParent().getClass().getSimpleName();
        return v.getClass().getSimpleName() + "[" + state + " " + v.getWidth() + "x" + v.getHeight()
                + " in " + parent + "]";
    }

    /** Debug: what the collapsing bar holds (class, #id if it has one, ~tag), to see why the heart is not found. */
    private static String kids(View root) {
        View bar = byName(root, "video_info_collapsing_toolbar");
        if (!(bar instanceof ViewGroup)) return "no bar";
        ViewGroup group = (ViewGroup) bar;
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < group.getChildCount(); i++) {
            View c = group.getChildAt(i);
            if (i > 0) sb.append(' ');
            sb.append(c.getClass().getSimpleName());
            if (c.getId() != View.NO_ID) sb.append("#id");
            if (c.getTag() != null) sb.append('~').append(c.getTag());
        }
        return sb.toString();
    }

    /** The heart sits in the collapsing bar without an id; our own pictures there are tagged "tmdbhero". */
    private static View findHeart(View root) {
        View bar = byName(root, "video_info_collapsing_toolbar");
        if (!(bar instanceof ViewGroup)) return null;
        ViewGroup group = (ViewGroup) bar;
        for (int i = 0; i < group.getChildCount(); i++) {
            View child = group.getChildAt(i);
            Object tag = child.getTag();
            boolean ours = tag instanceof String && ((String) tag).startsWith("tmdbhero");
            if (child instanceof ImageView && child.getId() == View.NO_ID && !ours) return child;
        }
        return null;
    }

    private static void styleHeart(Context context, View heart) {
        heart.setBackground(circle(0x2EFFFFFF));
        heart.setPadding(dp(context, 12), dp(context, 12), dp(context, 12), dp(context, 12));
        if (heart instanceof ImageView) ((ImageView) heart).setScaleType(ImageView.ScaleType.FIT_CENTER);
    }

    private static void moveHeart(Context context, View root, LinearLayout actions) {
        View heart = findHeart(root);
        if (heart == null) {
            DebugLog.log(context, "heart not found; bar holds: " + kids(root));
            return;
        }
        styleHeart(context, heart);
        detach(heart);
        actions.addView(heart, circleParams(context));
    }

    private static void moveLater(Context context, View later, LinearLayout actions) {
        if (later == null) return;
        styleLater(context, later);
        detach(later);
        actions.addView(later, circleParams(context));
    }

    private static void moveDownload(Context context, View download, LinearLayout actions) {
        if (download == null) return;
        final View button = download;
        detach(button);
        FrameLayout circle = new FrameLayout(context);
        circle.setBackground(circle(0x2EFFFFFF));
        circle.addView(button, new FrameLayout.LayoutParams(dp(context, 26), dp(context, 26), Gravity.CENTER));
        circle.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                button.performClick();
            }
        });
        actions.addView(circle, circleParams(context));
    }

    /** The app's own like, dislike and trailer views, moved here so their clicks and states stay. */
    private static void fillSecondRow(Context context, View root, LinearLayout row) {
        View like = byName(root, "video_info_likes");
        View dislike = byName(root, "video_info_dislikes");

        LinearLayout capsule = new LinearLayout(context);
        capsule.setGravity(Gravity.CENTER_VERTICAL);
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(0x1FFFFFFF);
        shape.setCornerRadius(dp(context, 18));
        capsule.setBackground(shape);
        row.addView(capsule, params(ViewGroup.LayoutParams.WRAP_CONTENT, dp(context, 36), 0));

        if (like != null) {
            try {
                addVote(context, capsule, like);
            } catch (Throwable t) {
                fail(context, "like", t);
            }
        }
        if (like != null && dislike != null) {
            View line = new View(context);
            line.setBackgroundColor(0x40FFFFFF);
            capsule.addView(line, params(dp(context, 1), dp(context, 18), 0));
        }
        if (dislike != null) {
            try {
                addVote(context, capsule, dislike);
            } catch (Throwable t) {
                fail(context, "dislike", t);
            }
        }

        View trailer = byName(root, "video_info_trailer");
        if (trailer != null) {
            try {
                if (trailer instanceof TextView) {
                    TextView t = (TextView) trailer;
                    t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
                    t.setTextColor(0xFFD3D6E2);
                    t.setGravity(Gravity.CENTER_VERTICAL);
                    t.setPadding(dp(context, 8), 0, dp(context, 8), 0);
                    t.setCompoundDrawablePadding(dp(context, 6));
                }
                detach(trailer);
                LinearLayout.LayoutParams lp = params(ViewGroup.LayoutParams.WRAP_CONTENT, dp(context, 36), 0);
                lp.setMarginStart(dp(context, 12));
                row.addView(trailer, lp);
            } catch (Throwable t) {
                fail(context, "trailer", t);
            }
        }
    }

    /** Debug: one line in the panel for a piece that threw (what, the exception, where). */
    private static void fail(Context context, String what, Throwable t) {
        try {
            StackTraceElement[] trace = t.getStackTrace();
            String at = "";
            if (trace.length > 0) {
                String cls = trace[0].getClassName();
                at = " @" + cls.substring(cls.lastIndexOf('.') + 1) + "." + trace[0].getMethodName()
                        + ":" + trace[0].getLineNumber();
            }
            DebugLog.log(context, "FAIL " + what + ": " + t + at);
        } catch (Throwable ignored) {
        }
    }

    private static void addVote(Context context, LinearLayout capsule, View vote) {
        detach(vote);
        if (vote instanceof TextView) {
            final TextView t = (TextView) vote;
            t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
            t.setGravity(Gravity.CENTER);
            t.setPadding(dp(context, 14), 0, dp(context, 14), 0);
            t.setCompoundDrawablePadding(dp(context, 6));
            t.addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                }

                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {
                }

                @Override
                public void afterTextChanged(Editable s) {
                    shorten(t);
                }
            });
            shorten(t);
        }
        capsule.addView(vote, params(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT, 0));
    }

    /** 56874 becomes 56.8K. A shortened text is no longer a plain number, so this runs once per value. */
    private static void shorten(TextView view) {
        String value = view.getText().toString().trim();
        if (!value.matches("[0-9]{4,9}")) return;
        long number = Long.parseLong(value);
        long unit = number >= 1000000 ? 1000000 : 1000;
        long tenths = number * 10 / unit;
        String shortened = (tenths / 10) + (tenths % 10 == 0 ? "" : "." + (tenths % 10))
                + (unit == 1000 ? "K" : "M");
        view.setText(shortened);
    }

    /** Same style as the home banner: white pill with an outlined play triangle in the accent color. */
    private static View playButton(Context context, final View original) {
        CharSequence label = original instanceof TextView ? ((TextView) original).getText() : null;
        if (label == null || label.length() == 0) label = "\u0634\u0627\u0647\u062F \u0627\u0644\u0622\u0646";
        TextView button = text(context, 16f, 0xFF10131D, 1);
        button.setText(label);
        button.setTypeface(Typeface.DEFAULT_BOLD);
        button.setGravity(Gravity.CENTER);
        button.setPadding(dp(context, 22), 0, dp(context, 22), 0);
        GradientDrawable pill = new GradientDrawable();
        pill.setColor(0xFFFFFFFF);
        pill.setCornerRadius(dp(context, 24));
        button.setBackground(pill);

        Path triangle = new Path();
        triangle.moveTo(3f, 2f);
        triangle.lineTo(14f, 8f);
        triangle.lineTo(3f, 14f);
        triangle.close();
        ShapeDrawable icon = new ShapeDrawable(new PathShape(triangle, 16f, 16f));
        Paint paint = icon.getPaint();
        paint.setAntiAlias(true);
        paint.setColor(accent(context));
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(2f);
        paint.setStrokeJoin(Paint.Join.ROUND);
        icon.setBounds(0, 0, dp(context, 16), dp(context, 16));
        button.setCompoundDrawablesRelative(icon, null, null, null);
        button.setCompoundDrawablePadding(dp(context, 8));
        button.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                original.performClick();
            }
        });
        return button;
    }

    /** The app's own "watch later" view as a circle: its icon (and state) stays, its label is not drawn. */
    private static void styleLater(Context context, View view) {
        view.setBackground(circle(0x2EFFFFFF));
        if (view instanceof TextView) {
            TextView t = (TextView) view;
            t.setTextSize(TypedValue.COMPLEX_UNIT_PX, 0f);
            t.setGravity(Gravity.CENTER_HORIZONTAL | Gravity.TOP);
            t.setPadding(0, dp(context, 12), 0, 0);
            t.setCompoundDrawablePadding(0);
        }
    }

    private static TextView chip(Context context, String name) {
        TextView chip = text(context, 13f, 0xFFFFFFFF, 1);
        chip.setText(name);
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(0x2EFFFFFF);
        shape.setCornerRadius(dp(context, 14));
        chip.setBackground(shape);
        chip.setPadding(dp(context, 14), dp(context, 4), dp(context, 14), dp(context, 4));
        LinearLayout.LayoutParams lp = params(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 0);
        lp.setMarginEnd(dp(context, 8));
        chip.setLayoutParams(lp);
        return chip;
    }

    // ---------- title logo from TMDb: Arabic first, then English, one download ----------

    private static void loadLogo(final Column column, final String imdb, final String kind) {
        final Context app = column.getContext().getApplicationContext();
        Thread thread = new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    SharedPreferences saved = app.getSharedPreferences(PREFS, 0);
                    String path = saved.getString(imdb, null);
                    if (path == null) {
                        path = findLogo(imdb, kind);
                        if (path == null) return;
                        saved.edit().putString(imdb, path).apply();
                    }
                    byte[] data = http("https://image.tmdb.org/t/p/w500" + path);
                    final Bitmap bitmap = BitmapFactory.decodeByteArray(data, 0, data.length);
                    if (bitmap == null) return;
                    column.post(new Runnable() {
                        @Override
                        public void run() {
                            if (!imdb.equals(column.imdb)) return;
                            // A fixed height keeps a small logo from staying tiny.
                            int height = dp(app, 96);
                            int width = Math.min(dp(app, 340),
                                    height * bitmap.getWidth() / Math.max(1, bitmap.getHeight()));
                            column.logo.setLayoutParams(params(width,
                                    width * bitmap.getHeight() / Math.max(1, bitmap.getWidth()), 0));
                            column.logo.setImageBitmap(bitmap);
                            column.logo.setVisibility(View.VISIBLE);
                            column.titleText.setVisibility(View.GONE);
                        }
                    });
                } catch (Throwable ignored) {
                }
            }
        });
        thread.setDaemon(true);
        thread.start();
    }

    private static String findLogo(String imdb, String kind) throws Exception {
        JSONObject found = json("https://api.themoviedb.org/3/find/" + imdb
                + "?external_source=imdb_id&api_key=" + TMDB_KEY);
        String[] order = "1".equals(kind) ? new String[]{"movie", "tv"} : new String[]{"tv", "movie"};
        for (String type : order) {
            JSONArray results = found.optJSONArray(type + "_results");
            if (results == null || results.length() == 0) continue;
            int id = results.getJSONObject(0).getInt("id");
            JSONArray logos = json("https://api.themoviedb.org/3/" + type + "/" + id
                    + "/images?include_image_language=ar,en&api_key=" + TMDB_KEY).optJSONArray("logos");
            if (logos == null) continue;
            for (String language : new String[]{"ar", "en"}) {
                for (int i = 0; i < logos.length(); i++) {
                    JSONObject logo = logos.getJSONObject(i);
                    String path = logo.optString("file_path", "");
                    if (language.equals(logo.optString("iso_639_1")) && path.endsWith(".png")) return path;
                }
            }
        }
        return null;
    }

    private static JSONObject json(String url) throws Exception {
        return new JSONObject(new String(http(url), "UTF-8"));
    }

    private static byte[] http(String url) throws Exception {
        HttpURLConnection connection = (HttpURLConnection) new URL(url).openConnection();
        connection.setConnectTimeout(8000);
        connection.setReadTimeout(12000);
        try {
            if (connection.getResponseCode() != 200) throw new Exception("http " + connection.getResponseCode());
            InputStream in = connection.getInputStream();
            try {
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                byte[] buffer = new byte[8192];
                int read;
                while ((read = in.read(buffer)) != -1) out.write(buffer, 0, read);
                return out.toByteArray();
            } finally {
                in.close();
            }
        } finally {
            connection.disconnect();
        }
    }

    // ---------- helpers ----------

    private static TextView text(Context context, float sp, int color, int lines) {
        TextView view = new TextView(context);
        view.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        view.setTextColor(color);
        view.setMaxLines(lines);
        view.setEllipsize(TextUtils.TruncateAt.END);
        view.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
        return view;
    }

    private static LinearLayout.LayoutParams params(int width, int height, int top) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(width, height);
        lp.topMargin = top;
        return lp;
    }

    private static LinearLayout.LayoutParams circleParams(Context context) {
        LinearLayout.LayoutParams lp = params(dp(context, 48), dp(context, 48), 0);
        lp.setMarginStart(dp(context, 8));
        return lp;
    }

    private static GradientDrawable circle(int color) {
        GradientDrawable shape = new GradientDrawable();
        shape.setShape(GradientDrawable.OVAL);
        shape.setColor(color);
        return shape;
    }

    private static int accent(Context context) {
        int id = context.getResources().getIdentifier("colorAccent", "color", context.getPackageName());
        return id == 0 ? 0xFFD32020 : context.getResources().getColor(id);
    }

    private static String textOf(View root, String name) {
        View v = byName(root, name);
        CharSequence value = v instanceof TextView ? ((TextView) v).getText() : null;
        return value == null ? "" : value.toString().trim();
    }

    private static void detach(View v) {
        if (v.getParent() instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) v.getParent();
            group.removeView(v);
            // A view that is still fading out keeps its parent and cannot be added elsewhere.
            if (v.getParent() != null) {
                try {
                    group.endViewTransition(v);
                } catch (Throwable ignored) {
                }
            }
        }
    }

    /** Looks in the whole page: moved views are still under the same root. */
    private static View byName(View root, String name) {
        Context context = root.getContext();
        int id = context.getResources().getIdentifier(name, "id", context.getPackageName());
        return id == 0 ? null : root.findViewById(id);
    }

    private static int dp(Context context, int value) {
        return (int) (value * context.getResources().getDisplayMetrics().density + 0.5f);
    }
}
