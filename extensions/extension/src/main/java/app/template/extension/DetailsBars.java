package app.template.extension;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.view.ViewTreeObserver;
import android.view.animation.Interpolator;

import java.lang.ref.WeakReference;
import java.lang.reflect.Field;

/**
 * Details page, tablet landscape only:
 * - the page's own top bar (the toolbar that turns into a solid rectangle while scrolling) is hidden;
 * - the bar of the section the page was opened from (title and back arrow of Search, Categories, Profile) is hidden
 *   while the page is showing and comes back when the page is left (the Home bar is hidden by the home patch already);
 * - the top area collapses one to one with the finger (the app's own scroll curve made it jump ahead and then stall).
 */
final class DetailsBars {

    private static int pages;
    private static WeakReference<View> hostBar;
    private static boolean weHidHostBar;
    private static boolean logged;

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
            if (key == 0 || root.getTag(key) != null) return;
            Watcher watcher = new Watcher(root, own);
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
            once(context, "DetailsBars: the top area now collapses one to one with the finger");
        }
    }

    private static final class Watcher implements View.OnAttachStateChangeListener, ViewTreeObserver.OnPreDrawListener {
        private final View root;
        private final View own;
        private View bar;
        private boolean active;
        private ViewTreeObserver observer;

        Watcher(View root, View own) {
            this.root = root;
            this.own = own;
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
                bar = findHostBar(root);
                if (pages == 0) {
                    weHidHostBar = bar != null && bar.getVisibility() == View.VISIBLE;
                    hostBar = bar == null ? null : new WeakReference<View>(bar);
                }
                pages++;
                if (weHidHostBar && bar != null) {
                    bar.setVisibility(View.GONE);
                    once(root.getContext(), "DetailsBars: the section's top bar is hidden while this page shows");
                }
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
                    View saved = hostBar == null ? null : hostBar.get();
                    if (saved != null && weHidHostBar) saved.setVisibility(View.VISIBLE);
                    weHidHostBar = false;
                    hostBar = null;
                }
            } catch (Throwable t) {
                DebugLog.log(root.getContext(), "DetailsBars detach: " + t);
            }
        }

        /** The app may show a bar again (animations, destination changes): keep it hidden while the page shows. */
        @Override
        public boolean onPreDraw() {
            try {
                if (own != null && own.getVisibility() != View.GONE) own.setVisibility(View.GONE);
                if (weHidHostBar && bar != null && bar.getVisibility() != View.GONE) bar.setVisibility(View.GONE);
            } catch (Throwable ignored) {
            }
            return true;
        }
    }

    /** The bar that belongs to the section around this page: the nearest parent that contains one. */
    private static View findHostBar(View root) {
        int id = idOf(root.getContext(), "main_app_bar");
        if (id == 0) return null;
        ViewParent parent = root.getParent();
        while (parent instanceof View) {
            View found = ((View) parent).findViewById(id);
            if (found != null) return found;
            parent = parent.getParent();
        }
        return null;
    }

    private static View byName(View root, String name) {
        int id = idOf(root.getContext(), name);
        return id == 0 ? null : root.findViewById(id);
    }

    private static int idOf(Context context, String name) {
        return context.getResources().getIdentifier(name, "id", context.getPackageName());
    }

    private static void once(Context context, String message) {
        if (logged) return;
        logged = true;
        DebugLog.log(context, message);
    }
}
