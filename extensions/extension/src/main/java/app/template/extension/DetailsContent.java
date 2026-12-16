package app.template.extension;

import android.animation.LayoutTransition;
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
import android.view.ViewTreeObserver;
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
    private static final String SLOT_TAG = "subscribe-slot";
    /** Both button rows share this width (dp), so their edges line up. */
    private static final int BLOCK_WIDTH = 440;
    private static final int CAPSULE_HEIGHT = 44;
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
            View existing = host.findViewWithTag(COLUMN_TAG);
            final Column column = existing instanceof Column ? (Column) existing : build(root, (ViewGroup) host);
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
        } catch (Throwable t) {
            problem(root.getContext(), "apply", t);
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
        private final View[] hidden = new View[HIDDEN.length];
        private boolean guardOn;
        private ViewTreeObserver guardObserver;
        View subscribe;
        View subscribeSlot;

        /** The app shows some old views again after a like, a dislike or a rebind: hide them before the frame is drawn. */
        private final ViewTreeObserver.OnPreDrawListener guard = new ViewTreeObserver.OnPreDrawListener() {
            @Override
            public boolean onPreDraw() {
                try {
                    boolean hid = hideOldViews();
                    boolean kept = keepSubscribeSlot();
                    return !(hid || kept);
                } catch (Throwable t) {
                    return true;
                }
            }
        };

        Column(Context context) {
            super(context);
        }

        /** Hides the app's old views again. True when one of them had come back. */
        boolean hideOldViews() {
            boolean changed = false;
            for (int i = 0; i < HIDDEN.length; i++) {
                if (hidden[i] == null || !hidden[i].isAttachedToWindow()) hidden[i] = byName(root, HIDDEN[i]);
                View v = hidden[i];
                if (v == null) continue;
                // Stage 20: GONE alone was not enough (old views flashed after a like). Each old view is also
                // 1 px, without margins and fully transparent, so even if the app shows it, nothing can be seen.
                ViewGroup.LayoutParams lp = v.getLayoutParams();
                if (lp != null && (lp.width != 1 || lp.height != 1)) {
                    lp.width = 1;
                    lp.height = 1;
                    if (lp instanceof ViewGroup.MarginLayoutParams) {
                        ((ViewGroup.MarginLayoutParams) lp).setMargins(0, 0, 0, 0);
                    }
                    v.setLayoutParams(lp);
                    changed = true;
                }
                if (v.getAlpha() != 0f) v.setAlpha(0f);
                if (v.getVisibility() != View.GONE) {
                    v.setVisibility(View.GONE);
                    changed = true;
                }
            }
            return changed;
        }

        /**
         * The app hides the subscribe view while it sends the request and shows it again after. Its slot in the
         * second row stays reserved once the view has been shown, so the trailer capsule does not jump into it.
         * A page where the app never shows it (a movie) keeps the slot closed.
         */
        boolean keepSubscribeSlot() {
            if (subscribe == null || subscribeSlot == null) return false;
            if (subscribe.getVisibility() == View.VISIBLE && subscribeSlot.getVisibility() != View.VISIBLE) {
                subscribeSlot.setVisibility(View.VISIBLE);
                return true;
            }
            return false;
        }

        @Override
        protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            try {
                if (!guardOn && root != null) {
                    guardObserver = getViewTreeObserver();
                    guardObserver.addOnPreDrawListener(guard);
                    guardOn = true;
                }
            } catch (Throwable ignored) {
            }
        }

        @Override
        protected void onDetachedFromWindow() {
            super.onDetachedFromWindow();
            try {
                if (guardOn && guardObserver != null && guardObserver.isAlive()) {
                    guardObserver.removeOnPreDrawListener(guard);
                }
                guardObserver = null;
            } catch (Throwable ignored) {
            }
            guardOn = false;
        }

        void refresh() {
            hideOldViews();
            keepSubscribeSlot();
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
        if (play == null) return null;
        Context context = root.getContext();

        final Column column = new Column(context);
        column.root = root;
        column.setTag(COLUMN_TAG);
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

        // The column goes in first. After that every part is moved on its own, so one failure
        // cannot take the other buttons with it, and the error is written on the debug panel.
        host.addView(column, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // Both button rows live in one block of a fixed width, so their edges line up.
        LinearLayout block = new LinearLayout(context);
        block.setOrientation(LinearLayout.VERTICAL);
        column.addView(block, params(dp(context, BLOCK_WIDTH), ViewGroup.LayoutParams.WRAP_CONTENT,
                dp(context, 16)));

        LinearLayout actions = new LinearLayout(context);
        actions.setGravity(Gravity.CENTER_VERTICAL);
        block.addView(actions, params(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 0));
        try {
            actions.addView(playButton(context, play), weighted(0, dp(context, 48), 1f));
        } catch (Throwable t) {
            problem(context, "play button", t);
        }
        try {
            View heart = findHeart(root);
            if (heart == null) {
                problem(context, "favourite heart not found", null);
            } else {
                try {
                    styleHeart(context, heart);
                } catch (Throwable t) {
                    problem(context, "heart style", t);
                }
                detach(heart);
                actions.addView(heart, circleParams(context));
            }
        } catch (Throwable t) {
            problem(context, "heart", t);
        }
        try {
            View later = byName(root, "video_info_add");
            if (later != null) {
                detach(later);
                actions.addView(laterCircle(context, later), circleParams(context));
            }
        } catch (Throwable t) {
            problem(context, "watch later", t);
        }
        try {
            final View button = byName(root, "video_info_download");
            if (button != null) {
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
        } catch (Throwable t) {
            problem(context, "download", t);
        }
        try {
            block.addView(secondRow(context, root), params(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT, dp(context, 10)));
        } catch (Throwable t) {
            problem(context, "likes row", t);
        }
        try {
            column.subscribe = byName(root, "video_info_subscribe");
            column.subscribeSlot = column.findViewWithTag(SLOT_TAG);
        } catch (Throwable t) {
            problem(context, "subscribe slot", t);
        }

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
        return column;
    }

    private static void problem(Context context, String what, Throwable error) {
        DebugLog.log(context, "DetailsContent " + what + (error == null ? "" : ": " + error));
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

    /**
     * Second row: likes and dislikes, the trailer and the subscribe view as three capsules of one height.
     * The app's own views are moved here, so their clicks and states stay. A view the app hides (a movie has
     * nothing to subscribe to) takes no room and the others share the width.
     */
    private static View secondRow(Context context, View root) {
        LinearLayout row = new LinearLayout(context);
        row.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout capsule = new LinearLayout(context);
        capsule.setGravity(Gravity.CENTER_VERTICAL);
        capsule.setBackground(capsuleShape(context));
        row.addView(capsule, weighted(0, dp(context, CAPSULE_HEIGHT), 1.3f));

        View like = byName(root, "video_info_likes");
        View dislike = byName(root, "video_info_dislikes");
        if (like != null) addVote(context, capsule, like, "like");
        if (like != null && dislike != null) {
            View line = new View(context);
            line.setBackgroundColor(0x40FFFFFF);
            capsule.addView(line, params(dp(context, 1), dp(context, 18), 0));
        }
        if (dislike != null) addVote(context, capsule, dislike, "dislike");

        View trailer = byName(root, "video_info_trailer");
        try {
            if (trailer instanceof TextView) ((TextView) trailer).setTextColor(0xFFD3D6E2);
        } catch (Throwable error) {
            problem(context, "trailer colour", error);
        }
        fixTrailerLabel(context, trailer);
        addCapsule(context, row, trailer, "trailer", 1.2f);
        addSubscribe(context, row, byName(root, "video_info_subscribe"));
        return row;
    }

    /** One of the app's own text views as a capsule of the second row. Its text, icon and state stay the app's. */
    private static void addCapsule(Context context, LinearLayout row, View view, String name, float weight) {
        if (view == null) return;
        try {
            if (view instanceof TextView) {
                TextView t = (TextView) view;
                t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
                t.setGravity(Gravity.CENTER);
                t.setMaxLines(1);
                t.setEllipsize(TextUtils.TruncateAt.END);
                t.setPadding(dp(context, 10), 0, dp(context, 10), 0);
                t.setCompoundDrawablePadding(dp(context, 6));
            }
            view.setBackground(capsuleShape(context));
        } catch (Throwable error) {
            problem(context, name + " style", error);
        }
        try {
            detach(view);
            LinearLayout.LayoutParams lp = weighted(0, dp(context, CAPSULE_HEIGHT), weight);
            lp.setMarginStart(dp(context, 8));
            row.addView(view, lp);
        } catch (Throwable error) {
            problem(context, name, error);
        }
    }

    /** The subscribe view in a slot of its own: same capsule as the others, but its width stays when the app hides it. */
    private static void addSubscribe(Context context, LinearLayout row, View view) {
        if (view == null) return;
        try {
            if (view instanceof TextView) {
                TextView t = (TextView) view;
                t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
                t.setGravity(Gravity.CENTER);
                t.setMaxLines(1);
                t.setEllipsize(TextUtils.TruncateAt.END);
                t.setPadding(dp(context, 10), 0, dp(context, 10), 0);
                t.setCompoundDrawablePadding(dp(context, 6));
            }
            view.setBackground(capsuleShape(context));
        } catch (Throwable error) {
            problem(context, "subscribe style", error);
        }
        try {
            boolean shown = view.getVisibility() == View.VISIBLE;
            detach(view);
            FrameLayout slot = new FrameLayout(context);
            slot.setTag(SLOT_TAG);
            slot.setVisibility(shown ? View.VISIBLE : View.GONE);
            slot.addView(view, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            LinearLayout.LayoutParams lp = weighted(0, dp(context, CAPSULE_HEIGHT), 1f);
            lp.setMarginStart(dp(context, 8));
            row.addView(slot, lp);
        } catch (Throwable error) {
            problem(context, "subscribe", error);
        }
    }

    /** The trailer label loses the word "مشاهدة" and keeps only "الإعلان"; the app's own text stays the source. */
    private static void fixTrailerLabel(Context context, View trailer) {
        if (!(trailer instanceof TextView)) return;
        try {
            final TextView t = (TextView) trailer;
            cutTrailerPrefix(t);
            t.addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                }

                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {
                }

                @Override
                public void afterTextChanged(Editable s) {
                    t.post(new Runnable() {
                        @Override
                        public void run() {
                            cutTrailerPrefix(t);
                        }
                    });
                }
            });
        } catch (Throwable e) {
            problem(context, "trailer label", e);
        }
    }

    private static void cutTrailerPrefix(TextView t) {
        String prefix = "\u0645\u0634\u0627\u0647\u062F\u0629";
        String value = t.getText().toString().trim();
        if (value.startsWith(prefix) && value.length() > prefix.length()) {
            t.setText(value.substring(prefix.length()).trim());
        }
    }

    private static GradientDrawable capsuleShape(Context context) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(0x2EFFFFFF);
        shape.setCornerRadius(dp(context, CAPSULE_HEIGHT / 2));
        return shape;
    }

    private static void addVote(Context context, LinearLayout capsule, View vote, String name) {
        try {
            if (vote instanceof TextView) {
                final TextView t = (TextView) vote;
                t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
                t.setGravity(Gravity.CENTER);
                t.setPadding(dp(context, 8), 0, dp(context, 8), 0);
                t.setCompoundDrawablePadding(dp(context, 6));
            }
        } catch (Throwable e) {
            problem(context, name + " style", e);
        }
        try {
            detach(vote);
            capsule.addView(vote, weighted(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
        } catch (Throwable e) {
            problem(context, name, e);
            return;
        }
        try {
            if (vote instanceof TextView) {
                final TextView t = (TextView) vote;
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
        } catch (Throwable e) {
            problem(context, name + " number", e);
        }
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

    /**
     * The app's own "watch later" view inside a circle. Its picture is a drawable above the (hidden) label,
     * and a TextView always draws such a picture at its top edge. So the view is sized to the picture and the
     * circle centres it, whatever the picture is (plus, or the tick once it is added).
     */
    private static View laterCircle(Context context, final View later) {
        FrameLayout circle = new FrameLayout(context);
        circle.setBackground(circle(0x2EFFFFFF));
        try {
            later.setBackground(null);
            if (later instanceof TextView) {
                TextView t = (TextView) later;
                t.setTextSize(TypedValue.COMPLEX_UNIT_PX, 0f);
                t.setGravity(Gravity.CENTER);
                t.setPadding(0, 0, 0, 0);
                t.setCompoundDrawablePadding(0);
            }
        } catch (Throwable error) {
            problem(context, "watch later style", error);
        }
        circle.addView(later, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));
        circle.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                later.performClick();
            }
        });
        return circle;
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

    private static LinearLayout.LayoutParams weighted(int width, int height, float weight) {
        return new LinearLayout.LayoutParams(width, height, weight);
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

    /**
     * Takes a view out of its place. A view that is playing an animation or a layout transition stays
     * attached to its old parent after removeView, so those are stopped first.
     */
    private static void detach(View v) {
        if (!(v.getParent() instanceof ViewGroup)) return;
        ViewGroup group = (ViewGroup) v.getParent();
        v.clearAnimation();
        v.animate().cancel();
        group.endViewTransition(v);
        LayoutTransition transition = group.getLayoutTransition();
        if (transition != null) group.setLayoutTransition(null);
        group.removeView(v);
        group.endViewTransition(v);
        if (transition != null) group.setLayoutTransition(transition);
        if (v.getParent() != null) {
            throw new IllegalStateException("still inside " + v.getParent().getClass().getName());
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
