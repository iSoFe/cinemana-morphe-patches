package app.template.extension;

import android.app.Activity;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;

import java.lang.ref.WeakReference;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.WeakHashMap;
import java.util.HashSet;
import java.util.Set;
import java.util.ArrayList;
import android.os.SystemClock;

/** Restyle the actual native BottomNavigationView; retain all native destinations and listeners. */
public final class FloatingNavigation {
    private static final int STATE = 0x7e560001;
    private static final int HEIGHT = 56, GAP = 10, SAFE = 8;
    private FloatingNavigation() {}

    private static int dp(View v, float n) {
        return Math.round(n * v.getResources().getDisplayMetrics().density);
    }
    static boolean enabled(int smallest, int orientation) {
        return smallest >= 600 && orientation == Configuration.ORIENTATION_LANDSCAPE;
    }
    static int widthDp(int available) {
        // Keep the entire pill clear of the 24% sidebar, with a modest gap.
        return Math.min(360, Math.round(available * .48f));
    }
    private static boolean enabled(View v) {
        Configuration c = v.getResources().getConfiguration();
        return enabled(c.smallestScreenWidthDp, c.orientation);
    }
    private static View named(View root, String name) {
        int id = root.getResources().getIdentifier(name, "id", root.getContext().getPackageName());
        return id == 0 ? null : root.findViewById(id);
    }
    private static Field field(Object object, String name) throws Exception {
        Field f = object.getClass().getField(name);
        f.setAccessible(true);
        return f;
    }
    private static void log(String text) { CrashLog.note("Navigation56: " + text); }

    public static void install(Activity a) {
        if (!a.getClass().getName().equals("com.shabakaty.cinemana.ui.home_activity.HomeActivity")) return;
        View decor = a.getWindow().getDecorView();
        decor.post(() -> {
            try { State s = find(decor); if (s != null) s.apply(); }
            catch (Throwable e) { log("install " + e); }
        });
    }

    private static State find(View root) throws Exception {
        if (root.getResources().getConfiguration().smallestScreenWidthDp < 600) return null;
        View nav = named(root, "home_bottom_nav");
        if (nav == null || !(nav.getParent() instanceof ViewGroup)) return null;
        Object saved = nav.getTag(STATE);
        if (saved instanceof State) return (State)saved;
        ViewGroup parent = (ViewGroup)nav.getParent();
        View host = named(parent, "fragment_container");
        if (host == null || host.getParent() != parent ||
                !(nav.getLayoutParams() instanceof ViewGroup.MarginLayoutParams)) return null;
        // Verify exact constraints from the pinned APK. Do not modify other containers.
        ViewGroup.LayoutParams hp = host.getLayoutParams();
        if (!hp.getClass().getName().equals("androidx.constraintlayout.widget.ConstraintLayout$a") ||
                hp.height != 0 || field(hp,"j").getInt(hp) != nav.getId() ||
                field(hp,"k").getInt(hp) != -1) return null;
        State s = new State(parent, host, nav);
        nav.setTag(STATE, s);
        parent.getViewTreeObserver().addOnGlobalLayoutListener(s);
        return s;
    }

    /** Categories manages its own inset; other pages receive it on their native scroll surface. */
    public static void categories(View root, boolean active) {
        if (root == null) return;
        try {
            State s = find(root.getRootView());
            if (s == null) return;
            if (active) s.category = new WeakReference<>(root);
            else if (s.category.get() == root) s.category.clear();
            s.apply();
        } catch (Throwable e) { log("categories " + e); }
    }

    /** Stable reserve for scrollable posters, not a margin that shrinks the whole page. */
    public static int workInset(View root) {
        if (root == null || !enabled(root)) return 0;
        try {
            View nav = named(root.getRootView(), "home_bottom_nav");
            Object tag = nav == null ? null : nav.getTag(STATE);
            if (tag instanceof State) {
                State s = (State)tag;
                if (s.extended && nav.getVisibility() == View.VISIBLE)
                    return dp(root, HEIGHT + GAP + SAFE);
            }
        } catch (Throwable ignored) {}
        return 0;
    }

    private static final class State implements ViewTreeObserver.OnGlobalLayoutListener {
        final ViewGroup parent;
        final View host, nav;
        final int originalWidth, originalHeight, originalMargin;
        final Drawable originalBackground;
        final ColorStateList originalTint;
        final float originalElevation;
        final boolean originalClip;
        WeakReference<View> category = new WeakReference<>(null);
        boolean styled, extended, busy, disabled;
        final WeakHashMap<View, Padding> insets = new WeakHashMap<>();
        long lastScan;
        boolean scanScheduled;
        boolean wasCategory;

        State(ViewGroup parent, View host, View nav) {
            this.parent = parent; this.host = host; this.nav = nav;
            ViewGroup.MarginLayoutParams p = (ViewGroup.MarginLayoutParams)nav.getLayoutParams();
            originalWidth = p.width;
            originalHeight = p.height;
            originalMargin = p.bottomMargin;
            originalBackground = nav.getBackground();
            originalTint = nav.getBackgroundTintList();
            originalElevation = nav.getElevation();
            originalClip = nav.getClipToOutline();
        }

        @Override public void onGlobalLayout() { apply(); }

        void apply() {
            if (busy || disabled) return;
            busy = true;
            try {
                boolean wanted = enabled(nav);
                View categoryRoot = category.get();
                boolean categoryShown = categoryRoot != null &&
                    categoryRoot.isAttachedToWindow() && categoryRoot.isShown();
                boolean overlay = wanted && nav.getVisibility() == View.VISIBLE;
                if (wanted) {
                    if (!styled) {
                        GradientDrawable shape = new GradientDrawable();
                        shape.setColor(0xe6192a35);
                        shape.setCornerRadius(dp(nav, 30));
                        shape.setStroke(dp(nav, 1), 0x38c4d8e5);
                        styled = true;
                        nav.setBackgroundTintList(null);
                        nav.setBackground(shape);
                        nav.setClipToOutline(true);
                        nav.setElevation(dp(nav, 8));
                        log("native capsule enabled");
                    }
                    int width = parent.getWidth() > 0
                        ? Math.round(parent.getWidth() / nav.getResources().getDisplayMetrics().density)
                        : nav.getResources().getConfiguration().screenWidthDp;
                    ViewGroup.MarginLayoutParams p = (ViewGroup.MarginLayoutParams)nav.getLayoutParams();
                    int w = dp(nav, widthDp(width)), h = dp(nav, HEIGHT), gap = dp(nav, GAP);
                    if (p.width != w || p.height != h || p.bottomMargin != gap) {
                        p.width = w; p.height = h; p.bottomMargin = gap;
                        nav.setLayoutParams(p);
                    }
                } else if (styled) {
                    restoreStyle();
                }
                if (extended != overlay) {
                    setExtended(overlay);
                    if (categoryRoot != null) CategoriesSidebar.navigationInsetChanged(categoryRoot);
                    lastScan = 0;
                }
                if (wasCategory != categoryShown) {
                    wasCategory = categoryShown;
                    if (categoryRoot != null) CategoriesSidebar.navigationInsetChanged(categoryRoot);
                    lastScan = 0;
                }
                if (!overlay || categoryShown) {
                    if (!insets.isEmpty()) restoreInsets();
                } else scheduleSafeInsets();
            } catch (Throwable failure) {
                log("restore after " + failure);
                try { restoreInsets(); setExtended(false); } catch (Throwable ignored) {}
                try { restoreStyle(); } catch (Throwable ignored) {}
                disabled = true;
            } finally { busy = false; }
        }

        void setExtended(boolean value) throws Exception {
            ViewGroup.LayoutParams p = host.getLayoutParams();
            Field bottomToTop = field(p,"j"), bottomToBottom = field(p,"k");
            if (value) {
                if (bottomToTop.getInt(p) != nav.getId() || bottomToBottom.getInt(p) != -1)
                    throw new IllegalStateException("native host constraint changed");
                bottomToTop.setInt(p, -1);
                bottomToBottom.setInt(p, 0);
            } else {
                if (!extended) return;
                bottomToTop.setInt(p, nav.getId());
                bottomToBottom.setInt(p, -1);
            }
            extended = value;
            host.setLayoutParams(p);
            log(value ? "all pages reach bottom" : "native content bounds restored");
        }

        private void scheduleSafeInsets() {
            if (scanScheduled) return;
            long wait = Math.max(0, 200 - (SystemClock.uptimeMillis()-lastScan));
            scanScheduled = true;
            host.postDelayed(() -> {
                scanScheduled = false;
                if (!extended || wasCategory || !enabled(nav) || nav.getVisibility() != View.VISIBLE) return;
                lastScan = SystemClock.uptimeMillis();
                try { applySafeInsets(); }
                catch (Throwable e) { log("safe inset " + e); }
            },wait);
        }

        private void applySafeInsets() {
            Set<View> found = new HashSet<>();
            collect(host, found, 0);
            // Fixed-only destinations keep a safe content inset, but the real host
            // still reaches the screen bottom and retains its own background.
            if (found.isEmpty()) found.add(host);
            for (View v : new ArrayList<>(insets.keySet())) {
                if (!found.contains(v)) {
                    Padding saved = insets.remove(v);
                    if (v != null && saved != null) saved.restore(v);
                }
            }
            int extra = dp(nav, HEIGHT + GAP + SAFE);
            for (View v : found) {
                Padding p = insets.get(v);
                if (p == null) { p = new Padding(v); insets.put(v,p); }
                p.apply(v, extra);
            }
        }

        private void collect(View v, Set<View> found, int depth) {
            if (depth > 22 || !v.isShown() || !(v instanceof ViewGroup)) return;
            ViewGroup group = (ViewGroup)v;
            String name = v.getClass().getName();
            boolean pagerRecycler = v.getParent() instanceof View &&
                ((View)v.getParent()).getClass().getName().equals("androidx.viewpager2.widget.ViewPager2");
            if (v instanceof android.widget.ScrollView || name.endsWith("NestedScrollView") ||
                (name.endsWith("RecyclerView") && !pagerRecycler &&
                    v.getHeight() >= Math.max(dp(v,160),host.getHeight()/3))) {
                found.add(v);
                return; // never traverse recycled cards or episode rows
            }
            if (name.endsWith("RecyclerView") && !pagerRecycler) return;
            for (int i = 0; i < group.getChildCount(); i++) collect(group.getChildAt(i),found,depth+1);
        }

        private void restoreInsets() {
            for (View v : new ArrayList<>(insets.keySet())) {
                Padding p = insets.get(v);
                if (v != null && p != null) p.restore(v);
            }
            insets.clear();
        }

        void restoreStyle() {
            if (!styled) return;
            ViewGroup.MarginLayoutParams p = (ViewGroup.MarginLayoutParams)nav.getLayoutParams();
            p.width = originalWidth; p.height = originalHeight; p.bottomMargin = originalMargin;
            nav.setLayoutParams(p);
            nav.setBackground(originalBackground);
            nav.setBackgroundTintList(originalTint);
            nav.setElevation(originalElevation);
            nav.setClipToOutline(originalClip);
            styled = false;
        }
    }

    private static final class Padding {
        int base, added;
        final boolean clip;
        Padding(View v) {
            base = v.getPaddingBottom();
            clip = v instanceof ViewGroup && ((ViewGroup)v).getClipToPadding();
        }
        void apply(View v, int extra) {
            int actual = v.getPaddingBottom();
            if (actual != base + added) { base = actual; added = 0; }
            if (actual != base + extra) v.setPadding(v.getPaddingLeft(),
                v.getPaddingTop(),v.getPaddingRight(),base+extra);
            added = extra;
            if (v instanceof ViewGroup && ((ViewGroup)v).getClipToPadding())
                ((ViewGroup)v).setClipToPadding(false);
        }
        void restore(View v) {
            if (v.getPaddingBottom()==base+added) v.setPadding(v.getPaddingLeft(),
                v.getPaddingTop(),v.getPaddingRight(),base);
            if (v instanceof ViewGroup) ((ViewGroup)v).setClipToPadding(clip);
        }
    }

    // The categories NavHost is a child of the native CoordinatorLayout, whose scrolling
    // behavior still reserves/moves it relative to the old collapsing app bar.
    static final class FixedCategoryViewport {
        View host;
        Object behavior;
        Method setter;
        boolean attempted;

        void attach(View root) {
            if (host != null || attempted) return;
            attempted = true;
            try {
                root.setNestedScrollingEnabled(false);
                for (Object p = root.getParent(); p instanceof View; p = ((View)p).getParent()) {
                    View v = (View)p;
                    ViewGroup.LayoutParams lp = v.getLayoutParams();
                    if (lp == null || !lp.getClass().getName().equals("androidx.coordinatorlayout.widget.CoordinatorLayout$f")) continue;
                    Field f = lp.getClass().getDeclaredField("a");
                    f.setAccessible(true);
                    Object old = f.get(lp);
                    if (old == null) continue;
                    String behaviorName = old.getClass().getName();
                    log("category ancestor behavior " + behaviorName);
                    if (!behaviorName.contains("AppBarLayout") && !behaviorName.contains("ScrollingViewBehavior")) continue;
                    Method m = lp.getClass().getMethod("b", f.getType());
                    m.setAccessible(true);
                    m.invoke(lp, new Object[]{null});
                    host = v;
                    behavior = old;
                    setter = m;
                    v.setLayoutParams(lp);
                    log("category viewport no longer follows collapsing toolbar");
                    return;
                }
                log("category viewport no active appbar behavior; nested scroll disabled");
            } catch (Throwable e) { log("viewport attach " + e); restore(); }
        }

        void restore() {
            View v = host;
            host = null;
            attempted = false;
            if (v == null) return;
            try {
                ViewGroup.LayoutParams lp = v.getLayoutParams();
                setter.invoke(lp, behavior);
                v.setLayoutParams(lp);
            } catch (Throwable e) { log("viewport restore " + e); }
            finally { setter = null; behavior = null; }
        }
    }
}
