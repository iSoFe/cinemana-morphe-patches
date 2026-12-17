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
    private static final WeakHashMap<View, Media> PAGES = new WeakHashMap<>();
    private static final Pattern IMDB = Pattern.compile("tt[0-9]+");
    private static final Pattern YEAR = Pattern.compile("(?:19|20)[0-9]{2}");

    static final class Media {
        final String key, title, alt, year, imdb, root, poster, nativeId;
        final int season;
        final boolean tv;
        final List<String> aliases;
        final List<String> imdbIds;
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
            imdbIds = imdb.isEmpty()?Collections.emptyList():Collections.singletonList(imdb);
            root = field(model, "rootSeries");
            nativeId = field(model, "nb");
            season = number(field(model, "season"));
            tv = !"1".equals(field(model, "kind")) || number(field(model, "episodeNummer")) > 0;
            poster = first(field(model, "imgObjUrl"), field(model, "imgMediumThumbObjUrl"), field(model, "imgThumbObjUrl"));
            String name = norm(title);
            if (name.isEmpty()) name = norm(alt);
            key = (tv ? "tv:" : "movie:") + (!name.isEmpty() ? name + ":" + year
                    : first(root, imdb, field(model, "nb")));
        }
        Media(Media page, Media item) {
            key=page.key; title=page.title; alt=page.alt; year=page.year;
            imdb=first(page.imdb,item.imdb); root=page.root; poster=page.poster;
            nativeId=page.nativeId; tv=page.tv; season=Math.max(page.season,item.season);
            LinkedHashSet<String> names=new LinkedHashSet<>(page.aliases);
            names.addAll(item.aliases); aliases=new ArrayList<>(names);
            if(aliases.size()>6) aliases.subList(6,aliases.size()).clear();
            LinkedHashSet<String> ids=new LinkedHashSet<>(page.imdbIds);
            ids.addAll(item.imdbIds); imdbIds=new ArrayList<>(ids);
            if(imdbIds.size()>2) imdbIds.subList(2,imdbIds.size()).clear();
        }
        String identityKey() {
            // Cinemana's series ID is not a TMDb ID; use it only as a cache namespace.
            String local = tv && root.matches("[1-9][0-9]*") ? root
                    : (!tv && nativeId.matches("[1-9][0-9]*") ? nativeId : "");
            return "id44|" + key + "|" + local
                    + (local.isEmpty() && title.isEmpty() ? "|" + imdb : "");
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
        if (next.same(old)) {
            Media merged = new Media(old,next);
            PAGES.put(page,merged);
            return merged;
        }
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
            if (m != null && m.tv) {
                Media episode=new Media(model);
                return m.same(episode)?new Media(m,episode):m;
            }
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
    private static LinkedHashSet<String> queryNames(Media m) {
        LinkedHashSet<String> queries = new LinkedHashSet<>(m.aliases);
        for (String q : m.aliases) {
            String cleaned = java.text.Normalizer.normalize(q,java.text.Normalizer.Form.NFKC)
                    .replaceAll("['’‘ʼ]", "")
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

    /** A localized title can be in translations instead of alternative_titles. */
    private static boolean translationMatches(Media m, JSONObject listing) {
        JSONArray rows = listing.optJSONArray("translations");
        if (rows == null) return false;
        for (int i=0;i<rows.length();i++) {
            JSONObject row=rows.optJSONObject(i);
            JSONObject data=row==null?null:row.optJSONObject("data");
            if (data != null && nameMatches(m,data.optString(m.tv?"name":"title",""))) return true;
        }
        return false;
    }
    private static int releaseYear(Media m, JSONObject row) {
        String date = row.optString(m.tv ? "first_air_date" : "release_date","");
        Matcher y=YEAR.matcher(date);
        return y.find()?number(y.group()):0;
    }
    private static boolean distinctive(Media m) {
        // Do not relax dates for very short or generic titles.
        for(String n:m.aliases) if(matchNorm(n).length()>=12) return true;
        return false;
    }
    private static boolean yearNear(Media m, JSONObject row) {
        int expected=number(m.year), actual=releaseYear(m,row);
        return expected>0 && actual>0 && Math.abs(expected-actual)<=1;
    }
    private static String language(String q) {
        for(int i=0;i<q.length();i++) {
            char c=q.charAt(i);
            if(c>=0x0600 && c<=0x08ff) return "ar";
        }
        return "en-US";
    }
    interface Lookup { JSONObject get(String route,long ttl) throws Exception; }
    static final class Resolution {
        final JSONObject identity;
        final String method;
        final boolean incomplete;
        Resolution(JSONObject i,String m,boolean e) { identity=i; method=m; incomplete=e; }
    }
    private static Resolution resolved(Media m,long n,String method) throws Exception {
        return new Resolution(id(m.tv?"tv":"movie",n),method,false);
    }
    /** Pure lookup policy, shared by runtime and deterministic response fixtures. */
    static Resolution resolveUncached(Media m,Lookup lookup) throws Exception {
        boolean incomplete=false;
        for(String external:m.imdbIds) try {
            JSONObject found=findResult(lookup.get("/find/"+external+"?external_source=imdb_id",10*60*1000L),m.tv);
            if(found!=null) return new Resolution(found,"IMDb",false);
        } catch(Exception ignored) { incomplete=true; }

        String type=m.tv?"tv":"movie";
        // The release-year filter makes broad titles cheaper and distinguishes remakes.
        if(!m.year.isEmpty() && !m.title.isEmpty()) try {
            String route="/search/"+type+"?query="+enc(m.title)+"&language="+language(m.title)
                    +(m.tv?"&first_air_date_year=":"&year=")+m.year;
            JSONObject response=lookup.get(route,10*60*1000L);
            JSONArray rows=response.optJSONArray("results");
            LinkedHashSet<Long> matches=new LinkedHashSet<>();
            if(rows!=null && response.optInt("total_results",rows.length())<=rows.length()) {
                for(int i=0;i<rows.length();i++) {
                    JSONObject row=rows.optJSONObject(i);
                    if(row!=null && yearMatches(m,row) && titleMatches(m,row) && row.optLong("id",0)>0)
                        matches.add(row.optLong("id",0));
                }
                if(matches.size()==1) return resolved(m,matches.iterator().next(),"title/year filter");
                if(matches.size()>1) return new Resolution(null,"ambiguous",incomplete);
            }
        } catch(Exception ignored){ incomplete=true; }
        LinkedHashMap<Long,JSONObject> candidates=new LinkedHashMap<>();
        LinkedHashSet<Long> direct=new LinkedHashSet<>(), exactYear=new LinkedHashSet<>();
        int attempts=0;
        boolean truncated=false;
        for(String q:queryNames(m)) {
            if(++attempts>6) { truncated=true; break; }
            try {
                JSONObject response=lookup.get("/search/"+type+"?query="+enc(q)+"&language="+language(q),10*60*1000L);
                JSONArray rows=response.optJSONArray("results");
                int total=response.optInt("total_results",rows==null?0:rows.length());
                if(rows!=null && total>rows.length()) truncated=true;
                if(rows!=null) for(int i=0;i<rows.length();i++) {
                    JSONObject row=rows.optJSONObject(i);
                    if(row==null) continue;
                    long n=row.optLong("id",0);
                    if(n<=0) continue;
                    candidates.put(n,row);
                    if(titleMatches(m,row)) {
                        direct.add(n);
                        if(yearMatches(m,row)) exactYear.add(n);
                    }
                }
                // Exact same title/year is the fast path; multiple same-year matches
                // are not broken by popularity. Unknown year requires more checking.
                if(exactYear.size()==1 && !m.year.isEmpty() && !truncated)
                    return resolved(m,exactYear.iterator().next(),"title/year");
                if(exactYear.size()>1) return new Resolution(null,"ambiguous",incomplete);
            } catch(Exception ignored){ incomplete=true; }
        }
        if(exactYear.size()==1 && !truncated && (!m.year.isEmpty() || (!incomplete && direct.size()==1)))
            return resolved(m,exactYear.iterator().next(),"exact title");

        // Alternative/localized titles are authoritative matching evidence. Limit
        // lookups to a small candidate set, and never accept a partial candidate scan.
        LinkedHashSet<Long> verified=new LinkedHashSet<>(direct);
        LinkedHashSet<Long> aliasYear=new LinkedHashSet<>();
        ArrayList<Long> eligible=new ArrayList<>();
        for(Map.Entry<Long,JSONObject> entry:candidates.entrySet())
            if(yearMatches(m,entry.getValue()) || yearNear(m,entry.getValue()))
                if(!direct.contains(entry.getKey())) eligible.add(entry.getKey());
        boolean complete=eligible.size()<=5 && !truncated;
        if(complete) for(Long n:eligible) {
            try {
                JSONObject titles=lookup.get("/"+type+"/"+n+"/alternative_titles",3*HOUR);
                boolean match=aliasMatches(m,titles);
                if(!match) match=translationMatches(m,lookup.get("/"+type+"/"+n+"/translations",3*HOUR));
                if(match) {
                    verified.add(n);
                    if(yearMatches(m,candidates.get(n))) aliasYear.add(n);
                }
            } catch(Exception ignored){ complete=false; incomplete=true; }
        }
        LinkedHashSet<Long> strict=new LinkedHashSet<>(exactYear);
        strict.addAll(aliasYear);
        if(complete && strict.size()==1) return resolved(m,strict.iterator().next(),"verified localized title/year");
        if(strict.size()>1 || verified.size()>1) return new Resolution(null,"ambiguous",incomplete);

        // Year values can differ around release boundaries; only a unique, distinctive
        // exact/verified name with a +/-1 year difference qualifies. Never guess if
        // search results are truncated, network requests failed, or names collide.
        if(complete && !incomplete && verified.size()==1 && distinctive(m)) {
            long n=verified.iterator().next();
            JSONObject row=candidates.get(n);
            if(yearNear(m,row)) return resolved(m,n,"unique title/near year");
            // A later-season episode may carry its own air year rather than the
            // series premiere. Verify the show's actual span and season count.
            if(m.tv && m.season>1 && releaseYear(m,row)>0 && number(m.year)>releaseYear(m,row)) try {
                JSONObject detail=lookup.get("/tv/"+n+"?language=en-US",3*HOUR);
                Matcher end=YEAR.matcher(detail.optString("last_air_date",""));
                if(end.find() && number(m.year)<=number(end.group())
                        && detail.optInt("number_of_seasons",0)>=m.season)
                    return resolved(m,n,"series air span");
            } catch(Exception ignored){ incomplete=true; }
        }
        return new Resolution(null,"no unambiguous match",incomplete);
    }

    private static JSONObject resolve(Context c, Media m) throws Exception {
        if(m==null || !m.valid()) return null;
        String key=m.identityKey(), missKey=key+"|"+m.imdbIds;
        JSONObject cached=read(c,key,30*24*HOUR);
        if(cached!=null) return cached;
        Long missed=RESOLVE_MISSES.get(missKey);
        if(missed!=null && missed>System.currentTimeMillis()) return null;
        return once(key,()->{
            JSONObject again=read(c,key,30*24*HOUR);
            if(again!=null) return again;
            Long recent=RESOLVE_MISSES.get(missKey);
            if(recent!=null && recent>System.currentTimeMillis()) return null;
            Resolution result=resolveUncached(m,(route,ttl)->request(c,route,ttl));
            JSONObject found=result.identity;
            if(found!=null) {
                save(c,key,found);
                RESOLVE_MISSES.remove(missKey);
            } else RESOLVE_MISSES.put(missKey,System.currentTimeMillis()+(result.incomplete?15000L:120000L));
            log(c,"resolve "+m.title+" ("+m.year+", "+(m.tv?"TV":"movie")+") -> "+
                    (found==null?result.method+(result.incomplete?" (lookup incomplete)":""):
                    found.optString("type")+"/"+found.optLong("id")+" ["+result.method+"]"));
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

    // Downloads artwork must be a real low-resolution still, never a backdrop.
    static byte[] downloadStill65(Context c,Media m,int season,int episode)throws Exception {
        JSONObject id=resolve(c,m);
        if(id==null||!"tv".equals(id.optString("type"))||season<0||episode<=0)return null;
        JSONObject data=request(c,"/tv/"+id.optLong("id")+"/season/"+season+"?language=en-US",3*HOUR);
        JSONArray rows=data==null?null:data.optJSONArray("episodes");
        if(rows!=null)for(int i=0;i<rows.length();i++){
            JSONObject row=rows.optJSONObject(i);
            if(row!=null&&row.optInt("episode_number",-1)==episode){
                String p=path(row,"still_path");return p.isEmpty()?null:bytes(CDN+"w300"+p,512*1024);
            }
        }
        return null;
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
