package app.template.extension;

import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Typeface;
import android.graphics.Rect;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Parcelable;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.lang.ref.WeakReference;

/** Cinemana 5.3.3: host the real category-detail fragment inside the category tab. */
public final class CategoriesSidebar {
    private static final String PKG = "com.shabakaty.downloader.";
    private static final String FRAGMENT = "androidx.fragment.app.Fragment";
    private static final String MANAGER = "androidx.fragment.app.q";
    private static final String TRANSACTION = "androidx.fragment.app.a";
    private static final String ARG = "CATEGORY_ITEM_ARG";
    private static final String CHILD = "morphe54.category";
    // Stable IDs for Android FragmentManager restoration; keyed tag is not the binding tag.
    private static final int CONTAINER = 0x00540001, STATE = 0x7e540001, POSTER = 0x7e540002, PAGER = 0x7e550001, MEDIA_TYPE = 0x7e570001;
    private static final int PAGINATION = 0x7e580001, VIEWPORT_LOG = 0x7e580002;
    private static final java.util.WeakHashMap<Object, WeakReference<View>> adapters = new java.util.WeakHashMap<>();
    private static final int BG = 0xff04101a, PANEL = 0xff07131d, ACTIVE = 0xff12222f;
    private static final int WHITE = 0xffe8eef4, MUTED = 0xff9baab9;
    private CategoriesSidebar() {}

    static boolean enabled(int smallest, int orientation) {
        return smallest >= 600 && orientation == Configuration.ORIENTATION_LANDSCAPE;
    }
    static int posterColumns(int availableDp) {
        return availableDp >= 720 ? 5 : availableDp >= 530 ? 4 : 3;
    }
    private static boolean landscape(View v) {
        Configuration c = v.getResources().getConfiguration();
        return enabled(c.smallestScreenWidthDp, c.orientation);
    }
    private static int dp(View v, float n) {
        return Math.round(n * v.getResources().getDisplayMetrics().density);
    }
    private static boolean arabic(View v) {
        return "ar".equals(v.getResources().getConfiguration().locale.getLanguage());
    }
    private static String label(View v, String ar, String en) { return arabic(v) ? ar : en; }

    private static Object field(Object object, String name) throws Exception {
        for (Class<?> cl = object.getClass(); cl != null; cl = cl.getSuperclass()) {
            try { Field f = cl.getDeclaredField(name); f.setAccessible(true); return f.get(object); }
            catch (NoSuchFieldException ignored) {}
        }
        throw new NoSuchFieldException(name);
    }
    private static Object invoke(Object object, String name, Class<?>[] types, Object... args) throws Exception {
        Method m = object.getClass().getMethod(name, types);
        m.setAccessible(true);
        return m.invoke(object, args);
    }
    private static Object call(Object object, String name) throws Exception {
        return invoke(object, name, new Class<?>[0]);
    }
    private static Class<?> type(Object object, String name) throws Exception {
        return Class.forName(name, false, object.getClass().getClassLoader());
    }
    private static void log(View v, String message) {
        try { DebugLog.log(v.getContext(), "Categories54: " + message); } catch (Throwable ignored) {}
    }
    private static void error(View v, String where, Throwable e) {
        Throwable cause = e.getCause() == null ? e : e.getCause();
        log(v, where + " " + cause.getClass().getSimpleName() + ": " + cause.getMessage());
        android.util.Log.e("MorpheCategories", where, cause);
    }
    private static State state(View v) {
        while (v != null) {
            Object s = v.getTag(STATE);
            if (s instanceof State) return (State) s;
            v = v.getParent() instanceof View ? (View) v.getParent() : null;
        }
        return null;
    }
    private static State owner(Object fragment) throws Exception {
        Object parent = call(fragment, "getParentFragment");
        if (parent == null || !parent.getClass().getName().equals(PKG + "bx")) return null;
        View root = (View) call(parent, "getView");
        return root == null ? null : state(root);
    }
    // Only the integrated landscape browser owns its toolbar. Other screens retain native behavior.
    public static boolean suppressBar(Object fragment) {
        try {
            String n = fragment.getClass().getName();
            View v = (View) call(fragment, "getView");
            if (v == null || !landscape(v)) return false;
            State s = n.equals(PKG + "bx") ? state(v) : n.equals(PKG + "ox") ? owner(fragment) : null;
            if (n.equals(PKG + "bx")) return s == null || !s.failed;
            return s != null && !s.failed;
        } catch (Throwable ignored) { return false; }
    }
    // The native mediator still owns selection; remove only its scrolling animation.
    public static boolean smoothPager(View pager, boolean original) {
        return pager != null && pager.getTag(PAGER) != null && landscape(pager) ? false : original;
    }
    // Stage 53 fallback span without installing expensive global layout listeners.
    public static Integer nativeCategorySpan(View list, Integer original) {
        return list != null && landscape(list) ? 4 : original;
    }
    private static GradientDrawable shape(int color, int radius, View v) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(v, radius));
        return d;
    }
    private static TextView text(Context c, String value, int size, int color) {
        TextView t = new TextView(c);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        t.setSingleLine(true);
        t.setEllipsize(TextUtils.TruncateAt.END);
        return t;
    }
    private static LinearLayout vertical(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        return l;
    }
    private static void detach(View v) {
        if (v.getParent() instanceof ViewGroup) ((ViewGroup) v.getParent()).removeView(v);
    }
    private static void move(View v, LinearLayout dest, int height, int top) {
        detach(v);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, height);
        p.topMargin = dp(dest, top);
        dest.addView(v, p);
    }

    // Native onViewCreated reuses the incoming p1 register before returning.
    // Resolve the actual fragment view instead of treating p1 as the root.
    public static void mount(Object fragment) {
        try { mount(fragment, (View) call(fragment, "getView")); }
        catch (Throwable e) { CrashLog.note("Categories54 mount root: " + e); }
    }
    public static void embed(Object fragment) {
        try { embed(fragment, (View) call(fragment, "getView")); }
        catch (Throwable e) { CrashLog.note("Categories54 embed root: " + e); }
    }
    public static void works(Object fragment) {
        try { works(fragment, (View) call(fragment, "getView")); }
        catch (Throwable e) { CrashLog.note("Categories54 works root: " + e); }
    }

    /** Hook bx.onViewCreated after the native categories adapter is set. */
    public static void mount(Object fragment, View view) {
        if (!(view instanceof ViewGroup) || view.getResources().getConfiguration().smallestScreenWidthDp < 600) return;
        try {
            if (view != call(fragment, "getView") || view.getTag(STATE) != null) return;
            if (!landscape(view)) {
                // Do not insert any layout into an ordinary portrait page unless
                // a landscape child was saved by FragmentManager on rotation.
                Object fm = call(fragment, "getChildFragmentManager");
                if (invoke(fm, "I", new Class<?>[]{String.class}, CHILD) == null) {
                    view.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob) -> {
                        if (landscape(v) && v.getTag(STATE) == null) mount(fragment);
                    });
                    return;
                }
            }
            CrashLog.note("Categories54 root " + view.getClass().getName());
            State s = new State(fragment, (ViewGroup) view);
            view.setTag(STATE, s);
            // Always install the stable child container on tablets, even when hidden.
            // A restored landscape child must have a container before child view restoration.
            s.build();
            if (!landscape(view)) s.removeRestored();
            s.scheduleRefresh();
            view.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
                boolean now = landscape(v);
                if (now != s.wasLandscape) { s.wasLandscape = now; s.scheduleRefresh(); }
            });
            view.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
                @Override public void onViewAttachedToWindow(View v) { s.scheduleRefresh(); }
                @Override public void onViewDetachedFromWindow(View v) { s.restoreViewport(); s.restoreBar(); }
            });
        } catch (Throwable e) { error(view, "mount", e); }
    }

    /** Hook ni1.i after native LiveData has updated adapter ax. */
    public static void categoriesBound(Object binding) {
        try {
            View recycler = (View) field(binding, "M");
            State s = state(recycler);
            if (s != null) s.scheduleRefresh();
        } catch (Throwable ignored) {}
    }

    /** Hook ox.onViewCreated. Native filter and pager views keep their exact binding/listeners. */
    public static void embed(Object fragment, View view) {
        try {
            State s = owner(fragment);
            if (s == null || !landscape(s.root)) return;
            s.attachDetails(fragment, (ViewGroup) view);
        } catch (Throwable e) {
            error(view, "embed", e);
            try { State s = owner(fragment); if (s != null) s.root.post(s::fallback); }
            catch (Throwable ignored) {}
        }
    }

    /** Hook pi1.i after the actual category's options are supplied by rx. */
    public static void filtersBound(Object binding) {
        try {
            View pager = (View) field(binding, "Q");
            State s = state(pager);
            if (s != null && s.detailsBinding == binding) pager.post(() -> {
                if (s.detailsBinding == binding) {
                    s.updateDirection();
                    if (!s.initialAligned && s.mediaTabs != null) s.alignInitialPager(binding,pager,s.mediaTabs);
                }
            });
        } catch (Throwable ignored) {}
    }

    /** Use the selected native tab's real label in the content heading. */
    public static void mediaTab(Object tabs, Object tab) {
        if (!(tabs instanceof View) || tab == null) return;
        try {
            Object marker = ((View)tabs).getTag(PAGER);
            State s = marker instanceof State ? (State)marker : null;
            if (s != null && s.mediaTabs == tabs && s.detailsBinding != null && s.pending == null) {
                CharSequence name = (CharSequence) field(tab, "b");
                if (!TextUtils.equals(s.subtitle.getText(), name)) {
                    s.subtitle.setText(name);
                    log(s.root, "media selected: " + name);
                }
            }
        } catch (Throwable ignored) {}
    }

    /** Hook ux.onViewCreated. Only embedded category work grids are marked. */
    public static void works(Object fragment, View view) {
        try {
            Object parent = call(fragment, "getParentFragment");
            if (parent == null || !parent.getClass().getName().equals(PKG + "ox")) return;
            State s = owner(parent);
            if (s == null || !landscape(s.root)) return;
            Object binding = field(fragment, "t");
            View list = (View) field(field(binding, "M"), "N");
            int mediaType = 0;
            Object args = call(fragment, "getArguments");
            if (args instanceof Bundle) mediaType = ((Bundle)args).getInt("MEDIA_TYPE_ARG", 0);
            list.setTag(MEDIA_TYPE, mediaType);
            view.setLayoutDirection(arabic(s.root) ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR);
            // APK g0.xml and videos_layout _d.xml both used wrap_content. In the
            // embedded pager that forces measurement of all rows instead of recycling.
            boundHeight(list);
            if (list.getParent() instanceof View) boundHeight((View)list.getParent());
            try {
                invoke(list, "setHasFixedSize", new Class<?>[]{boolean.class}, false);
                invoke(list, "setItemAnimator", new Class<?>[]{
                    type(list,"androidx.recyclerview.widget.RecyclerView$j")}, new Object[]{null});
            } catch (Throwable e) { CrashLog.note("Categories57 recycler tuning: " + e); }
            Object adapter = call(list,"getAdapter");
            if (adapter != null) adapters.put(adapter,new WeakReference<>(list));
            list.setTag(POSTER, new int[]{list.getPaddingLeft(), list.getPaddingTop(), list.getPaddingRight(), list.getPaddingBottom()});
            s.workLists.add(new WeakReference<>(list));
            if (list instanceof ViewGroup) ((ViewGroup) list).setClipToPadding(false);
            list.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob) -> {
                if (r-l != or-ol) v.post(() -> resizeGrid(v));
                if (r-l > 0 && b-t > 0 && v.getTag(VIEWPORT_LOG) == null) {
                    v.setTag(VIEWPORT_LOG, Boolean.TRUE);
                    v.post(() -> logViewport(v));
                }
            });
            list.post(() -> resizeGrid(list));
        } catch (Throwable e) { error(view, "works", e); }
    }

    private static void boundHeight(View target) {
        ViewGroup.LayoutParams p = target.getLayoutParams();
        if (p != null && p.getClass().getName().equals("androidx.constraintlayout.widget.ConstraintLayout$a")
                && p.height != 0) {
            p.height = 0; // existing top/bottom constraints define the exact viewport
            target.setLayoutParams(p);
        }
    }

    /** Never present explicitly wrong media types from the native result; retain unknown items. */
    public static List<?> mediaResults(View list, List<?> results) {
        if (list == null || results == null || !landscape(list)) return results;
        Object value = list.getTag(MEDIA_TYPE);
        if (!(value instanceof Integer) || ((Integer)value != 1 && (Integer)value != 2)) return results;
        try {
            Object adapter = call(list,"getAdapter");
            if (adapter != null) adapters.put(adapter,new WeakReference<>(list));
        } catch (Throwable ignored) {}
        String expected = String.valueOf(value);
        ArrayList<Object> filtered = null;
        int index = 0;
        Field kindField = null;
        for (Object item : results) {
            boolean wrong = false;
            try {
                if (item != null && item.getClass().getName().equals(
                    "com.shabakaty.cinemana.domain.models.local.VideoModel")) {
                    if (kindField == null) {
                        kindField = item.getClass().getDeclaredField("kind");
                        kindField.setAccessible(true);
                    }
                    String kind = String.valueOf(kindField.get(item));
                    wrong = ("1".equals(kind) || "2".equals(kind)) && !expected.equals(kind);
                }
            } catch (Throwable ignored) {}
            if (wrong) {
                if (filtered == null) filtered = new ArrayList<>(results.subList(0,index));
            } else if (filtered != null) filtered.add(item);
            index++;
        }
        if (filtered == null) return results;
        CrashLog.note("Categories57 filtered wrong media: expected " + expected +
            ", removed " + (results.size()-filtered.size()) + "/" + results.size());
        return filtered;
    }

    private static void logViewport(View list) {
        if (!list.isAttachedToWindow() || list.getWidth() <= 0 || list.getHeight() <= 0) return;
        try {
            Object adapter = call(list,"getAdapter");
            CrashLog.note("Categories58 measured media=" + list.getTag(MEDIA_TYPE) + " viewport=" +
                list.getWidth() + "x" + list.getHeight() + " attached=" +
                ((ViewGroup)list).getChildCount() + " items=" +
                (adapter == null ? 0 : call(adapter,"getItemCount")));
        } catch (Throwable ignored) {}
    }

    private static final class PageGate {
        int count = -1;
        long last;
    }

    /** eo3 calls pagination even on layout-only (0,0) events and on the offscreen tab.
     * Permit the selected, measured grid, and at most one request per unchanged
     * item count per retry window. Leave all other native grids untouched. */
    public static boolean allowPagination(View list, int dy) {
        if (list == null || !(list.getTag(MEDIA_TYPE) instanceof Integer) || !landscape(list)) return true;
        try {
            State s = state(list);
            if (s == null || s.detailsBinding == null || s.pending != null || s.mediaTabs == null ||
                !list.isShown() || !list.isAttachedToWindow() || list.getHeight() <= 0 || list.getWidth() <= 0) return false;
            int media = (Integer) list.getTag(MEDIA_TYPE);
            int tab = ((Number)call(s.mediaTabs,"getSelectedTabPosition")).intValue();
            if (media != tab+1 || dy < 0) return false;
            Object adapter = call(list,"getAdapter"), lm = call(list,"getLayoutManager");
            if (adapter == null || lm == null) return false;
            int count = ((Number)call(adapter,"getItemCount")).intValue();
            if (count <= 0 || ((Number)call(lm,"k1")).intValue() != count-1) return false;
            // No layout-only pagination for a scrollable list. Small first pages can
            // still fill a viewport without requiring a gesture that cannot scroll.
            if (dy == 0 && (list.canScrollVertically(-1) || list.canScrollVertically(1))) return false;
            PageGate gate = (PageGate)list.getTag(PAGINATION);
            if (gate == null) { gate = new PageGate(); list.setTag(PAGINATION,gate); }
            long now = android.os.SystemClock.elapsedRealtime();
            if (gate.count == count && now-gate.last < 1500) return false;
            gate.count = count; gate.last = now;
            CrashLog.note("Categories58 page request media=" + media + " items=" + count + " dy=" + dy);
            return true;
        } catch (Throwable ignored) { return true; } // retain native path if the APK internals differ
    }

    /** Native ej.e runs DiffUtil synchronously even on an unchanged list or a
     * pure append. Bypass it only for the known native category adapter. */
    public static boolean fastCategoryUpdate(Object adapter, List<?> next) {
        if (adapter == null || next == null || !adapter.getClass().getName().equals(PKG+"rk")) return false;
        WeakReference<View> ref = adapters.get(adapter);
        View list = ref == null ? null : ref.get();
        if (list == null || !landscape(list) || !list.isAttachedToWindow()) return false;
        try {
            if (call(list,"getAdapter") != adapter) return false;
            Field data = type(adapter,PKG+"ej").getDeclaredField("a"); data.setAccessible(true);
            Object prior = data.get(adapter);
            if (!(prior instanceof List)) return false;
            List<?> old = (List<?>)prior;
            int before = old.size(), after = next.size();
            if (prior == next) return false; // possible in-place mutation: preserve original path
            int prefix = 0;
            java.util.Iterator<?> a = old.iterator(), b = next.iterator();
            while (a.hasNext() && b.hasNext()) {
                if (!java.util.Objects.equals(a.next(),b.next())) break;
                prefix++;
            }
            // Only identical-prefix appends or tail removals use exact range notifications.
            // Other updates keep native DiffUtil for small lists; for large wholesale
            // replacements refresh the visible items instead of diffing all pairs.
            Method notify;
            int[] range = null;
            if (prefix == before && prefix == after) {
                data.set(adapter,next);
                return true;
            } else if (prefix == before) {
                notify = adapter.getClass().getMethod("notifyItemRangeInserted",int.class,int.class);
                range = new int[]{before,after-before};
            } else if (prefix == after) {
                notify = adapter.getClass().getMethod("notifyItemRangeRemoved",int.class,int.class);
                range = new int[]{after,before-after};
            } else if (Math.max(before,after) >= 150) {
                notify = adapter.getClass().getMethod("notifyDataSetChanged");
            } else return false;
            notify.setAccessible(true);
            data.set(adapter,next);
            try {
                if (range == null) notify.invoke(adapter); else notify.invoke(adapter,range[0],range[1]);
            } catch (Throwable failure) {
                data.set(adapter,prior);
                return false;
            }
            // Record count and actual geometry after layout, not before first draw.
            if (before == 0 || after/100 != before/100) list.post(() -> logViewport(list));
            return true;
        } catch (Throwable ignored) { return false; }
    }

    /** fo3.c is shared. Leave every other RecyclerView untouched. */
    public static Integer span(View list, Integer original) {
        try {
        if (list != null && list.getTag(POSTER) instanceof int[] && landscape(list)) {
            int width = list.getWidth() > 0 ? list.getWidth() :
                dp(list, list.getResources().getConfiguration().screenWidthDp * .76f);
            return posterColumns(Math.round(width / list.getResources().getDisplayMetrics().density));
        }
        } catch (Throwable e) { CrashLog.note("Categories54 span: " + e); }
        return original;
    }
    private static void resizeGrid(View list) {
        if (!list.isAttachedToWindow() || !landscape(list)) return;
        try {
            Object manager = call(list, "getLayoutManager");
            if (manager == null || !manager.getClass().getName().equals("androidx.recyclerview.widget.GridLayoutManager")) return;
            int wanted = span(list, 3);
            int[] base = (int[]) list.getTag(POSTER);
            if (base != null) {
                int bottom = base[3] + FloatingNavigation.workInset(list);
                if (list.getPaddingBottom() != bottom)
                    list.setPadding(base[0], base[1], base[2], bottom);
            }
            if (((Number) field(manager, "X")).intValue() != wanted)
                invoke(manager, "P1", new Class<?>[]{int.class}, wanted);
        } catch (Throwable e) { error(list, "poster grid", e); }
    }

    public static void navigationInsetChanged(View root) {
        State s = state(root);
        if (s == null) return;
        if (root.isAttachedToWindow() && root.isShown() && landscape(root)) s.viewport.attach(root);
        else s.viewport.restore();
        for (int i = s.workLists.size()-1; i >= 0; i--) {
            View v = s.workLists.get(i).get();
            if (v == null) s.workLists.remove(i);
            else v.post(() -> resizeGrid(v));
        }
    }
    private static final class State {
        final FloatingNavigation.FixedCategoryViewport viewport = new FloatingNavigation.FixedCategoryViewport();
        final List<WeakReference<View>> workLists = new ArrayList<>();
        final Object fragment;
        final ViewGroup root;
        FrameLayout container;
        TextView loading;
        View bar;
        int barHeight, barVisibility;
        boolean wasLandscape;
        final Map<String, TextView> rows = new LinkedHashMap<>();
        Object pending;
        final Runnable switchTask = this::switchPending;
        void switchPending() {
            Object item = pending;
            pending = null;
            if (item == null || failed || !root.isAttachedToWindow() || !landscape(root)) return;
            try { commitSelection(item); }
            catch (Throwable e) { error(root, "select", e); fallback(); }
        }
        LinearLayout shell, sidebar, categories, filters, direction;
        ScrollView categoryScroll;
        TextView title, subtitle;
        View mediaTabs, nativeList;
        Object detailsBinding, detail;
        View directionSpinner;
        List<?> items = new ArrayList<>();
        String selected;
        List<?> directionOptions = new ArrayList<>();
        int directionIndex = -1;
        boolean posted, failed, removing, hiddenNative, viewportActive, initialAligned;
        int previousNativeVisibility;
        State(Object fragment, ViewGroup root) { this.fragment = fragment; this.root = root; this.wasLandscape = landscape(root); }

        void build() {
            Context c = root.getContext();
            shell = new LinearLayout(c);
            shell.setOrientation(LinearLayout.HORIZONTAL);
            shell.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
            shell.setBackgroundColor(BG);
            shell.setClickable(true);
            sidebar = vertical(c);
            sidebar.setBackgroundColor(PANEL);
            sidebar.setPadding(dp(root, 14), dp(root, 12), dp(root, 14), dp(root, 10));
            shell.addView(sidebar, new LinearLayout.LayoutParams(0, -1, 24));
            View separator = new View(c);
            separator.setBackgroundColor(ACTIVE);
            shell.addView(separator, new LinearLayout.LayoutParams(dp(root, 1), -1));
            LinearLayout main = vertical(c);
            main.setPadding(dp(root, 12), dp(root, 8), dp(root, 12), 0);
            shell.addView(main, new LinearLayout.LayoutParams(0, -1, 76));
            title = text(c, "", 24, WHITE);
            title.setTypeface(null, Typeface.BOLD);
            LinearLayout header = new LinearLayout(c);
            header.setOrientation(LinearLayout.HORIZONTAL);
            header.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
            header.addView(title, new LinearLayout.LayoutParams(-2, -1));
            subtitle = text(c, "", 13, MUTED);
            subtitle.setPadding(dp(root,10),0,dp(root,10),0);
            header.addView(subtitle, new LinearLayout.LayoutParams(0, -1, 1));
            main.addView(header, new LinearLayout.LayoutParams(-1, dp(root, 40)));
            container = new FrameLayout(c);
            container.setId(CONTAINER);
            FrameLayout results = new FrameLayout(c);
            results.addView(container, new FrameLayout.LayoutParams(-1, -1));
            loading = text(c, label(root, "جاري التحميل…", "Loading…"), 14, MUTED);
            loading.setGravity(Gravity.CENTER);
            loading.setVisibility(View.GONE);
            results.addView(loading, new FrameLayout.LayoutParams(-1, -1));
            main.addView(results, new LinearLayout.LayoutParams(-1, 0, 1));
            TextView heading = text(c, label(root, "التصنيفات", "Categories"), 18, WHITE);
            heading.setTypeface(null, Typeface.BOLD);
            sidebar.addView(heading, new LinearLayout.LayoutParams(-1, dp(root, 34)));
            categoryScroll = new ScrollView(c);
            categoryScroll.setFillViewport(false);
            categoryScroll.setVerticalScrollBarEnabled(false);
            categories = vertical(c);
            categoryScroll.addView(categories, new ScrollView.LayoutParams(-1, -2));
            sidebar.addView(categoryScroll, new LinearLayout.LayoutParams(-1, dp(root, 9 * 41)));
            filters = vertical(c);
            sidebar.addView(filters, new LinearLayout.LayoutParams(-1, -2));
            // Native root stays in place below the opaque shell and owns its loading/error states.
            root.addView(shell, new ViewGroup.LayoutParams(-1, -1));
            shell.setVisibility(View.GONE);
            root.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob) -> {
                if (r-l != or-ol || b-t != ob-ot) v.post(this::capCategories);
            });
        }
        void capCategories() {
            if (categoryScroll == null || root.getHeight() <= 0 || !landscape(root)) return;
            Rect visible = new Rect();
            root.getWindowVisibleDisplayFrame(visible);
            int[] pos = new int[2];
            root.getLocationOnScreen(pos);
            int height = root.getHeight();
            if (visible.bottom > visible.top)
                height = Math.min(height, visible.bottom - Math.max(pos[1], visible.top));
            // Reserve the title, four filter rows, padding and a safety gap.
            int available = Math.max(dp(root, 41), height - Math.max(dp(root,252),filters.getHeight()) - dp(root,34+22+12));
            int maxRows = Math.max(1, Math.min(9, available / Math.max(1,dp(root,41))));
            int wanted = maxRows * dp(root,41);
            ViewGroup.LayoutParams p = categoryScroll.getLayoutParams();
            if (p != null && p.height != wanted) { p.height = wanted; categoryScroll.setLayoutParams(p); }
        }
        Object manager() throws Exception { return call(fragment, "getChildFragmentManager"); }
        Object restored(Object fm) throws Exception {
            return invoke(fm, "I", new Class<?>[]{String.class}, CHILD);
        }
        Object transaction(Object fm) throws Exception {
            return type(fragment, TRANSACTION).getConstructor(type(fragment, MANAGER)).newInstance(fm);
        }
        void removeRestored() throws Exception {
            Object fm = manager(), old = restored(fm);
            if (old == null || removing) return;
            if (Boolean.TRUE.equals(call(fm, "T"))) return;
            removing = true;
            try {
                Object tx = transaction(fm);
                // BackStackRecord.q is remove(Fragment), verified against dex.
                invoke(tx, "q", new Class<?>[]{type(fragment, FRAGMENT)}, old);
                call(tx, "e"); // synchronous, no navigation/back-stack entry
            } finally { removing = false; }
            detail = null;
            selected = null;
            detailsBinding = null;
            filters.removeAllViews();
        }
        void scheduleRefresh() {
            if (posted) return;
            posted = true;
            root.post(() -> { posted = false; refresh(); });
        }
        void refresh() {
            if (failed) return;
            try {
                if (root != call(fragment, "getView")) return;
                if (!landscape(root)) {
                    shell.setVisibility(View.GONE);
                    restoreNativeList();
                    restoreViewport();
                    restoreBar();
                    pending = null;
                    root.removeCallbacks(switchTask);
                    removeRestored();
                    return;
                }
                hideBar();
                Object recycler = field(field(fragment, "t"), "M");
                nativeList = (View) recycler;
                Object adapter = call(recycler, "getAdapter");
                if (adapter == null) return;
                Object data = field(adapter, "a");
                if (!(data instanceof List) || ((List<?>) data).isEmpty()) return;
                List<?> current = (List<?>) data;
                if (shell.getVisibility() == View.VISIBLE && items.equals(current) && (detail != null || pending != null)) {
                    activateViewport();
                    return;
                }
                Object fm = manager();
                Object old = restored(fm);
                if (old != null && selected == null) {
                    Bundle args = (Bundle) call(old, "getArguments");
                    Object category = args == null ? null : args.getParcelable(ARG);
                    if (category != null) selected = id(category);
                    detail = old;
                }
                boolean changed = !items.equals(current);
                if (changed) items = new ArrayList<>(current);
                if (shell.getVisibility() != View.VISIBLE) shell.setVisibility(View.VISIBLE);
                activateViewport();
                hideBar();
                if (!hiddenNative) { previousNativeVisibility = nativeList.getVisibility(); hiddenNative = true; }
                if (nativeList.getVisibility() != View.GONE) nativeList.setVisibility(View.GONE);
                if (changed) drawCategories();
                Object wanted = null;
                for (Object item : items) if (id(item).equals(selected)) { wanted = item; break; }
                if (wanted == null) wanted = items.get(0);
                if (pending == null && (old == null || !id(wanted).equals(selected))) select(wanted);
            } catch (Throwable e) { error(root, "categories", e); fallback(); }
        }
        String id(Object category) throws Exception { return String.valueOf(field(category, "B")); }
        String name(Object category) throws Exception {
            Object n = field(category, arabic(root) ? "s" : "t");
            if (n == null || n.toString().trim().isEmpty()) n = field(category, arabic(root) ? "t" : "s");
            return n == null ? "" : n.toString();
        }
        void drawCategories() throws Exception {
            categories.removeAllViews();
            rows.clear();
            for (Object item : items) {
                final String key = id(item);
                TextView row = text(root.getContext(), name(item), 15, key.equals(selected) ? WHITE : MUTED);
                rows.put(key, row);
                row.setPadding(dp(root, 12), 0, dp(root, 12), 0);
                row.setBackground(shape(id(item).equals(selected) ? ACTIVE : PANEL, 9, root));
                LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, dp(root, 38));
                p.bottomMargin = dp(root, 3);
                categories.addView(row, p);
                row.setOnClickListener(v -> {
                    try { select(item); }
                    catch (Throwable e) { error(root, "select", e); fallback(); }
                });
            }
        }
        void highlight(String key, boolean active) {
            TextView row = rows.get(key);
            if (row == null) return;
            row.setTextColor(active ? WHITE : MUTED);
            row.setBackground(shape(active ? ACTIVE : PANEL, 9, root));
        }
        void select(Object item) throws Exception {
            if (!landscape(root) || failed || !(item instanceof Parcelable)) return;
            String next = id(item);
            if (next.equals(selected) && (detail != null || pending != null)) return;
            highlight(selected, false);
            selected = next;
            highlight(next, true);
            title.setText(name(item));
            subtitle.setText("");
            container.setVisibility(View.INVISIBLE);
            loading.setVisibility(View.VISIBLE);
            // Coalesce rapid choices. Old results never appear under the new title.
            filters.removeAllViews();
            workLists.clear();
            detailsBinding = null;
            pending = item;
            root.removeCallbacks(switchTask);
            root.postDelayed(switchTask, 80);
        }
        void commitSelection(Object item) throws Exception {
            Object fm = manager();
            if (Boolean.TRUE.equals(call(fm, "T"))) {
                fallback();
                return;
            }
            String next = id(item);
            // Completely fresh CategoryDetailsFragment/ViewModel for each category:
            // native country list, sorting and page counters cannot leak from the old category.
            Object child = type(fragment, PKG + "ox").getConstructor().newInstance();
            Bundle args = new Bundle();
            args.putParcelable(ARG, (Parcelable) item);
            invoke(child, "setArguments", new Class<?>[]{Bundle.class}, args);
            filters.removeAllViews();
            detailsBinding = null; directionSpinner = null; direction = null; mediaTabs = null;
            subtitle.setText("");
            directionOptions = new ArrayList<>(); directionIndex = -1;
            selected = next;
            detail = child;
            title.setText(name(item));
            Object tx = transaction(fm);
            invoke(tx, "f", new Class<?>[]{int.class, type(fragment, FRAGMENT), String.class, int.class},
                CONTAINER, child, CHILD, 2); // OP_REPLACE, local child manager, never NavController
            call(tx, "e");
            log(root, "embedded category " + next);
        }
        void attachDetails(Object child, ViewGroup content) throws Exception {
            Object binding = field(child, "t");
            View pager = (View) field(binding, "Q");
            View tabs = (View) field(binding, "R");
            View country = (View) field(binding, "M");
            View order = (View) field(binding, "N");
            View sort = (View) field(binding, "O");
            View toolbar = (View) field(binding, "P");
            // All required views must exist before altering the original layout.
            if (pager == null || tabs == null || country == null || order == null || sort == null || toolbar == null)
                throw new IllegalStateException("native category binding changed");
            detail = child;
            detailsBinding = binding;
            initialAligned = false;
            directionSpinner = order;
            mediaTabs = tabs;
            tabs.setTag(PAGER, this);
            pager.setTag(PAGER, Boolean.TRUE);
            // Page indices are absolute: 0 = films, 1 = TV. Decouple horizontal
            // pager geometry from RTL; children preserve the real Arabic direction.
            pager.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
            try {
                invoke(pager, "setUserInputEnabled", new Class<?>[]{boolean.class}, false);
            } catch (Throwable e) { CrashLog.note("Categories58 pager setup: " + e); }
            pager.post(() -> alignInitialPager(binding, pager, tabs));
            filters.removeAllViews();
            direction = new LinearLayout(root.getContext());
            direction.setOrientation(LinearLayout.HORIZONTAL);
            direction.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
            addLabel("النوع", "Type");
            move(tabs, filters, dp(root, 38), 0);
            addLabel("الترتيب", "Order");
            direction.setVisibility(View.GONE);
            filters.addView(direction, new LinearLayout.LayoutParams(-1, dp(root, 34)));
            // Keep native direction spinner available until its options bind.
            move(order, filters, dp(root, 34), 0);
            addLabel("الدولة", "Country");
            move(country, filters, dp(root, 36), 0);
            addLabel("ترتيب حسب", "Sort by");
            move(sort, filters, dp(root, 36), 0);
            for (View control : new View[]{country, sort, order}) {
                control.setBackground(shape(ACTIVE, 9, root));
            }
            toolbar.setVisibility(View.GONE);
            // Move the original pager into a full-size panel, NOT a second screen.
            detach(pager);
            for (int i = 0; i < content.getChildCount(); i++) content.getChildAt(i).setVisibility(View.GONE);
            FrameLayout fill = new FrameLayout(root.getContext());
            fill.setBackgroundColor(BG);
            content.addView(fill, new ViewGroup.LayoutParams(-1, -1));
            fill.addView(pager, new FrameLayout.LayoutParams(-1, -1));
            Object vm = call(child, "c2");
            Object category = field(vm, "k");
            selected = id(category);
            title.setText(String.valueOf(field(vm, "l")));
            updateDirection();
            try {
                int position = ((Number) call(tabs,"getSelectedTabPosition")).intValue();
                if (position >= 0) mediaTab(tabs, invoke(tabs,"g",new Class<?>[]{int.class}, position));
            } catch (Throwable ignored) {}
            container.setVisibility(View.VISIBLE);
            loading.setVisibility(View.GONE);
            if (shell.getVisibility() != View.VISIBLE) shell.setVisibility(View.VISIBLE);
            activateViewport();
            hideBar();
            root.post(this::capCategories);
            log(root, "native filters + work pager attached");
        }
        void alignInitialPager(Object binding, View pager, View tabs) {
            if (initialAligned || detailsBinding != binding || pending != null) return;
            try {
                if (call(pager,"getAdapter") == null) return; // binding hook retries once ready
                int index = ((Number)call(tabs,"getSelectedTabPosition")).intValue();
                if (index < 0 || index > 1) index = 0;
                // Use only the pager API; never move its internal RecyclerView directly.
                invoke(pager,"d",new Class<?>[]{int.class,boolean.class},index,false);
                initialAligned = true;
                mediaTab(tabs, invoke(tabs,"g",new Class<?>[]{int.class},index));
                CrashLog.note("Categories57 initial pager index=" + index);
            } catch (Throwable e) { CrashLog.note("Categories57 align: " + e); }
        }
        void addLabel(String ar, String en) {
            TextView t = text(root.getContext(), label(root, ar, en), 12, MUTED);
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, dp(root, 20));
            p.topMargin = dp(root, 5);
            filters.addView(t,p);
        }
        void updateDirection() {
            if (directionSpinner == null || direction == null || detail == null) return;
            try {
                Object vm = call(detail, "c2");
                Object value = call(field(vm, "p"), "getValue");
                if (!(value instanceof List) || ((List<?>) value).isEmpty()) return;
                List<?> options = new ArrayList<>((List<?>) value);
                int index = ((Number) field(vm, "v")).intValue();
                if (options.equals(directionOptions) && index == directionIndex && direction.getVisibility() == View.VISIBLE) return;
                // The segment labels, index and click path are exactly the native spinner's.
                Object adapter = call(directionSpinner, "getSpinnerAdapter");
                adapter.getClass().getMethod("c", int.class);
                directionOptions = options; directionIndex = index;
                direction.removeAllViews();
                for (int i = 0; i < options.size(); i++) {
                    final int at = i;
                    TextView b = text(root.getContext(), String.valueOf(field(options.get(i), "name")), 13,
                        i == index ? BG : MUTED);
                    b.setGravity(Gravity.CENTER);
                    b.setBackground(shape(i == index ? WHITE : ACTIVE, 9, root));
                    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -1, 1);
                    p.setMargins(dp(root, 2), dp(root, 3), dp(root, 2), 0);
                    direction.addView(b, p);
                    b.setOnClickListener(v -> {
                        try {
                            Object a = call(directionSpinner, "getSpinnerAdapter");
                            invoke(a, "c", new Class<?>[]{int.class}, at);
                            updateDirection();
                        } catch (Throwable e) {
                            error(root, "direction", e);
                            direction.setVisibility(View.GONE); directionSpinner.setVisibility(View.VISIBLE);
                        }
                    });
                }
                directionSpinner.setVisibility(View.GONE);
                direction.setVisibility(View.VISIBLE);
            } catch (Throwable e) {
                direction.setVisibility(View.GONE);
                directionSpinner.setVisibility(View.VISIBLE);
            }
        }
        void activateViewport() {
            if (viewportActive || !root.isAttachedToWindow() || !root.isShown()) return;
            viewportActive = true;
            viewport.attach(root);
            FloatingNavigation.categories(root, true);
        }
        void restoreViewport() {
            viewportActive = false;
            FloatingNavigation.categories(root, false);
            viewport.restore();
        }
        void hideBar() {
            if (bar != null || !root.isAttachedToWindow() || !root.isShown()) return;
            Context c = root.getContext();
            int id = c.getResources().getIdentifier("main_app_bar", "id", c.getPackageName());
            if (id == 0) return;
            for (Object p = root.getParent(); p instanceof View; p = ((View)p).getParent()) {
                View found = ((View)p).findViewById(id);
                if (found == null) continue;
                ViewGroup.LayoutParams lp = found.getLayoutParams();
                if (lp == null) return;
                bar = found;
                barHeight = lp.height;
                barVisibility = found.getVisibility();
                found.clearAnimation();
                try { invoke(found, "setExpanded", new Class<?>[]{boolean.class, boolean.class}, false, false); }
                catch (Throwable ignored) {}
                found.setVisibility(View.INVISIBLE);
                if (lp.height != 0) { lp.height = 0; found.setLayoutParams(lp); }
                return;
            }
        }
        void restoreBar() {
            View old = bar;
            bar = null;
            if (old == null) return;
            ViewGroup.LayoutParams lp = old.getLayoutParams();
            if (lp != null && lp.height == 0 && old.getVisibility() == View.INVISIBLE) {
                lp.height = barHeight;
                old.setLayoutParams(lp);
                old.setVisibility(barVisibility);
            }
        }
        void restoreNativeList() {
            if (hiddenNative && nativeList != null) nativeList.setVisibility(previousNativeVisibility);
            hiddenNative = false;
        }
        void fallback() {
            failed = true;
            pending = null;
            root.removeCallbacks(switchTask);
            restoreViewport();
            restoreBar();
            shell.setVisibility(View.GONE);
            restoreNativeList();
            try { removeRestored(); } catch (Throwable e) { error(root, "restore", e); }
        }
    }
}
