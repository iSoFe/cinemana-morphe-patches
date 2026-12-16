package app.template.extension;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.DisplayMetrics;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Video details page, tablet landscape only: taller hero area and a cinematic TMDb backdrop
 * that fades in over the poster. Any failure leaves the page exactly as the app draws it.
 */
public final class DetailsHero {

    private static final String TMDB_KEY = "ca5b3d61e09a8f6ce14e5d1c10bffc83";
    private static final String IMAGE_BASE = "https://image.tmdb.org/t/p/w1280";
    private static final String VIDEO_MODEL = "com.shabakaty.cinemana.domain.models.local.VideoModel";
    private static final String PREFS = "cinemana_tmdb_hero";
    private static final String TAG_PREFIX = "tmdbhero:";
    private static final long RETRY_MISS_MS = 7L * 24L * 60L * 60L * 1000L;
    static final double HERO_FRACTION = 0.60;
    private static final String FADE_TAG = "tmdbhero-fade";
    private static final Pattern IMDB_ID = Pattern.compile("tt\\d+");

    private DetailsHero() {
    }

    private static final boolean DEBUG = true;
    private static final boolean[] SHOWN = new boolean[8];

    private static void dbg(Context ctx, int slot, final String msg) {
        if (!DEBUG || ctx == null || slot < 0 || slot >= SHOWN.length) return;
        synchronized (SHOWN) {
            if (SHOWN[slot]) return;
            SHOWN[slot] = true;
        }
        final Context app = ctx.getApplicationContext();
        if (app == null) return;
        new android.os.Handler(android.os.Looper.getMainLooper()).post(new Runnable() {
            @Override
            public void run() {
                try {
                    DebugLog.log(ctx, msg);
                } catch (Throwable ignored) {
                }
            }
        });
    }

    /** Called at the start of the details page binding (p0 = the binding object). */
    public static void onBind(Object binding) {
        try {
            if (binding == null) return;
            final View root = rootOf(binding);
            if (root == null) return;
            dbg(root.getContext(), 0, "DetailsHero: hook reached");
            Object model = findModel(binding);
            final String imdb = imdbId(model);
            final String kind = stringField(model, "kind");
            String english = stringField(model, "enTitle");
            boolean arabic = "ar".equals(java.util.Locale.getDefault().getLanguage());
            String content = stringField(model, arabic ? "arContent" : "enContent");
            final String story = content != null && content.length() > 0
                    ? content : stringField(model, arabic ? "enContent" : "arContent");
            final String title = english != null && english.length() > 0 ? english : stringField(model, "arTitle");
            root.post(new Runnable() {
                @Override
                public void run() {
                    try {
                        apply(root, imdb, kind);
                        if (isTabletLandscape(root.getContext())) {
                            DetailsContent.apply(root, imdb, kind, title, story);
                        }
                    } catch (Throwable ignored) {
                    }
                }
            });
        } catch (Throwable ignored) {
        }
    }

    private static void apply(View root, String imdb, String kind) {
        Context ctx = root.getContext();
        if (!isTabletLandscape(ctx)) return;
        dbg(ctx, 1, "DetailsHero: tablet landscape, imdb=" + imdb + " kind=" + kind);
        sizeHero(ctx, byName(root, "video_info_appbar"));
        DetailsFrame.apply(root);
        DetailsBars.apply(root);
        // Stage 22: the picture lives behind the whole page; false = the older code below runs
        if (DetailsBackdrop.apply(root, imdb, kind)) return;
        View poster = byName(root, "video_info_poster");
        if (poster == null || !(poster.getParent() instanceof ViewGroup)) {
            dbg(ctx, 2, "DetailsHero: poster view not found");
            return;
        }
        ViewGroup parent = (ViewGroup) poster.getParent();
        ImageView overlay = findOverlay(parent);
        if (imdb == null) {
            if (overlay != null) {
                overlay.setTag(TAG_PREFIX);
                overlay.setAlpha(0f);
            }
            return;
        }
        String wanted = TAG_PREFIX + imdb;
        dbg(ctx, 6, "DetailsHero: video found, imdb=" + imdb + " kind=" + kind);
        if (overlay != null && wanted.equals(overlay.getTag())) return;
        if (overlay == null) {
            overlay = new ImageView(ctx);
            overlay.setScaleType(ImageView.ScaleType.MATRIX);
            overlay.addOnLayoutChangeListener(new View.OnLayoutChangeListener() {
                @Override
                public void onLayoutChange(View v, int l, int t, int r, int b,
                                           int ol, int ot, int or, int ob) {
                    if (v instanceof ImageView) fitTop((ImageView) v);
                }
            });
            parent.addView(overlay, parent.indexOfChild(poster) + 1,
                    new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT));
        }
        addFade(ctx, parent, overlay);
        overlay.setImageDrawable(null);
        overlay.setAlpha(0f);
        overlay.setTag(wanted);
        fetch(ctx.getApplicationContext(), imdb, kind, overlay);
    }

    /** Scale to fill the width and keep the top of the picture (faces, sky) instead of the middle. */
    private static void fitTop(ImageView iv) {
        try {
            android.graphics.drawable.Drawable d = iv.getDrawable();
            int vw = iv.getWidth();
            int vh = iv.getHeight();
            if (d == null || vw <= 0 || vh <= 0) return;
            int bw = d.getIntrinsicWidth();
            int bh = d.getIntrinsicHeight();
            if (bw <= 0 || bh <= 0) return;
            float s = Math.max(vw / (float) bw, vh / (float) bh);
            android.graphics.Matrix m = new android.graphics.Matrix();
            m.setScale(s, s);
            m.postTranslate((vw - bw * s) / 2f, (vh - bh * s) * 0.3f);
            iv.setImageMatrix(m);
        } catch (Throwable ignored) {
        }
    }

    static int pageColor(Context ctx) {
        try {
            int id = ctx.getResources().getIdentifier("colorPrimaryDark", "color", ctx.getPackageName());
            if (id != 0) return ctx.getResources().getColor(id);
        } catch (Throwable ignored) {
        }
        return 0xFF0B0F1A;
    }

    /** A fade into the page colour over the lower part of the hero, so the picture does not end in a hard edge. */
    private static void addFade(Context ctx, ViewGroup parent, ImageView overlay) {
        try {
            for (int i = 0; i < parent.getChildCount(); i++) {
                if (FADE_TAG.equals(parent.getChildAt(i).getTag())) return;
            }
            int bg = pageColor(ctx) | 0xFF000000;
            int rgb = bg & 0x00FFFFFF;
            android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable(
                    android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM,
                    new int[]{rgb, rgb | 0x66000000, rgb | 0xCC000000, bg});
            View fade = new View(ctx);
            fade.setTag(FADE_TAG);
            fade.setBackground(g);
            int h = (int) (ctx.getResources().getDisplayMetrics().heightPixels * HERO_FRACTION * 0.6);
            parent.addView(fade, parent.indexOfChild(overlay) + 1,
                    new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, h));
            ViewGroup.LayoutParams lp = fade.getLayoutParams();
            if (lp instanceof android.widget.FrameLayout.LayoutParams) {
                ((android.widget.FrameLayout.LayoutParams) lp).gravity = android.view.Gravity.BOTTOM;
                fade.setLayoutParams(lp);
            }
        } catch (Throwable ignored) {
        }
    }

    private static boolean isTabletLandscape(Context ctx) {
        Configuration c = ctx.getResources().getConfiguration();
        return c.smallestScreenWidthDp >= 600 && c.orientation == Configuration.ORIENTATION_LANDSCAPE;
    }

    private static void sizeHero(Context ctx, View appbar) {
        if (appbar == null) return;
        ViewGroup.LayoutParams lp = appbar.getLayoutParams();
        if (lp == null) return;
        DisplayMetrics dm = ctx.getResources().getDisplayMetrics();
        int h = (int) (dm.heightPixels * HERO_FRACTION);
        if (lp.height != h) {
            lp.height = h;
            appbar.setLayoutParams(lp);
        }
    }

    private static View byName(View root, String name) {
        Context ctx = root.getContext();
        int id = ctx.getResources().getIdentifier(name, "id", ctx.getPackageName());
        return id == 0 ? null : root.findViewById(id);
    }

    private static ImageView findOverlay(ViewGroup parent) {
        for (int i = 0; i < parent.getChildCount(); i++) {
            View c = parent.getChildAt(i);
            Object t = c.getTag();
            if (c instanceof ImageView && t instanceof String && ((String) t).startsWith(TAG_PREFIX)) {
                return (ImageView) c;
            }
        }
        return null;
    }

    // ---------- finding the view root and the video in the binding ----------

    private static View rootOf(Object binding) {
        try {
            Method m = binding.getClass().getMethod("getRoot");
            m.setAccessible(true);
            Object r = m.invoke(binding);
            if (r instanceof View) return (View) r;
        } catch (Throwable ignored) {
        }
        for (Class<?> c = binding.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
            for (Field f : c.getDeclaredFields()) {
                try {
                    if (!View.class.isAssignableFrom(f.getType())) continue;
                    f.setAccessible(true);
                    Object v = f.get(binding);
                    if (v instanceof View) return ((View) v).getRootView();
                } catch (Throwable ignored) {
                }
            }
        }
        return null;
    }

    private static Object findModel(Object binding) {
        for (Class<?> c = binding.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
            for (Field f : c.getDeclaredFields()) {
                try {
                    if (f.getType().isPrimitive() || View.class.isAssignableFrom(f.getType())) continue;
                    f.setAccessible(true);
                    Object v = f.get(binding);
                    if (v == null) continue;
                    String n = v.getClass().getName();
                    if (n.equals(VIDEO_MODEL)) return v;
                    if (n.startsWith("com.shabakaty.downloader.")) {
                        Object viaGetter = modelFromGetter(v);
                        if (viaGetter != null) return viaGetter;
                        Object inner = innerModel(v);
                        if (inner != null) return inner;
                    }
                } catch (Throwable ignored) {
                }
            }
        }
        return null;
    }

    /** The details page keeps the video inside its view model: a no-argument getter returns it. */
    private static Object modelFromGetter(Object holder) {
        try {
            for (Method m : holder.getClass().getDeclaredMethods()) {
                if (m.getParameterTypes().length != 0) continue;
                if (!VIDEO_MODEL.equals(m.getReturnType().getName())) continue;
                m.setAccessible(true);
                Object r = m.invoke(holder);
                if (r != null) return r;
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static Object innerModel(Object holder) {
        for (Class<?> c = holder.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
            for (Field f : c.getDeclaredFields()) {
                try {
                    if (f.getType().isPrimitive()) continue;
                    f.setAccessible(true);
                    Object v = f.get(holder);
                    if (v != null && v.getClass().getName().equals(VIDEO_MODEL)) return v;
                } catch (Throwable ignored) {
                }
            }
        }
        return null;
    }

    private static String stringField(Object o, String name) {
        if (o == null) return null;
        try {
            Field f = o.getClass().getDeclaredField(name);
            f.setAccessible(true);
            Object v = f.get(o);
            return v instanceof String ? (String) v : null;
        } catch (Throwable t) {
            return null;
        }
    }

    private static String imdbId(Object model) {
        String ref = stringField(model, "imdbUrlRef");
        if (ref == null) return null;
        Matcher m = IMDB_ID.matcher(ref);
        return m.find() ? m.group() : null;
    }

    // ---------- background work: TMDb lookup, local cache, image download ----------

    private static void fetch(final Context app, final String imdb, final String kind, final ImageView overlay) {
        final String wanted = TAG_PREFIX + imdb;
        Thread t = new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    final Bitmap bmp = load(app, imdb, kind);
                    if (bmp == null) {
                        dbg(app, 4, "DetailsHero: no TMDb image for " + imdb);
                        return;
                    }
                    overlay.post(new Runnable() {
                        @Override
                        public void run() {
                            try {
                                if (!wanted.equals(overlay.getTag())) return;
                                overlay.setImageBitmap(bmp);
                                fitTop(overlay);
                                overlay.animate().alpha(1f).setDuration(700L).start();
                                dbg(overlay.getContext(), 3, "DetailsHero: image shown");
                            } catch (Throwable ignored) {
                            }
                        }
                    });
                } catch (Throwable e) {
                    dbg(app, 5, "DetailsHero failed: " + e);
                }
            }
        });
        t.setDaemon(true);
        t.start();
    }

    static Bitmap load(Context app, String imdb, String kind) throws Exception {
        SharedPreferences sp = app.getSharedPreferences(PREFS, 0);
        String saved = sp.getString(imdb, null);
        String path = null;
        if (saved != null) {
            if (saved.startsWith("OK|")) {
                path = saved.substring(3);
            } else if (saved.startsWith("NO|")) {
                try {
                    long when = Long.parseLong(saved.substring(3));
                    if (System.currentTimeMillis() - when < RETRY_MISS_MS) return null;
                } catch (NumberFormatException ignored) {
                }
            }
        }
        if (path == null) {
            path = queryBackdrop(imdb, kind);
            if (path == null) {
                sp.edit().putString(imdb, "NO|" + System.currentTimeMillis()).apply();
                return null;
            }
            sp.edit().putString(imdb, "OK|" + path).apply();
        }
        File file = new File(app.getCacheDir(), "tmdb_hero_" + path.replace('/', '_'));
        if (!file.exists() || file.length() == 0) {
            byte[] data = httpBytes(IMAGE_BASE + path);
            File tmp = new File(file.getPath() + ".tmp");
            FileOutputStream out = new FileOutputStream(tmp);
            try {
                out.write(data);
            } finally {
                out.close();
            }
            if (!tmp.renameTo(file)) return null;
        }
        return BitmapFactory.decodeFile(file.getPath());
    }

    private static String queryBackdrop(String imdb, String kind) throws Exception {
        String url = "https://api.themoviedb.org/3/find/" + imdb
                + "?external_source=imdb_id&api_key=" + TMDB_KEY;
        JSONObject json = new JSONObject(new String(httpBytes(url), "UTF-8"));
        String[] order = "1".equals(kind)
                ? new String[]{"movie_results", "tv_results"}
                : new String[]{"tv_results", "movie_results"};
        for (String key : order) {
            JSONArray arr = json.optJSONArray(key);
            if (arr == null) continue;
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null || o.isNull("backdrop_path")) continue;
                String p = o.optString("backdrop_path", "");
                if (p.length() > 1 && p.charAt(0) == '/') return p;
            }
        }
        return null;
    }

    private static byte[] httpBytes(String url) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(8000);
        c.setReadTimeout(12000);
        try {
            if (c.getResponseCode() != 200) throw new Exception("http " + c.getResponseCode());
            InputStream in = c.getInputStream();
            try {
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) != -1) out.write(buf, 0, n);
                return out.toByteArray();
            } finally {
                in.close();
            }
        } finally {
            c.disconnect();
        }
    }
}
