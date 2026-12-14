package app.template.extension;

import android.content.Context;
import android.content.res.Configuration;
import android.util.DisplayMetrics;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;

import java.util.WeakHashMap;

/**
 * Home page layout for tablets: a taller banner, no top bar, and bigger poster cards.
 * Sizes are worked out from the screen, so portrait and landscape both work.
 */
@SuppressWarnings("unused")
public final class HomeLayout {
    /** Landscape: the banner takes this part of the screen height. */
    private static final float BANNER_LANDSCAPE_HEIGHT_FRACTION = 0.5f;
    /** Portrait: the banner height is this part of the screen width (9 / 16). */
    private static final float BANNER_PORTRAIT_HEIGHT_OVER_WIDTH = 9f / 16f;
    /** How many poster cards are visible in a row (the last one is cut, to show the row scrolls). */
    private static final float POSTERS_LANDSCAPE = 5.5f;
    private static final float POSTERS_PORTRAIT = 3.6f;
    /** Horizontal margins of a card in the app's own layout, in dp (6 start + 10 end). */
    private static final float CARD_MARGINS_DP = 16f;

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
                if (lp == null) return;
                int height = isLandscape(context)
                        ? Math.round(metrics.heightPixels * BANNER_LANDSCAPE_HEIGHT_FRACTION)
                        : Math.round(metrics.widthPixels * BANNER_PORTRAIT_HEIGHT_OVER_WIDTH);
                if (lp.height != height) {
                    lp.height = height;
                    child.setLayoutParams(lp);
                }
            } else {
                // The card width comes from its poster, which has a fixed width in the app's layout.
                int id = context.getResources().getIdentifier("videoThumb", "id", context.getPackageName());
                View thumb = id == 0 ? null : child.findViewById(id);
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
