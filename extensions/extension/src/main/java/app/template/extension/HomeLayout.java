package app.template.extension;

import android.content.Context;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.DisplayMetrics;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.Locale;
import java.util.WeakHashMap;

/**
 * Home page layout for tablets: a taller banner with a gradient, title, description and a watch button
 * at the bottom, no top bar, and bigger poster cards.
 * Sizes are worked out from the screen, so portrait and landscape both work.
 */
@SuppressWarnings("unused")
public final class HomeLayout {
    /** Landscape: the banner takes this part of the screen height. */
    private static final float BANNER_LANDSCAPE_HEIGHT_FRACTION = 0.5f;
    /** Portrait: the banner height is this part of the screen width (9 / 16). */
    private static final float BANNER_PORTRAIT_HEIGHT_OVER_WIDTH = 9f / 16f;
    /** The banner text block takes this part of the screen width. */
    private static final float BANNER_TEXT_WIDTH_LANDSCAPE = 0.5f;
    private static final float BANNER_TEXT_WIDTH_PORTRAIT = 0.88f;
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
     * Banner design: a dark gradient from the bottom, and the app's own title and description moved into a
     * block at the bottom start, with our own watch button under them. The app's views are reused, so its
     * data binding keeps working; our button presses the app's own button. The title and description only
     * show when they have text.
     */
    private static void styleBanner(View root) {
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
            boolean landscape = isLandscape(context);

            TextView title = (TextView) titleView;
            TextView description = (TextView) descView;
            // Read the button text before it leaves the screen.
            View watch = buildWatchButton(context, original);
            detach(title);
            detach(description);
            detach(original);

            title.setSingleLine(false);
            title.setMaxLines(2);
            title.setEllipsize(TextUtils.TruncateAt.END);
            title.setTextSize(TypedValue.COMPLEX_UNIT_SP, landscape ? 34f : 26f);
            title.setTypeface(Typeface.DEFAULT_BOLD);
            title.setTextColor(0xFFFFFFFF);
            title.setGravity(Gravity.START);
            title.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
            title.setShadowLayer(dp(context, 6f), 0f, dp(context, 1f), 0x99000000);
            showOnlyWithText(title);

            description.setMaxLines(landscape ? 3 : 2);
            description.setEllipsize(TextUtils.TruncateAt.END);
            description.setTextSize(TypedValue.COMPLEX_UNIT_SP, landscape ? 16f : 14f);
            description.setTextColor(0xE6FFFFFF);
            description.setGravity(Gravity.START);
            description.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
            description.setShadowLayer(dp(context, 4f), 0f, dp(context, 1f), 0x99000000);
            showOnlyWithText(description);

            LinearLayout box = new LinearLayout(context);
            box.setOrientation(LinearLayout.VERTICAL);
            box.addView(title, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            LinearLayout.LayoutParams descParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            descParams.topMargin = dp(context, 8f);
            box.addView(description, descParams);
            LinearLayout.LayoutParams watchParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, dp(context, 48f));
            watchParams.topMargin = dp(context, 18f);
            box.addView(watch, watchParams);

            FrameLayout overlay = new FrameLayout(context);
            overlay.setTag(BANNER_TAG);
            overlay.setBackground(new GradientDrawable(GradientDrawable.Orientation.BOTTOM_TOP,
                    new int[]{0xF2060A12, 0x99060A12, 0x00060A12}));
            int boxWidth = Math.round(metrics.widthPixels
                    * (landscape ? BANNER_TEXT_WIDTH_LANDSCAPE : BANNER_TEXT_WIDTH_PORTRAIT));
            FrameLayout.LayoutParams boxParams = new FrameLayout.LayoutParams(
                    boxWidth, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM | Gravity.START);
            int margin = dp(context, 32f);
            boxParams.setMargins(margin, margin, margin, margin);
            overlay.addView(box, boxParams);

            group.addView(overlay, new ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        } catch (Throwable ignored) {
        }
    }

    /** Our own watch button: a pill in the app's accent color. Pressing it presses the app's own button. */
    private static View buildWatchButton(Context context, final View original) {
        CharSequence label = original instanceof TextView ? ((TextView) original).getText() : null;
        if (label == null || label.length() == 0) {
            label = "ar".equals(Locale.getDefault().getLanguage())
                    ? "\u0634\u0627\u0647\u062F \u0627\u0644\u0622\u0646" : "Watch now";
        }
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(accentColor(context));
        shape.setCornerRadius(dp(context, 24f));

        TextView button = new TextView(context);
        button.setText(label);
        button.setTextColor(0xFFFFFFFF);
        button.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f);
        button.setTypeface(Typeface.DEFAULT_BOLD);
        button.setSingleLine(true);
        button.setGravity(Gravity.CENTER);
        button.setPadding(dp(context, 24f), 0, dp(context, 24f), 0);
        button.setBackground(new RippleDrawable(ColorStateList.valueOf(0x40FFFFFF), shape, null));
        button.setClickable(true);

        int iconId = context.getResources().getIdentifier("ic_play_new", "drawable", context.getPackageName());
        if (iconId != 0) {
            try {
                Drawable icon = context.getDrawable(iconId).mutate();
                icon.setTint(0xFFFFFFFF);
                icon.setBounds(0, 0, dp(context, 20f), dp(context, 20f));
                button.setCompoundDrawablesRelative(icon, null, null, null);
                button.setCompoundDrawablePadding(dp(context, 8f));
            } catch (Throwable ignored) {
            }
        }
        button.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                original.performClick();
            }
        });
        return button;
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
