package app.template.extension;

import android.content.Context;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Canvas;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.ShapeDrawable;
import android.graphics.drawable.shapes.PathShape;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.DisplayMetrics;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.view.ViewParent;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Locale;
import java.util.WeakHashMap;

/**
 * Home page layout for tablets: a taller rounded banner with a corner shade, title, details, description
 * and a watch button, no top bar, and bigger poster cards.
 * Sizes are worked out from the screen, so portrait and landscape both work.
 */
@SuppressWarnings("unused")
public final class HomeLayout {
    /** Landscape: the banner takes this part of the screen height. */
    private static final float BANNER_LANDSCAPE_HEIGHT_FRACTION = 0.5f;
    /** Portrait: the banner height is this part of the screen width (9 / 16). */
    private static final float BANNER_PORTRAIT_HEIGHT_OVER_WIDTH = 9f / 16f;
    /** Banner card, same numbers as the HTML design (dp). */
    private static final float BANNER_SIDE_INSET_DP = 16f;
    private static final float BANNER_TOP_INSET_DP = 12f;
    private static final float BANNER_RADIUS_DP = 14f;
    private static final float BANNER_PADDING_DP = 22f;
    private static final float BANNER_TEXT_MAX_WIDTH_DP = 420f;
    private static final int BANNER_MUTED = 0xFFD3D6E2;
    private static final String VIDEO_CLASS = "com.shabakaty.cinemana.domain.models.local.VideoModel";
    /** How many poster cards are visible in a row (the last one is cut, to show the row scrolls). */
    private static final float POSTERS_LANDSCAPE = 5.5f;
    private static final float POSTERS_PORTRAIT = 3.6f;
    /** Horizontal margins of a card in the app's own layout, in dp (6 start + 10 end). */
    private static final float CARD_MARGINS_DP = 16f;
    /** Used when the app's accent color cannot be read. */
    private static final int FALLBACK_ACCENT = 0xFFC4161C;

    private static final String BANNER_TAG = "cinemana_patch_banner";

    private static final WeakHashMap<View, Boolean> HOOKED = new WeakHashMap<View, Boolean>();
    private static final WeakHashMap<View, Boolean> BARS = new WeakHashMap<View, Boolean>();

    private HomeLayout() {
    }

    private static boolean isTablet(Context context) {
        return context.getResources().getConfiguration().smallestScreenWidthDp >= 600;
    }

    private static boolean isLandscape(Context context) {
        return context.getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE;
    }

    private static int dp(Context context, float value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    /** Called when the banner (slider) gets its data. */
    public static void onSlider(final View slider) {
        try {
            Context context = slider.getContext();
            if (!isTablet(context) || !(slider instanceof ViewGroup)) return;
            hook((ViewGroup) slider, true);
            scheduleHideToolbar(slider);
        } catch (Throwable ignored) {
        }
    }

    /** Called when a row of posters is updated. */
    public static void onRow(View row) {
        try {
            Context context = row.getContext();
            if (!isTablet(context)) return;
            int id = context.getResources().getIdentifier("videos_recycler", "id", context.getPackageName());
            View recycler = id == 0 ? null : row.findViewById(id);
            if (recycler instanceof ViewGroup) hook((ViewGroup) recycler, false);
            scheduleHideToolbar(row);
        } catch (Throwable ignored) {
        }
    }

    private static void hook(final ViewGroup group, final boolean banner) {
        for (int i = 0; i < group.getChildCount(); i++) apply(group.getChildAt(i), banner);
        if (HOOKED.put(group, Boolean.TRUE) != null) return;
        group.setOnHierarchyChangeListener(new ViewGroup.OnHierarchyChangeListener() {
            @Override
            public void onChildViewAdded(View parent, View child) {
                apply(child, banner);
            }

            @Override
            public void onChildViewRemoved(View parent, View child) {
            }
        });
    }

    private static void apply(View child, boolean banner) {
        try {
            Context context = child.getContext();
            DisplayMetrics metrics = context.getResources().getDisplayMetrics();
            if (banner) {
                ViewGroup.LayoutParams lp = child.getLayoutParams();
                if (lp != null) {
                    int height = isLandscape(context)
                            ? Math.round(metrics.heightPixels * BANNER_LANDSCAPE_HEIGHT_FRACTION)
                            : Math.round(metrics.widthPixels * BANNER_PORTRAIT_HEIGHT_OVER_WIDTH);
                    if (lp.height != height) {
                        lp.height = height;
                        child.setLayoutParams(lp);
                    }
                }
                styleBanner(child);
            } else {
                // The card width comes from its poster, which has a fixed width in the app's layout.
                View thumb = byId(child, "videoThumb");
                if (thumb == null) return;
                ViewGroup.LayoutParams tp = thumb.getLayoutParams();
                if (tp == null) return;
                float visible = isLandscape(context) ? POSTERS_LANDSCAPE : POSTERS_PORTRAIT;
                int width = Math.round(metrics.widthPixels / visible - CARD_MARGINS_DP * metrics.density);
                if (tp.width != width) {
                    tp.width = width;
                    thumb.setLayoutParams(tp);
                }
            }
        } catch (Throwable ignored) {
        }
    }

    private static View byId(View root, String name) {
        Context context = root.getContext();
        int id = context.getResources().getIdentifier(name, "id", context.getPackageName());
        return id == 0 ? null : root.findViewById(id);
    }

    private static void detach(View view) {
        ViewParent parent = view.getParent();
        if (parent instanceof ViewGroup) ((ViewGroup) parent).removeView(view);
    }

    /**
     * Banner design: a rounded card, a dark shade in the bottom start corner, then title, one line of
     * details, description, a white watch button. The app's title, description and button are reused,
     * so its data binding and click handling keep working.
     */
    private static void styleBanner(final View root) {
        try {
            if (!(root instanceof ViewGroup)) return;
            ViewGroup group = (ViewGroup) root;
            if (group.findViewWithTag(BANNER_TAG) != null) return;
            View titleView = byId(root, "item_slider_title");
            View descView = byId(root, "item_slider_description");
            View original = byId(root, "item_slider_watch_now");
            if (!(titleView instanceof TextView) || !(descView instanceof TextView) || original == null) return;

            Context context = root.getContext();
            DisplayMetrics metrics = context.getResources().getDisplayMetrics();

            final TextView title = (TextView) titleView;
            final TextView description = (TextView) descView;
            View watch = buildWatchButton(context, original);
            detach(title);
            detach(description);
            detach(original);

            styleText(title, 28f, 0xFFFFFFFF, 2);
            title.setTypeface(Typeface.DEFAULT_BOLD);
            showOnlyWithText(title);

            styleText(description, 14f, BANNER_MUTED, 2);
            description.setLineSpacing(0f, 1.25f);
            showOnlyWithText(description);

            final LinearLayout meta = new LinearLayout(context);
            meta.setOrientation(LinearLayout.HORIZONTAL);
            meta.setGravity(Gravity.CENTER_VERTICAL);

            LinearLayout box = new LinearLayout(context);
            box.setOrientation(LinearLayout.VERTICAL);
            box.addView(title, rowParams(context, ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 0f));
            box.addView(meta, rowParams(context, ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 4f));
            box.addView(description, rowParams(context, ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 8f));
            box.addView(watch, rowParams(context, ViewGroup.LayoutParams.WRAP_CONTENT, dp(context, 44f), 16f));

            FrameLayout overlay = new FrameLayout(context);
            overlay.setTag(BANNER_TAG);
            overlay.addView(new CornerShade(context), new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

            int side = dp(context, BANNER_SIDE_INSET_DP + BANNER_PADDING_DP);
            int width = Math.min(dp(context, BANNER_TEXT_MAX_WIDTH_DP), metrics.widthPixels - 2 * side);
            FrameLayout.LayoutParams boxParams = new FrameLayout.LayoutParams(
                    width, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM | Gravity.START);
            boxParams.setMargins(side, 0, side, dp(context, BANNER_PADDING_DP));
            overlay.addView(box, boxParams);

            group.addView(overlay, new ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            roundCorners(root);

            // The banner views are reused for other videos: refresh the details when the title changes.
            final Runnable refresh = new Runnable() {
                @Override
                public void run() {
                    try {
                        fillMeta(root, meta);
                    } catch (Throwable ignored) {
                    }
                }
            };
            title.addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                }

                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {
                }

                @Override
                public void afterTextChanged(Editable s) {
                    meta.post(refresh);
                }
            });
            meta.post(refresh);
        } catch (Throwable ignored) {
        }
    }

    private static void styleText(TextView view, float sp, int color, int lines) {
        view.setSingleLine(false);
        view.setMaxLines(lines);
        view.setEllipsize(TextUtils.TruncateAt.END);
        view.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        view.setTextColor(color);
        view.setGravity(Gravity.START);
        view.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
    }

    private static LinearLayout.LayoutParams rowParams(Context context, int width, int height, float topDp) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(width, height);
        params.topMargin = dp(context, topDp);
        return params;
    }

    /** Clips the banner page to a rounded card. The image keeps the app's own scaling. */
    private static void roundCorners(View root) {
        root.setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View view, Outline outline) {
                Context context = view.getContext();
                int side = dp(context, BANNER_SIDE_INSET_DP);
                outline.setRoundRect(side, dp(context, BANNER_TOP_INSET_DP),
                        view.getWidth() - side, view.getHeight(), dp(context, BANNER_RADIUS_DP));
            }
        });
        root.setClipToOutline(true);
    }

    /** Rating, year and first category, read from the video this banner page is bound to. */
    private static void fillMeta(View root, LinearLayout meta) throws Exception {
        meta.removeAllViews();
        Context context = root.getContext();
        Object video = boundVideo(root);
        if (video == null) return;

        String stars = text(video, "stars");
        if (stars.length() > 0 && !stars.equals("0") && !stars.equals("0.0")) {
            TextView rating = addMeta(meta, "IMDb " + stars);
            rating.setTextDirection(View.TEXT_DIRECTION_LTR);
            GradientDrawable border = new GradientDrawable();
            border.setStroke(dp(context, 1f), 0xFF6B7084);
            border.setCornerRadius(dp(context, 4f));
            rating.setBackground(border);
            rating.setPadding(dp(context, 6f), 0, dp(context, 6f), 0);
        }

        String year = text(video, "year");
        if (year.length() > 0) addMeta(meta, year);

        Object categories = value(video, "categories");
        if (categories instanceof List && !((List<?>) categories).isEmpty()) {
            Object first = ((List<?>) categories).get(0);
            if (first != null) {
                boolean english = "en".equals(Locale.getDefault().getLanguage());
                String name = text(first, english ? "enTitle" : "arTitle");
                if (name.length() > 0) addMeta(meta, name);
            }
        }
    }

    private static TextView addMeta(LinearLayout meta, String value) {
        Context context = meta.getContext();
        TextView view = new TextView(context);
        view.setText(value);
        view.setTextColor(BANNER_MUTED);
        view.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.setMarginEnd(dp(context, 10f));
        meta.addView(view, params);
        return view;
    }

    /** The app keeps the data binding of a page in a tag; the binding holds the video. */
    private static Object boundVideo(View root) throws Exception {
        Context context = root.getContext();
        int id = context.getResources().getIdentifier("dataBinding", "id", context.getPackageName());
        Object binding = id == 0 ? null : root.getTag(id);
        if (binding == null) return null;
        for (Class<?> type = binding.getClass(); type != null; type = type.getSuperclass()) {
            for (Field field : type.getDeclaredFields()) {
                if (VIDEO_CLASS.equals(field.getType().getName())) {
                    field.setAccessible(true);
                    return field.get(binding);
                }
            }
        }
        return null;
    }

    private static Object value(Object target, String name) throws Exception {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        return field.get(target);
    }

    private static String text(Object target, String name) throws Exception {
        Object result = value(target, name);
        return result == null ? "" : result.toString().trim();
    }

    /** White pill with an outlined play triangle in the accent color. Pressing it presses the app's button. */
    private static View buildWatchButton(Context context, final View original) {
        CharSequence label = original instanceof TextView ? ((TextView) original).getText() : null;
        if (label == null || label.length() == 0) {
            label = "ar".equals(Locale.getDefault().getLanguage())
                    ? "\u0634\u0627\u0647\u062F \u0627\u0644\u0622\u0646" : "Watch now";
        }
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(0xFFFFFFFF);
        shape.setCornerRadius(dp(context, 22f));

        TextView button = new TextView(context);
        button.setText(label);
        button.setTextColor(0xFF10131D);
        button.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
        button.setTypeface(Typeface.DEFAULT_BOLD);
        button.setSingleLine(true);
        button.setGravity(Gravity.CENTER);
        button.setPadding(dp(context, 22f), 0, dp(context, 22f), 0);
        button.setBackground(new RippleDrawable(ColorStateList.valueOf(0x33000000), shape, null));
        button.setClickable(true);
        button.setFocusable(true);

        int size = dp(context, 16f);
        Path triangle = new Path();
        triangle.moveTo(3f, 2f);
        triangle.lineTo(14f, 8f);
        triangle.lineTo(3f, 14f);
        triangle.close();
        ShapeDrawable icon = new ShapeDrawable(new PathShape(triangle, 16f, 16f));
        Paint paint = icon.getPaint();
        paint.setAntiAlias(true);
        paint.setColor(accentColor(context));
        paint.setStyle(Paint.Style.STROKE);
        // The path is scaled from a 16 unit box, so the stroke width is given in those units.
        paint.setStrokeWidth(2f);
        paint.setStrokeJoin(Paint.Join.ROUND);
        icon.setBounds(0, 0, size, size);
        button.setCompoundDrawablesRelative(icon, null, null, null);
        button.setCompoundDrawablePadding(dp(context, 8f));

        button.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                original.performClick();
            }
        });
        return button;
    }

    /** An oval shade centred on the bottom start corner of the card. */
    private static final class CornerShade extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        CornerShade(Context context) {
            super(context);
            paint.setShader(new RadialGradient(0f, 0f, 1f,
                    new int[]{0xF70C1220, 0xF70C1220, 0xBF0C1220, 0x000C1220},
                    new float[]{0f, 0.35f, 0.65f, 1f}, Shader.TileMode.CLAMP));
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float inset = dp(getContext(), BANNER_SIDE_INSET_DP);
            float cardWidth = getWidth() - 2f * inset;
            boolean rtl = getLayoutDirection() == View.LAYOUT_DIRECTION_RTL;
            float radiusX = cardWidth * 1.1f;
            float radiusY = getHeight() * 0.98f;
            if (radiusX <= 0f || radiusY <= 0f) return;
            canvas.save();
            canvas.translate(rtl ? getWidth() - inset : inset, getHeight());
            canvas.scale(radiusX, radiusY);
            canvas.drawRect(-getWidth() / radiusX, -getHeight() / radiusY,
                    getWidth() / radiusX, 0f, paint);
            canvas.restore();
        }
    }

    private static int accentColor(Context context) {
        try {
            int id = context.getResources().getIdentifier("colorAccent", "color", context.getPackageName());
            if (id != 0) return context.getColor(id);
        } catch (Throwable ignored) {
        }
        return FALLBACK_ACCENT;
    }

    /** The app fills these texts itself; show them only when there is something to show. */
    private static void showOnlyWithText(final TextView view) {
        view.setVisibility(view.getText() != null && view.getText().length() > 0 ? View.VISIBLE : View.GONE);
        view.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                view.setVisibility(s != null && s.length() > 0 ? View.VISIBLE : View.GONE);
            }
        });
    }

    /** The view is bound before it is added to the screen, so the bar is looked up once it is attached. */
    private static void scheduleHideToolbar(final View start) {
        start.post(new Runnable() {
            @Override
            public void run() {
                try {
                    hideToolbar(start);
                } catch (Throwable ignored) {
                }
            }
        });
    }

    /** Removes the app bar of this screen completely, so the page starts at the top. */
    private static void hideToolbar(View start) {
        Context context = start.getContext();
        int id = context.getResources().getIdentifier("main_app_bar", "id", context.getPackageName());
        if (id == 0) return;
        ViewParent parent = start.getParent();
        while (parent instanceof View) {
            View found = ((View) parent).findViewById(id);
            if (found != null) {
                collapse(found);
                if (BARS.put(found, Boolean.TRUE) == null) {
                    found.addOnLayoutChangeListener(new View.OnLayoutChangeListener() {
                        @Override
                        public void onLayoutChange(View v, int l, int t, int r, int b,
                                                   int oldL, int oldT, int oldR, int oldB) {
                            collapse(v);
                        }
                    });
                }
                return;
            }
            parent = parent.getParent();
        }
    }

    /**
     * A hidden (gone) view keeps its old bounds, and the page stays below them. So the bar gets a height
     * of zero and is invisible, and it is collapsed again whenever the app changes it back.
     */
    private static void collapse(View bar) {
        if (bar.getVisibility() != View.INVISIBLE) bar.setVisibility(View.INVISIBLE);
        ViewGroup.LayoutParams lp = bar.getLayoutParams();
        if (lp != null && lp.height != 0) {
            lp.height = 0;
            bar.setLayoutParams(lp);
        }
    }
}
