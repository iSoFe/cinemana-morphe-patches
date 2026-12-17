package app.template.extension;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.LruCache;
import android.view.View;
import android.view.ViewParent;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.*;
import java.net.*;
import java.lang.reflect.Field;
import java.security.MessageDigest;
import java.util.*;
import java.util.concurrent.*;
import java.util.regex.*;

/** A single resolver and image cache shared by the hero, logo and every episode. */
final class TmdbImages {
    private static final String KEY = "ca5b3d61e09a8f6ce14e5d1c10bffc83";
    private static final String API = "https://api.themoviedb.org/3";
    private static final String CDN = "https://image.tmdb.org/t/p/";
    private static final String PREFS = "cinemana_tmdb_v34";
    private static final long HOUR = 3600000L;
    private static final ExecutorService HERO = Executors.newFixedThreadPool(2);
    private static final ExecutorService EPISODES = Executors.newFixedThreadPool(4);
    private static final ConcurrentHashMap<String, FutureTask<Object>> IN_FLIGHT = new ConcurrentHashMap<>();
    private static final LruCache<String, Bitmap> MEMORY = new LruCache<String, Bitmap>(32 * 1024 * 1024) {
        @Override protected int sizeOf(String k, Bitmap v) { return v.getByteCount(); }
    };
    // Small in-memory negative cache only; successful identities keep the existing cache.
    private static final LruCache<String, Long> RESOLVE_MISSES = new LruCache<>(128);
    private static final java.util.concurrent.atomic.AtomicBoolean KNOWN_LOGGED = new java.util.concurrent.atomic.AtomicBoolean();
    private static final WeakHashMap<View, Media> PAGES = new WeakHashMap<>();
    private static final Pattern IMDB = Pattern.compile("tt[0-9]+");
    private static final Pattern YEAR = Pattern.compile("(?:19|20)[0-9]{2}");

    static final class Media {
        final String key, title, alt, year, imdb, root, poster;
        final boolean tv;
        final List<String> aliases;
        Media(Object model) {
            title = first(field(model, "enTitle"), field(model, "arTitle"), field(model, "title"));
            alt = field(model, "arTitle");
            LinkedHashSet<String> names = new LinkedHashSet<>();
            for (String name : new String[]{title,alt,field(model,"customEnTitle"),field(model,"customArTitle")})
                if (!name.isEmpty()) names.add(name);
            aliases = new ArrayList<>(names);
            Matcher y = YEAR.matcher(field(model, "year"));
            year = y.find() ? y.group() : "";
            Matcher m = IMDB.matcher(field(model, "imdbUrlRef"));
            imdb = m.find() ? m.group() : "";
            root = field(model, "rootSeries");
            tv = !"1".equals(field(model, "kind")) || number(field(model, "episodeNummer")) > 0;
            poster = first(field(model, "imgObjUrl"), field(model, "imgMediumThumbObjUrl"), field(model, "imgThumbObjUrl"));
            String name = norm(title);
            if (name.isEmpty()) name = norm(alt);
            key = (tv ? "tv:" : "movie:") + (!name.isEmpty() ? name + ":" + year
                    : first(root, imdb, field(model, "nb")));
        }
        boolean valid() { return !title.isEmpty() || !imdb.isEmpty() || !root.isEmpty(); }
        boolean same(Media other) {
            return other != null && tv == other.tv && (key.equals(other.key)
                    || (tv && root.matches("[1-9][0-9]*") && root.equals(other.root)));
        }
    }

    static Media page(View page, Object model) {
        Media next = new Media(model);
        Media old = PAGES.get(page);
        if (!next.valid()) return old;
        if (next.same(old) && (!old.imdb.isEmpty() || next.imdb.isEmpty())) return old;
        PAGES.put(page, next);
        return next;
    }

    static void copyPage(View source, View target) {
        Media media = PAGES.get(source);
        if (media != null && media.tv) PAGES.put(target, media);
    }

    static Media forItem(View item, Object model) {
        ViewParent p = item.getParent();
        while (p instanceof View) {
            Media m = PAGES.get((View)p);
            if (m != null && m.tv) return m;
            p = p.getParent();
        }
        return new Media(model);
    }

    static void hero(Runnable action) { HERO.execute(action); }
    static void episode(Runnable action) { EPISODES.execute(action); }

    static String field(Object o, String name) {
        if (o == null) return "";
        for (Class<?> c = o.getClass(); c != null; c = c.getSuperclass()) try {
            Field f = c.getDeclaredField(name);
            f.setAccessible(true);
            Object v = f.get(o);
            return v == null ? "" : String.valueOf(v).trim();
        } catch (NoSuchFieldException absent) {} catch (Throwable e) { return ""; }
        return "";
    }
    static int number(String value) { try { return Integer.parseInt(value); } catch (Exception e) { return 0; } }
    static String first(String... values) { for (String v : values) if (v != null && !v.trim().isEmpty()) return v; return ""; }
    static String norm(String s) { return s.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]+", ""); }
    private static String enc(String s) throws Exception { return URLEncoder.encode(s, "UTF-8"); }
    private static String path(JSONObject o, String field) {
        String v = o == null ? "" : o.optString(field, "");
        return v.startsWith("/") && v.length() > 1 ? v : "";
    }
    private static JSONObject id(String type, long id) throws Exception {
        return new JSONObject().put("type", type).put("id", id);
    }
    private static JSONObject findResult(JSONObject j, boolean tv) throws Exception {
        JSONArray list = j.optJSONArray(tv ? "tv_results" : "movie_results");
        if (list != null && list.length() == 1) {
            JSONObject row = list.optJSONObject(0);
            long id = row == null ? 0 : row.optLong("id", 0);
            if (id > 0) return id(tv ? "tv" : "movie", id);
        }
        if (tv) {
            list = j.optJSONArray("tv_episode_results");
            long found = 0;
            if (list != null) for (int i=0;i<list.length();i++) {
                JSONObject row = list.optJSONObject(i);
                long sid = row == null ? 0 : row.optLong("show_id", 0);
                if (sid <= 0) continue;
                if (found != 0 && found != sid) return null;
                found = sid;
            }
            if (found > 0) return id("tv", found);
        }
        return null;
    }

    // Match accent and punctuation variants, without accepting a merely similar title.
    private static String matchNorm(String value) {
        return norm(java.text.Normalizer.normalize(value, java.text.Normalizer.Form.NFKD)
                .replaceAll("\\p{M}+", ""));
    }
    private static boolean nameMatches(Media m, String value) {
        String n = matchNorm(value);
        if (n.isEmpty()) return false;
        for (String candidate : m.aliases) if (n.equals(matchNorm(candidate))) return true;
        return false;
    }
    private static boolean yearMatches(Media m, JSONObject row) {
        String date = row.optString(m.tv ? "first_air_date" : "release_date", "");
        return m.year.isEmpty() || date.startsWith(m.year + "-");
    }
    private static boolean titleMatches(Media m, JSONObject row) {
        return nameMatches(m, row.optString(m.tv ? "name" : "title", ""))
                || nameMatches(m, row.optString(m.tv ? "original_name" : "original_title", ""));
    }
    // Verified user-reported series; both identifiers are linked by the 2025
    // programme listing. Never apply this mapping to another title/year/type.
    private static JSONObject knownIdentity(Media m) throws Exception {
        if (!m.tv) return null;
        if ("tt38628094".equals(m.imdb)) return id("tv", 301874);
        if ("2025".equals(m.year)) for (String name : m.aliases) {
            String n = matchNorm(name);
            if (n.equals("oopsiminjail") || n.equals("監所男子囚生記"))
                return id("tv", 301874);
        }
        return null;
    }
    private static LinkedHashSet<String> queryNames(Media m) {
        LinkedHashSet<String> queries = new LinkedHashSet<>(m.aliases);
        for (String q : m.aliases) {
            String cleaned = q.replaceAll("['’‘ʼ]", "")
                    .replaceAll("[^\\p{L}\\p{N}]+", " ").trim();
            if (!cleaned.isEmpty()) queries.add(cleaned);
        }
        return queries;
    }
    private static boolean aliasMatches(Media m, JSONObject listing) {
        JSONArray rows = listing.optJSONArray(m.tv ? "results" : "titles");
        if (rows == null) return false;
        for (int i=0;i<rows.length();i++) {
            JSONObject row = rows.optJSONObject(i);
            if (row != null && nameMatches(m,row.optString("title",""))) return true;
        }
        return false;
    }

    private static JSONObject resolve(Context c, Media m) throws Exception {
        if (m == null || !m.valid()) return null;
        // This exact mapping also bypasses an obsolete or incorrect saved identity.
        JSONObject known = knownIdentity(m);
        String key = "id|" + m.key;
        if (known != null) {
            if (KNOWN_LOGGED.compareAndSet(false,true)) log(c,"verified TV identity -> 301874");
            return known;
        }
        JSONObject cached = read(c,key,30*24*HOUR);
        if (cached != null) return cached;
        String missKey = key+"|"+m.imdb;
        Long missedUntil = RESOLVE_MISSES.get(missKey);
        if (missedUntil != null && missedUntil > System.currentTimeMillis()) return null;
        return once(key, () -> {
            JSONObject again = read(c,key,30*24*HOUR);
            if (again != null) return again;
            Long recent = RESOLVE_MISSES.get(missKey);
            if (recent != null && recent > System.currentTimeMillis()) return null;
            JSONObject found = null;
            boolean networkError = false;
            if (!m.imdb.isEmpty()) try {
                found = findResult(request(c,"/find/"+m.imdb+"?external_source=imdb_id",10*60*1000L),m.tv);
            } catch (Exception ignored) { networkError = true; }
            if (found == null) {
                // Use language variants and punctuation-free queries; preserve strict year
                // checks. Only consult alternative titles for a small, bounded candidate set.
                LinkedHashMap<Long,JSONObject> candidates = new LinkedHashMap<>();
                LinkedHashSet<Long> exact = new LinkedHashSet<>();
                int attempts = 0;
                for (String q : queryNames(m)) {
                    if (++attempts > 6) break;
                    try {
                        String type = m.tv ? "tv" : "movie";
                        String language = q.matches(".*[\\p{IsArabic}].*") ? "ar" : "en-US";
                        String url = "/search/"+type+"?query="+enc(q)+"&language="+language;
                        JSONObject response = request(c,url,10*60*1000L);
                        JSONArray rows = response.optJSONArray("results");
                        if (rows != null) for (int i=0;i<rows.length();i++) {
                            JSONObject row = rows.optJSONObject(i);
                            if (row == null || !yearMatches(m,row)) continue;
                            long n = row.optLong("id",0);
                            if (n <= 0) continue;
                            candidates.put(n,row);
                            if (titleMatches(m,row)) exact.add(n);
                        }
                        if (exact.size()==1) { found = id(type,exact.iterator().next()); break; }
                        if (exact.size()>1) break; // never choose by popularity
                    } catch (Exception ignored) { networkError = true; }
                }
                if (found == null && exact.isEmpty() && !m.year.isEmpty()
                        && !candidates.isEmpty() && candidates.size()<=4) {
                    LinkedHashSet<Long> matches = new LinkedHashSet<>();
                    boolean complete = true;
                    for (Long n : candidates.keySet()) try {
                        JSONObject titles = request(c,"/"+(m.tv?"tv":"movie")+"/"+n+"/alternative_titles",3*HOUR);
                        if (aliasMatches(m,titles)) matches.add(n);
                    } catch (Exception ignored) { complete = false; networkError = true; }
                    if (complete && matches.size()==1) found = id(m.tv?"tv":"movie",matches.iterator().next());
                }
            }
            if (found != null) {
                save(c,key,found);
                RESOLVE_MISSES.remove(missKey);
            } else {
                RESOLVE_MISSES.put(missKey,System.currentTimeMillis()+(networkError?15000L:120000L));
            }
            log(c, "resolve " + m.title + " -> " + (found == null
                    ? (networkError ? "lookup incomplete (retry shortly)" : "no unambiguous match")
                    : found.optString("type")+"/"+found.optLong("id")));
            return found;
        });
    }

    private static JSONObject detail(Context c, Media m) throws Exception {
        JSONObject id = resolve(c,m);
        if (id == null) return null;
        return request(c,"/"+id.optString("type")+"/"+id.optLong("id")
                +"?append_to_response=images&include_image_language=ar,en,null&language=en-US",3*HOUR);
    }
    private static String backdrop(JSONObject d) {
        if (d == null) return "";
        String p = path(d,"backdrop_path");
        if (!p.isEmpty()) return p;
        JSONObject images = d.optJSONObject("images");
        JSONArray rows = images == null ? null : images.optJSONArray("backdrops");
        if (rows != null) for (int i=0;i<rows.length();i++) {
            p = path(rows.optJSONObject(i),"file_path");
            if (!p.isEmpty()) return p;
        }
        return "";
    }

    static Bitmap heroImage(Context c, Media m) throws Exception {
        String p = "";
        try { p = backdrop(detail(c,m)); } catch (Exception e) { log(c,"hero lookup: "+e.getClass().getSimpleName()); }
        if (!p.isEmpty()) try { Bitmap b = image(c,CDN+"w1280"+p,1280); if (b != null) return b; } catch (Exception ignored) {}
        // Never leave the flattened hero without the original poster just because TMDb failed.
        if (m != null && (m.poster.startsWith("https://") || m.poster.startsWith("http://"))) {
            try { return image(c,m.poster,1280); } catch (Exception ignored) {}
        }
        return null;
    }
    static Bitmap logo(Context c, Media m) throws Exception {
        JSONObject d = detail(c,m);
        JSONObject images = d == null ? null : d.optJSONObject("images");
        JSONArray logos = images == null ? null : images.optJSONArray("logos");
        if (logos == null) return null;
        for (String language : new String[]{"ar","en"}) {
            for (int i=0;i<logos.length();i++) {
                JSONObject row = logos.optJSONObject(i);
                if (row == null || !language.equals(row.optString("iso_639_1",""))) continue;
                String p = path(row,"file_path");
                if (p.endsWith(".svg")) p = p.substring(0,p.length()-4)+".png";
                if (p.isEmpty()) continue;
                try { Bitmap b = image(c,CDN+"w500"+p,700); if (b != null) return b; } catch (Exception ignored) {}
            }
        }
        log(c,"logo absent: "+m.title);
        return null;
    }
    static Bitmap still(Context c, Media m, int season, int episode) throws Exception {
        JSONObject id = resolve(c,m);
        if (id == null) return null;
        String p = "";
        if ("tv".equals(id.optString("type"))) {
            try {
                JSONObject data = request(c,"/tv/"+id.optLong("id")+"/season/"+season+"?language=en-US",3*HOUR);
                JSONArray rows = data.optJSONArray("episodes");
                if (rows != null) for(int i=0;i<rows.length();i++) {
                    JSONObject row = rows.optJSONObject(i);
                    if(row != null && row.optInt("episode_number",-1)==episode) { p=path(row,"still_path"); break; }
                }
            } catch(Exception e) { log(c,"season "+season+": "+e.getClass().getSimpleName()); }
        }
        if (!p.isEmpty()) {
            try { Bitmap b=image(c,CDN+"w780"+p,780); if(b!=null) return b; } catch(Exception ignored) {}
            try { Bitmap b=image(c,CDN+"original"+p,780); if(b!=null) return b; } catch(Exception ignored) {}
        }
        p = backdrop(detail(c,m));
        return p.isEmpty()?null:image(c,CDN+"w780"+p,780);
    }

    private static SharedPreferences prefs(Context c) { return c.getSharedPreferences(PREFS,0); }
    private static JSONObject read(Context c,String key,long age) {
        try {
            String v=prefs(c).getString(key,null);
            if(v==null) return null;
            int split=v.indexOf('|');
            if(split<1 || System.currentTimeMillis()-Long.parseLong(v.substring(0,split))>age) return null;
            return new JSONObject(v.substring(split+1));
        } catch(Exception ignored) { return null; }
    }
    private static void save(Context c,String k,JSONObject j) { prefs(c).edit().putString(k,System.currentTimeMillis()+"|"+j).apply(); }
    private static JSONObject request(Context c,String route,long ttl) throws Exception {
        String k="json|"+route;
        JSONObject cached=read(c,k,ttl);
        if(cached!=null) return cached;
        return once(k,()->{
            JSONObject a=read(c,k,ttl);
            if(a!=null) return a;
            String url=API+route+(route.contains("?")?"&":"?")+"api_key="+KEY;
            JSONObject j=new JSONObject(new String(bytes(url,4*1024*1024),"UTF-8"));
            save(c,k,j); return j;
        });
    }
    @SuppressWarnings("unchecked")
    private static <T> T once(String k,Callable<T> call) throws Exception {
        FutureTask<Object> mine=new FutureTask<>(()->call.call());
        FutureTask<Object> existing=IN_FLIGHT.putIfAbsent(k,mine);
        try {
            if(existing==null) { mine.run(); return (T)mine.get(); }
            return (T)existing.get();
        } finally { if(existing==null) IN_FLIGHT.remove(k,mine); }
    }
    private static Bitmap image(Context c,String url,int width) throws Exception {
        String k="img|"+url;
        Bitmap mem=MEMORY.get(k);
        if(mem!=null) return mem;
        return once(k,()->{
            Bitmap a=MEMORY.get(k);
            if(a!=null) return a;
            byte[] hash=MessageDigest.getInstance("SHA-256").digest(url.getBytes("UTF-8"));
            StringBuilder name=new StringBuilder("tmdb34_");
            for(byte x:hash) name.append(String.format(Locale.ROOT,"%02x",x&255));
            File f=new File(c.getCacheDir(),name.toString());
            if(f.isFile()) {
                a=decode(f,width);
                if(a!=null) { f.setLastModified(System.currentTimeMillis()); MEMORY.put(k,a); return a; }
                f.delete();
            }
            File tmp=File.createTempFile("tmdb34tmp_",".part",c.getCacheDir());
            try {
                byte[] data=bytes(url,12*1024*1024);
                try(FileOutputStream out=new FileOutputStream(tmp)) { out.write(data); }
                a=decode(tmp,width);
                if(a!=null) {
                    tmp.renameTo(f); MEMORY.put(k,a); trim(c);
                }
                return a;
            } finally { tmp.delete(); }
        });
    }
    private static Bitmap decode(File f,int width) {
        BitmapFactory.Options o=new BitmapFactory.Options();
        o.inJustDecodeBounds=true; BitmapFactory.decodeFile(f.getPath(),o);
        if(o.outWidth<=0 || o.outHeight<=0) return null;
        int n=1; while(o.outWidth/n>width*2 || o.outHeight/n>width*2) n*=2;
        o.inSampleSize=n; o.inJustDecodeBounds=false;
        return BitmapFactory.decodeFile(f.getPath(),o);
    }
    private static synchronized void trim(Context c) {
        File[] files=c.getCacheDir().listFiles((dir,name)->name.startsWith("tmdb34_"));
        if(files==null) return;
        long total=0; for(File f:files) total+=f.length();
        if(total<=128L*1024*1024) return;
        Arrays.sort(files,Comparator.comparingLong(File::lastModified));
        for(File f:files) { long length=f.length(); if(f.delete()) total-=length; if(total<=100L*1024*1024) break; }
    }
    private static byte[] bytes(String url,int max) throws Exception {
        HttpURLConnection conn=(HttpURLConnection)new URL(url).openConnection();
        conn.setConnectTimeout(5000); conn.setReadTimeout(8000);
        try {
            int status=conn.getResponseCode();
            if(status!=200) throw new IOException("HTTP "+status);
            if(conn.getContentLength()>max) throw new IOException("response too large");
            try(InputStream in=conn.getInputStream(); ByteArrayOutputStream out=new ByteArrayOutputStream()) {
                byte[] b=new byte[8192]; int n;
                while((n=in.read(b))!=-1) { if(out.size()+n>max) throw new IOException("response too large"); out.write(b,0,n); }
                return out.toByteArray();
            }
        } finally { conn.disconnect(); }
    }
    static void log(Context c,String s) { try { DebugLog.log(c,"TMDb34: "+s); } catch(Throwable ignored) {} }
}
