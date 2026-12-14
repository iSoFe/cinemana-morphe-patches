package app.template.extension;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.ImageView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.HashSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Gives every episode card its own picture from TMDb (the episode still).
 * Series id comes from the IMDb id of the show, then one request per season gives all the stills.
 * Without a picture the card keeps the image the app already shows.
 */
public final class EpisodeStills {

    /** Short on-screen messages (each one shown once). Set to false once confirmed. */
    private static final boolean DEBUG = true;

    private static final String TMDB_KEY = "ca5b3d61e09a8f6ce14e5d1c10bffc83";
    private static final String IMAGE_BASE = "https://image.tmdb.org/t/p/original";
    private static final String PREFS = "cinemana_tmdb_eps";
    private static final long DAY_MS = 24L * 60L * 60L * 1000L;
    private static final long RETRY_MISS_MS = 7L * DAY_MS;
    private static final Pattern IMDB_ID = Pattern.compile("tt\\d+");
    private static final Object LOCK = new Object();
    private static final HashSet<String> SHOWN = new HashSet<String>();

    private EpisodeStills() {
    }

    /** Called for every episode item that is added to the row (the item was already rebuilt as a card). */
    public static void attach(Context ctx, View item) {
        try {
            Object stillObj = item.getTag(idOf(ctx, "video_info_episode_number"));
            if (!(stillObj instanceof ImageView)) return;
            ImageView still = (ImageView) stillObj;
            int bindKey = idOf(ctx, "dataBinding");
            Object binding = bindKey == 0 ? null : item.getTag(bindKey);
            if (binding == null) {
                dbg(ctx, "nobinding", "EpisodeStills: item binding not found");
                return;
            }
            Object model = findModel(binding);
            if (model == null) {
                dbg(ctx, "nomodel", "EpisodeStills: no episode data in the item binding");
                return;
            }
            String imdb = imdbId(model);
            int season = toInt(stringField(model, "season"));
            int episode = toInt(stringField(model, "episodeNummer"));
            dbg(ctx, "found", "EpisodeStills: " + imdb + " S" + season + "E" + episode);
            if (imdb == null || season <= 0 || episode <= 0) {
                still.setTag(null);
                still.setAlpha(0f);
                still.setImageDrawable(null);
                return;
            }
            String token = "ep:" + imdb + ":" + season + ":" + episode;
            if (token.equals(still.getTag())) return;
            still.setTag(token);
            still.setImageDrawable(null);
            still.setAlpha(0f);
            fetch(ctx.getApplicationContext(), imdb, season, episode, still, token);
        } catch (Throwable t) {
            dbg(ctx, "err", "EpisodeStills error: " + t);
        }
    }

    private static void fetch(final Context app, final String imdb, final int season, final int episode,
                              final ImageView still, final String token) {
        Thread t = new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    final Bitmap bmp = load(app, imdb, season, episode);
                    if (bmp == null) {
                        dbg(app, "nostill", "EpisodeStills: no TMDb image for S" + season + "E" + episode);
                        return;
                    }
                    still.post(new Runnable() {
                        @Override
                        public void run() {
                            try {
                                if (!token.equals(still.getTag())) return;
                                still.setImageBitmap(bmp);
                                still.animate().alpha(1f).setDuration(400L).start();
                                dbg(still.getContext(), "shown", "EpisodeStills: image shown");
                            } catch (Throwable ignored) {
                            }
                        }
                    });
                } catch (Throwable e) {
                    dbg(app, "fail", "EpisodeStills failed: " + e);
                }
            }
        });
        t.setDaemon(true);
        t.start();
    }

    private static Bitmap load(Context app, String imdb, int season, int episode) throws Exception {
        String path = stillPath(app, imdb, season, episode);
        if (path == null) return null;
        File file = new File(app.getCacheDir(), "tmdb_still_" + path.replace('/', '_'));
        if (!file.exists() || file.length() == 0) {
            byte[] data = httpBytes(IMAGE_BASE + path);
            File tmp = new File(file.getPath() + "." + Thread.currentThread().getId() + ".tmp");
            FileOutputStream out = new FileOutputStream(tmp);
            try {
                out.write(data);
            } finally {
                out.close();
            }
            if (!tmp.renameTo(file)) tmp.delete();
            if (!file.exists()) return null;
        }
        return decode(file.getPath(), 960);
    }

    private static Bitmap decode(String path, int maxWidth) {
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(path, o);
        int sample = 1;
        if (o.outWidth > 0) {
            while (o.outWidth / (sample * 2) >= maxWidth) sample *= 2;
        }
        o.inJustDecodeBounds = false;
        o.inSampleSize = sample;
        return BitmapFactory.decodeFile(path, o);
    }

    // ---------- TMDb: show id, season stills, cache ----------

    private static String stillPath(Context app, String imdb, int season, int episode) throws Exception {
        synchronized (LOCK) {
            SharedPreferences sp = app.getSharedPreferences(PREFS, 0);
            long now = System.currentTimeMillis();

            String tvKey = "TV|" + imdb;
            String tv = sp.getString(tvKey, null);
            String tvId = null;
            if (tv != null && tv.startsWith("OK|")) {
                tvId = tv.substring(3);
            } else if (tv != null && tv.startsWith("NO|") && now - parseLong(tv.substring(3)) < RETRY_MISS_MS) {
                return null;
            }
            if (tvId == null) {
                tvId = queryTvId(imdb);
                if (tvId == null) {
                    sp.edit().putString(tvKey, "NO|" + now).apply();
                    return null;
                }
                sp.edit().putString(tvKey, "OK|" + tvId).apply();
            }

            String seasonKey = "S|" + tvId + "|" + season;
            String raw = sp.getString(seasonKey, null);
            String map = null;
            if (raw != null) {
                int bar = raw.indexOf('|');
                if (bar > 0) {
                    long when = parseLong(raw.substring(0, bar));
                    String data = raw.substring(bar + 1);
                    long maxAge = data.length() == 0 ? DAY_MS : 14L * DAY_MS;
                    if (now - when < maxAge) map = data;
                }
            }
            if (map == null) {
                map = querySeason(tvId, season);
                sp.edit().putString(seasonKey, now + "|" + map).apply();
            }
            return pick(map, episode);
        }
    }

    private static String pick(String map, int episode) {
        if (map == null || map.length() == 0) return null;
        String[] parts = map.split(",");
        for (String part : parts) {
            int colon = part.indexOf(':');
            if (colon <= 0) continue;
            if (toInt(part.substring(0, colon)) == episode) {
                String p = part.substring(colon + 1);
                return p.length() > 1 ? p : null;
            }
        }
        return null;
    }

    private static String queryTvId(String imdb) throws Exception {
        String url = "https://api.themoviedb.org/3/find/" + imdb
                + "?external_source=imdb_id&api_key=" + TMDB_KEY;
        JSONObject json = new JSONObject(new String(httpBytes(url), "UTF-8"));
        JSONArray arr = json.optJSONArray("tv_results");
        if (arr == null) return null;
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o == null) continue;
            long id = o.optLong("id", 0L);
            if (id > 0L) return String.valueOf(id);
        }
        return null;
    }

    /** Returns "1:/a.jpg,2:/b.jpg" (empty when the season has no stills or does not exist). */
    private static String querySeason(String tvId, int season) throws Exception {
        String url = "https://api.themoviedb.org/3/tv/" + tvId + "/season/" + season + "?api_key=" + TMDB_KEY;
        JSONObject json;
        try {
            json = new JSONObject(new String(httpBytes(url), "UTF-8"));
        } catch (Exception e) {
            if ("http 404".equals(e.getMessage())) return "";
            throw e;
        }
        JSONArray eps = json.optJSONArray("episodes");
        StringBuilder sb = new StringBuilder();
        if (eps != null) {
            for (int i = 0; i < eps.length(); i++) {
                JSONObject o = eps.optJSONObject(i);
                if (o == null || o.isNull("still_path")) continue;
                String p = o.optString("still_path", "");
                int n = o.optInt("episode_number", 0);
                if (n > 0 && p.length() > 1 && p.charAt(0) == '/') {
                    if (sb.length() > 0) sb.append(',');
                    sb.append(n).append(':').append(p);
                }
            }
        }
        return sb.toString();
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

    // ---------- finding the episode data in the item binding ----------

    private static Object findModel(Object binding) {
        for (Class<?> c = binding.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
            for (Field f : c.getDeclaredFields()) {
                try {
                    if (f.getType().isPrimitive() || View.class.isAssignableFrom(f.getType())) continue;
                    f.setAccessible(true);
                    Object v = f.get(binding);
                    if (v == null) continue;
                    if (looksLikeVideo(v)) return v;
                    if (v.getClass().getName().startsWith("com.shabakaty.")) {
                        Object inner = innerModel(v);
                        if (inner != null) return inner;
                    }
                } catch (Throwable ignored) {
                }
            }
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
                    if (v != null && looksLikeVideo(v)) return v;
                } catch (Throwable ignored) {
                }
            }
        }
        return null;
    }

    private static boolean looksLikeVideo(Object o) {
        try {
            o.getClass().getDeclaredField("imdbUrlRef");
            o.getClass().getDeclaredField("episodeNummer");
            return true;
        } catch (Throwable t) {
            return false;
        }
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

    // ---------- small helpers ----------

    private static int toInt(String s) {
        if (s == null) return 0;
        try {
            return Integer.parseInt(s.trim());
        } catch (Throwable t) {
            return 0;
        }
    }

    private static long parseLong(String s) {
        try {
            return Long.parseLong(s);
        } catch (Throwable t) {
            return 0L;
        }
    }

    private static int idOf(Context ctx, String name) {
        return ctx.getResources().getIdentifier(name, "id", ctx.getPackageName());
    }

    private static void dbg(Context ctx, String key, final String msg) {
        if (!DEBUG || ctx == null) return;
        synchronized (SHOWN) {
            if (!SHOWN.add(key)) return;
        }
        final Context app = ctx.getApplicationContext();
        if (app == null) return;
        new Handler(Looper.getMainLooper()).post(new Runnable() {
            @Override
            public void run() {
                try {
                    Toast.makeText(app, msg, Toast.LENGTH_SHORT).show();
                } catch (Throwable ignored) {
                }
            }
        });
    }
}
