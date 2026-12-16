package app.template.extension;

import android.content.Context;
import android.util.DisplayMetrics;
import android.view.View;
import android.view.ViewGroup;

import java.lang.ref.WeakReference;
import java.lang.reflect.Field;

/**
 * Details page, tablet landscape only: the page's top area (the collapsing bar that used to carry the picture) is taken
 * out of the way. Before, the scrolling content lived BELOW that bar, so when the bar had shrunk to a strip at the top,
 * everything that scrolled up was cut at the strip's lower edge, and the bar painted a dark colour while it shrank.
 * Now the content scrolls over the whole page and starts at the same place as before (a top padding), nothing is cut,
 * and the picture only has to follow the scroll position.
 * If anything cannot be done, nothing is changed and the page stays as the app draws it.
 */
final class DetailsFrame {

    /** The content used to overlap the bottom of the top area by this much (behavior_overlapTop in the app's layout). */
    private static final float OVERLAP_DP = 140f;

    private static WeakReference<View> flat;
    private static boolean logged;

    private DetailsFrame() {
    }

    /** True when this scroll view has been made to fill the page (see apply). */
    static boolean isFlat(View scroll) {
        WeakReference<View> ref = flat;
        return scroll != null && ref != null && ref.get() == scroll;
    }

    /** Safe to call on every bind. Returns true when the content scrolls over the whole page. */
    static boolean apply(View root) {
        try {
            Context context = root.getContext();
            View scroll = byName(root, "root_scroll_view");
            View area = byName(root, "video_info_appbar");
            if (scroll == null || area == null) return false;
            if (isFlat(scroll)) {
                if (area.getVisibility() != View.GONE) area.setVisibility(View.GONE);
                return true;
            }
            ViewGroup.LayoutParams params = scroll.getLayoutParams();
            Field behavior = behaviorField(params);
            if (behavior == null) {
                once(context, "DetailsFrame: scroll behaviour not found, the page keeps the app's top area");
                return false;
            }
            DisplayMetrics metrics = context.getResources().getDisplayMetrics();
            int inset = (int) (metrics.heightPixels * DetailsHero.HERO_FRACTION)
                    - Math.round(OVERLAP_DP * metrics.density);
            if (inset < 0) inset = 0;

            behavior.set(params, null); // the first step that can fail: nothing was changed before it
            scroll.setNestedScrollingEnabled(false);
            scroll.setPadding(scroll.getPaddingLeft(), inset, scroll.getPaddingRight(), scroll.getPaddingBottom());
            if (scroll instanceof ViewGroup) ((ViewGroup) scroll).setClipToPadding(false);
            area.setVisibility(View.GONE);
            scroll.requestLayout();
            flat = new WeakReference<View>(scroll);
            once(context, "DetailsFrame: the top area is out of the way, the content scrolls over the whole page");
            return true;
        } catch (Throwable t) {
            DebugLog.log(root.getContext(), "DetailsFrame apply: " + t);
            return false;
        }
    }

    /** The field of the layout params that holds the scroll view's behaviour (found by what it holds, names are scrambled). */
    private static Field behaviorField(ViewGroup.LayoutParams params) {
        if (params == null) return null;
        for (Class<?> c = params.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
            for (Field f : c.getDeclaredFields()) {
                try {
                    if (f.getType().isPrimitive()) continue;
                    f.setAccessible(true);
                    Object value = f.get(params);
                    if (value != null && value.getClass().getName().endsWith("ScrollingViewBehavior")) return f;
                } catch (Throwable ignored) {
                }
            }
        }
        return null;
    }

    private static View byName(View root, String name) {
        Context context = root.getContext();
        int id = context.getResources().getIdentifier(name, "id", context.getPackageName());
        return id == 0 ? null : root.findViewById(id);
    }

    private static void once(Context context, String message) {
        if (logged) return;
        logged = true;
        DebugLog.log(context, message);
    }
}
