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
    /** The banner takes this part of the screen height. */
    private static final float BANNER_HEIGHT_FRACTION = 0.5f;
    /** How many poster cards are visible in a row (the last one is cut, to show the row scrolls). */
    private static final float POSTERS_LANDSCAPE = 5.5f;
    private static final float POSTERS_PORTRAIT = 3.6f;

    private static final WeakHashMap<View, Boolean> HOOKED = new WeakHashMap<View, Boolean>();

    private HomeLayout() {
    }

    private static boolean isTablet(Context context) {
        return context.getResources().getConfiguration().smallestScreenWidthDp >= 600;
    }

    private static boolean isLandscape(Context context) {
        return context.getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE;
    }

    /** Called when the banner (slider) gets its data. */
    public static void onSlider(View slider) {
        try {
            Context context = slider.getContext();
            if (!isTablet(context) || !(slider instanceof ViewGroup)) return;
            hideToolbar(slider);
            hook((ViewGroup) slider, true);
        } catch (Throwable ignored) {
        }
    }

    /** Called when a row of posters gets its adapter. */
    public static void onRow(View row) {
        try {
            Context context = row.getContext();
            if (!isTablet(context)) return;
            hideToolbar(row);
            int id = context.getResources().getIdentifier("videos_recycler", "id", context.getPackageName());
            View recycler = id == 0 ? null : row.findViewById(id);
            if (recycler instanceof ViewGroup) hook((ViewGroup) recycler, false);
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
            ViewGroup.LayoutParams lp = child.getLayoutParams();
            if (lp == null) return;
            Context context = child.getContext();
            DisplayMetrics metrics = context.getResources().getDisplayMetrics();
            if (banner) {
                int height = Math.round(metrics.heightPixels * BANNER_HEIGHT_FRACTION);
                if (lp.height != height) {
                    lp.height = height;
                    child.setLayoutParams(lp);
                }
            } else {
                float visible = isLandscape(context) ? POSTERS_LANDSCAPE : POSTERS_PORTRAIT;
                int width = Math.round(metrics.widthPixels / visible);
                if (lp.width != width) {
                    lp.width = width;
                    child.setLayoutParams(lp);
                }
            }
        } catch (Throwable ignored) {
        }
    }

    /** Hides the app bar (the Cinemana title bar) of the screen this view is in. */
    private static void hideToolbar(View start) {
        Context context = start.getContext();
        int id = context.getResources().getIdentifier("main_app_bar", "id", context.getPackageName());
        if (id == 0) return;
        ViewParent parent = start.getParent();
        while (parent instanceof View) {
            View found = ((View) parent).findViewById(id);
            if (found != null) {
                if (found.getVisibility() != View.GONE) found.setVisibility(View.GONE);
                return;
            }
            parent = parent.getParent();
        }
    }
}
