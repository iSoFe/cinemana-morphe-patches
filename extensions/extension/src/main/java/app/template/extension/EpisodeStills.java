package app.template.extension;

import android.content.Context;
import android.graphics.Bitmap;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import java.lang.reflect.Field;

/** The episode binding and the attached card both refresh the same image token. */
public final class EpisodeStills {
    private EpisodeStills() {}

    public static void onBind(final Object binding) {
        if (binding == null) return;
        try {
            View item = null;
            for (Class<?> type=binding.getClass(); type!=null; type=type.getSuperclass()) {
                try {
                    Field f=type.getDeclaredField("v");
                    f.setAccessible(true);
                    Object v=f.get(binding);
                    if(v instanceof View) { item=(View)v; break; }
                } catch(NoSuchFieldException ignored) {}
            }
            if(item==null) return;
            final View card=item;
            card.post(() -> attach(card.getContext(), card, binding));
        } catch(Throwable ignored) {}
    }

    public static void attach(Context ctx, View item) {
        if(item==null) return;
        int key=idOf(ctx,"dataBinding");
        Object binding=key==0?null:item.getTag(key);
        if(binding!=null) attach(ctx,item,binding);
    }

    static void refresh(View root) {
        if(root==null) return;
        Context ctx=root.getContext();
        int key=idOf(ctx,"video_info_episode_number");
        if(key!=0 && root.getTag(key) instanceof ImageView) { attach(ctx,root); return; }
        if(root instanceof ViewGroup) {
            ViewGroup group=(ViewGroup)root;
            for(int i=0;i<group.getChildCount();i++) refresh(group.getChildAt(i));
        }
    }

    private static void attach(Context ctx, View item, Object binding) {
        try {
            int key=idOf(ctx,"video_info_episode_number");
            if(key==0) return;
            Object tagged=item.getTag(key);
            if(!(tagged instanceof ImageView)) return;
            final ImageView still=(ImageView)tagged;
            final Object model=findModel(binding);
            final int season=TmdbImages.number(TmdbImages.field(model,"season"));
            final int episode=TmdbImages.number(TmdbImages.field(model,"episodeNummer"));
            final TmdbImages.Media media=TmdbImages.forItem(item,model);
            if(model==null || !media.valid() || season<=0 || episode<=0) {
                still.animate().cancel(); still.setTag(null); still.setImageDrawable(null); still.setAlpha(0f);
                return;
            }
            final String token=media.key+"|"+media.imdb+"|"+season+"|"+episode;
            if(token.equals(still.getTag())) {
                Object retry=still.getTag(key);
                if(!(retry instanceof Long) || System.currentTimeMillis() < (Long)retry) return;
            }
            still.setTag(key,null);
            still.animate().cancel();
            still.setTag(token);
            still.setImageDrawable(null);
            still.setBackgroundColor(0xFF14242E); // local skeleton, never blocks the card
            still.setAlpha(1f);
            final Context app=ctx.getApplicationContext();
            TmdbImages.episode(() -> {
                Bitmap result=null;
                try { result=TmdbImages.still(app,media,season,episode); }
                catch(Throwable error) { TmdbImages.log(app,"S"+season+"E"+episode+": "+error.getClass().getSimpleName()); }
                final Bitmap bmp=result;
                still.post(() -> {
                    if(!token.equals(still.getTag())) return;
                    still.setBackgroundColor(0x00000000);
                    if(bmp==null) {
                        still.setImageDrawable(null);
                        still.setAlpha(0f); // app poster remains underneath
                        still.setTag(key,Long.valueOf(System.currentTimeMillis()+30000L));
                    } else {
                        still.setImageBitmap(bmp);
                        still.setAlpha(1f);
                    }
                });
            });
        } catch(Throwable error) { TmdbImages.log(ctx,"episode card: "+error.getClass().getSimpleName()); }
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

    private static int idOf(Context ctx, String name) {
        return ctx.getResources().getIdentifier(name,"id",ctx.getPackageName());
    }
}
