package app.template.extension;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.view.ViewTreeObserver;
import android.view.animation.Interpolator;

import java.lang.ref.WeakReference;
import java.lang.reflect.Field;
import java.util.ArrayList;

/**
 * Details page, tablet landscape only:
 * - the page's own top bar (the toolbar that turns into a solid rectangle while scrolling) is hidden;
 * - every other bar of the window (Toolbar or AppBarLayout: title and back arrow of the section the page was opened from)
 *   is made invisible while the page shows and comes back when the last details page is left. Invisible, not gone, so the
 *   layout stays exactly as it is;
 * - the old top area is held out of the way (see DetailsFrame), and its scroll curve is removed in case it is still used.
 */
final class DetailsBars {

    private static int pages;
    private static final ArrayList<WeakReference<View>> HIDDEN = new ArrayList<WeakReference<View>>();
    private static boolean loggedLinear;
    private static boolean loggedBars;

    private DetailsBars() {
    }

    /** Called every time the details page is bound; safe to call again and again. */
    static void apply(View root) {
        try {
            Context context = root.getContext();
            View own = byName(root, "video_info_toolbar");
            if (own != null && own.getVisibility() != View.GONE) own.setVisibility(View.GONE);
            View collapsing = byName(root, "video_info_collapsing_toolbar");
            if (collapsing != null) makeLinear(context, collapsing);

            int key = idOf(context, "video_info_appbar");
            if (key == 0) return;
            Object known = root.getTag(key);
            if (known instanceof Watcher) {
                ((Watcher) known).sweep();
                return;
            }
            if (known != null) return;
            Watcher watcher = new Watcher(root, own, byName(root, "video_info_appbar"),
                    byName(root, "root_scroll_view"));
            root.setTag(key, watcher);
            watcher.start();
        } catch (Throwable t) {
            DebugLog.log(root.getContext(), "DetailsBars apply: " + t);
        }
    }

    /** Remove the scroll curve of the collapsing top area (a field of type Interpolator in its layout params). */
    private static void makeLinear(Context context, View collapsing) {
        ViewGroup.LayoutParams params = collapsing.getLayoutParams();
        if (params == null) return;
        boolean changed = false;
        for (Class<?> c = params.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
            for (Field f : c.getDeclaredFields()) {
                try {
                    if (f.getType() != Interpolator.class) continue;
                    f.setAccessible(true);
                    if (f.get(params) != null) {
                        f.set(params, null);
                        changed = true;
                    }
                } catch (Throwable ignored) {
                }
            }
        }
        if (changed) {
            collapsing.requestLayout();
            if (!loggedLinear) {
                loggedLinear = true;
                DebugLog.log(context, "DetailsBars: the top area now collapses one to one with the finger");
            }
        }
    }

    private static final class Watcher implements View.OnAttachStateChangeListener, ViewTreeObserver.OnPreDrawListener {
        private final View root;
        private final View own;
        private final View area;
        private final View scroll;
        private boolean active;
        private int frames;
        private ViewTreeObserver observer;

        Watcher(View root, View own, View area, View scroll) {
            this.root = root;
            this.own = own;
            this.area = area;
            this.scroll = scroll;
        }

        void start() {
            root.addOnAttachStateChangeListener(this);
            if (root.isAttachedToWindow()) onViewAttachedToWindow(root);
        }

        @Override
        public void onViewAttachedToWindow(View v) {
            if (active) return;
            active = true;
            try {
                pages++;
                sweep();
                observer = root.getViewTreeObserver();
                observer.addOnPreDrawListener(this);
            } catch (Throwable t) {
                DebugLog.log(root.getContext(), "DetailsBars attach: " + t);
            }
        }

        @Override
        public void onViewDetachedFromWindow(View v) {
            if (!active) return;
            active = false;
            try {
                if (observer != null && observer.isAlive()) observer.removeOnPreDrawListener(this);
                observer = null;
                pages--;
                if (pages <= 0) {
                    pages = 0;
                    restoreAll();
                }
            } catch (Throwable t) {
                DebugLog.log(root.getContext(), "DetailsBars detach: " + t);
            }
        }

        /** Looks for bars outside this page that are showing and makes them invisible. */
        void sweep() {
            try {
                ArrayList<View> found = new ArrayList<View>();
                collect(root.getRootView(), root, found);
                StringBuilder names = new StringBuilder();
                for (View bar : found) {
                    if (bar.getVisibility() != View.VISIBLE) continue;
                    bar.setVisibility(View.INVISIBLE);
                    HIDDEN.add(new WeakReference<View>(bar));
                    if (names.length() > 0) names.append(", ");
                    names.append(nameOf(bar));
                }
                if (names.length() > 0 && !loggedBars) {
                    loggedBars = true;
                    DebugLog.log(root.getContext(), "DetailsBars: bars hidden while this page shows: " + names);
                }
            } catch (Throwable t) {
                DebugLog.log(root.getContext(), "DetailsBars sweep: " + t);
            }
        }

        /** The app may show a bar again (animations, destination changes): keep them hidden while the page shows. */
        @Override
        public boolean onPreDraw() {
            try {
                if (own != null && own.getVisibility() != View.GONE) own.setVisibility(View.GONE);
                if (area != null && DetailsFrame.isFlat(scroll) && area.getVisibility() != View.GONE) {
                    area.setVisibility(View.GONE);
                }
                for (int i = 0; i < HIDDEN.size(); i++) {
                    View bar = HIDDEN.get(i).get();
                    if (bar != null && bar.getVisibility() == View.VISIBLE) bar.setVisibility(View.INVISIBLE);
                }
                if (++frames % 15 == 0) sweep();
            } catch (Throwable ignored) {
            }
            return true;
        }
    }

    private static void restoreAll() {
        for (int i = 0; i < HIDDEN.size(); i++) {
            View bar = HIDDEN.get(i).get();
            if (bar != null && bar.getVisibility() == View.INVISIBLE) bar.setVisibility(View.VISIBLE);
        }
        HIDDEN.clear();
    }

    /** Outermost bars of the window that are not this page and do not contain it. */
    private static void collect(View view, View page, ArrayList<View> out) {
        if (view == null || view == page) return;
        if (isBar(view)) {
            if (!contains(view, page)) out.add(view);
            return;
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) collect(group.getChildAt(i), page, out);
        }
    }

    private static boolean isBar(View view) {
        for (Class<?> c = view.getClass(); c != null && c != View.class && c != Object.class; c = c.getSuperclass()) {
            String name = c.getName();
            if (name.endsWith("Toolbar") || name.endsWith("AppBarLayout")) return true;
        }
        return false;
    }

    private static boolean contains(View outer, View inner) {
        ViewParent parent = inner.getParent();
        while (parent instanceof View) {
            if (parent == outer) return true;
            parent = parent.getParent();
        }
        return false;
    }

    private static String nameOf(View view) {
        String name = view.getClass().getSimpleName();
        try {
            if (view.getId() != View.NO_ID) name += "#" + view.getResources().getResourceEntryName(view.getId());
        } catch (Throwable ignored) {
        }
        return name;
    }

    private static View byName(View root, String name) {
        int id = idOf(root.getContext(), name);
        return id == 0 ? null : root.findViewById(id);
    }

    private static int idOf(Context context, String name) {
        return context.getResources().getIdentifier(name, "id", context.getPackageName());
    }
}
