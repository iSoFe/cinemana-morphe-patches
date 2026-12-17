package app.template.extension;

import org.json.JSONObject;
import java.io.IOException;
import java.net.URLEncoder;
import java.util.concurrent.atomic.AtomicLong;

/** Optional Stage70 remote configuration. Blank until the owner's free Worker is deployed. */
final class TmdbRemote70 {
    private static final String ENDPOINT = "";
    private static final AtomicLong RETRY_AFTER = new AtomicLong();
    private TmdbRemote70() {}
    static boolean enabled() { return ENDPOINT.startsWith("https://") && ENDPOINT.endsWith(".workers.dev"); }
    private static String encode(String value) throws Exception { return URLEncoder.encode(value, "UTF-8"); }
    static JSONObject bundle(TmdbImages.Media m) throws Exception {
        JSONObject q=new JSONObject().put("type",m.tv?"tv":"movie")
            .put("title",m.title).put("year",m.year).put("season",m.tv?Math.max(0,m.season):0)
            .put("aliases",new org.json.JSONArray(m.aliases)).put("imdb",new org.json.JSONArray(m.imdbIds));
        return get("/v1/bundle?q="+encode(q.toString()));
    }
    static JSONObject lookup(String route) throws Exception { return get("/v1/lookup?route="+encode(route)); }
    private static JSONObject get(String path) throws Exception {
        if(!enabled() || System.currentTimeMillis()<RETRY_AFTER.get()) throw new IOException("remote cache unavailable");
        try {
            return new JSONObject(new String(TmdbImages.bytes(ENDPOINT+path, 2*1024*1024, 1800, 3500),"UTF-8"));
        } catch(Exception e) {
            RETRY_AFTER.set(System.currentTimeMillis()+30000L);
            throw e;
        }
    }
}
