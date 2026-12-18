package app.template.extension;

import android.content.Context;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.graphics.Color;
import android.os.Build;
import android.os.ParcelFileDescriptor;
import app.template.extension.Preferences84.Option;
import java.io.File;
import java.io.FileOutputStream;
import java.util.Map;
import java.util.TreeMap;
import java.util.WeakHashMap;

/** App-local resource colors, using public Android 11+ resource loader.
 * No view tree recoloring, system theme writes, bitmap edits or download state changes.
 */
final class Theme87 {
    static final int ORIGINAL=0, AMOLED=1, GRAPHITE=2, LIGHT=3, DARK=4, SYSTEM=5;
    static final int[][] PALETTES={
        {},
        {0xff000000,0xff151515,0xfff2f2f2,0xffa9a9a9,0xff303030,0xff202020,0xff343434},
        {0xff18191c,0xff25272b,0xfff2f2f4,0xffb4b7bd,0xff414349,0xff303238,0xff454a55},
        {0xfff1f4f7,0xffffffff,0xff182830,0xff647783,0xffdce3e8,0xffeef2f5,0xffd4e4ef},
        {0xff0c0e13,0xff191d26,0xfff2f4f8,0xffa3a9b8,0xff323947,0xff232733,0xff394154}
    };
    private static volatile String state="not applied";
    private Theme87(){}
    static int resolve(int theme){
        if(theme==SYSTEM)return (Resources.getSystem().getConfiguration().uiMode&Configuration.UI_MODE_NIGHT_MASK)==Configuration.UI_MODE_NIGHT_YES?DARK:LIGHT;
        return theme;
    }
    static boolean light(int theme){return resolve(theme)==LIGHT;}
    static int role(int theme,int fallback,int role){
        int n=resolve(theme);
        return n>0&&n<PALETTES.length&&role>=0&&role<PALETTES[n].length?PALETTES[n][role]:fallback;
    }
    static int defaultAccent(int theme,int fallback){return resolve(theme)==ORIGINAL?fallback:light(theme)?0xff246e9e:0xff82c8f2;}
    static int mix(int background,int foreground,float fraction){
        float a=Math.max(0f,Math.min(1f,fraction));
        return Color.rgb(Math.round(Color.red(background)*(1-a)+Color.red(foreground)*a),
            Math.round(Color.green(background)*(1-a)+Color.green(foreground)*a),
            Math.round(Color.blue(background)*(1-a)+Color.blue(foreground)*a));
    }
    static int withAlpha(int color,int original){return (original&0xff000000)|(color&0xffffff);}
    /** Adjust only UI accent foreground for readability against light/dark backgrounds;
     * user selection itself is preserved and exported unchanged. */
    static int readable(int color,int background){
        double bg=Color.luminance(background),fg=Color.luminance(color);
        if((Math.max(bg,fg)+.05)/(Math.min(bg,fg)+.05)>=4.5)return color;
        int target=bg>.179?Color.BLACK:Color.WHITE;
        for(int i=1;i<=20;i++){
            int r=(Color.red(color)*(20-i)+Color.red(target)*i)/20;
            int g=(Color.green(color)*(20-i)+Color.green(target)*i)/20;
            int b=(Color.blue(color)*(20-i)+Color.blue(target)*i)/20;
            int mixed=Color.rgb(r,g,b);double m=Color.luminance(mixed);
            if((Math.max(bg,m)+.05)/(Math.min(bg,m)+.05)>=4.5)return mixed;
        }
        return target;
    }
    static int accent(int theme,int saved,int fallback){
        if(saved<0)return defaultAccent(theme,fallback);
        int value=0xff000000|saved;
        if(resolve(theme)==ORIGINAL)return value;
        return readable(value,role(theme,0xff13252f,Appearance85.PANEL));
    }
    static String status(){return state;}
    static void apply(Context c){
        if(c==null||!"com.shabakaty.cinemana".equals(c.getPackageName()))return;
        try{
            if(Build.VERSION.SDK_INT<30){state="Android < 11";return;}
            android.os.LocaleList locales=c.getResources().getConfiguration().getLocales();
            int label=c.getResources().getIdentifier("settings_txt","string",c.getPackageName());
            String before=label==0?null:c.getResources().getString(label);
            Api30.apply(c);
            if(!locales.equals(c.getResources().getConfiguration().getLocales())||
                (before!=null&&!before.equals(c.getResources().getString(label)))){
                CrashLog.note("Stage88 color provider changed localized resources; reverting");
                Api30.rejectLocale(c);
                throw new IllegalStateException("locale changed by color provider");
            }
        }catch(Throwable e){
            if(Build.VERSION.SDK_INT>=30)try{Api30.clear();}catch(Throwable ignored){}
            state="fallback: "+e.getClass().getSimpleName();CrashLog.note("Theme87 "+state);
        }
    }
    private static final class Api30 {
        private static android.content.res.loader.ResourcesLoader loader;
        private static android.content.res.loader.ResourcesProvider provider;
        private static int lastTheme=-1,lastAccent=-3,failedTheme=-1,failedAccent=-3;
        private static Map<Integer,ThemeTable87.Entry> active=new TreeMap<>();
        private static final WeakHashMap<Resources,Boolean> attached=new WeakHashMap<>();
        static void put(Resources r,String pkg,Map<Integer,ThemeTable87.Entry> map,String name,int color){
            int id=r.getIdentifier(name,"color",pkg);
            if(id==0||!name.equals(r.getResourceEntryName(id))||!"color".equals(r.getResourceTypeName(id))||!pkg.equals(r.getResourcePackageName(id)))
                throw new IllegalArgumentException("missing color "+name);
            map.put(id,new ThemeTable87.Entry(name,color));
        }
        static void apply(Context c)throws Exception{
            Resources r=c.getResources();String pkg=c.getPackageName();
            int theme=resolve(Preferences84.get(c,Option.THEME)),saved=Preferences84.get(c,Option.ACCENT);
            if(theme==failedTheme&&saved==failedAccent)return;
            if(provider!=null&&theme==lastTheme&&saved==lastAccent){
                attach(r);
                if(!matches(r,active)){clear();failedTheme=theme;failedAccent=saved;throw new IllegalStateException("color resolution");}
                return;
            }
            if(theme==ORIGINAL&&saved<0){if(provider!=null)clear();lastTheme=theme;lastAccent=saved;failedTheme=-1;state="original";return;}
            Map<Integer,ThemeTable87.Entry> map=new TreeMap<>();
            if(theme!=ORIGINAL){
                int bg=role(theme,0,Appearance85.BG),panel=role(theme,0,Appearance85.PANEL),ink=role(theme,0,Appearance85.INK),
                    muted=role(theme,0,Appearance85.MUTED),line=role(theme,0,Appearance85.LINE),chip=role(theme,0,Appearance85.CHIP);
                put(r,pkg,map,"colorPrimaryDark",bg);put(r,pkg,map,"colorPrimary",panel);
                put(r,pkg,map,"backgroundTint",bg);put(r,pkg,map,"cardBackgroundColor",panel);
                put(r,pkg,map,"primaryTextColor",ink);put(r,pkg,map,"secondaryTextColor",muted);
                put(r,pkg,map,"grayContrast",line);put(r,pkg,map,"tabsBackground",chip);
                put(r,pkg,map,"bigStone",panel);
                put(r,pkg,map,"colorPrimaryTransparent",withAlpha(panel,0x33000000));
                // Deliberately untouched: raw white/black, contrast-on-artwork, gradients,
                // error/warning colors, cast/player/video and subtitle-specific resources.
            }
            int base=defaultAccent(theme,0xffc4161c),color=accent(theme,saved,base);
            put(r,pkg,map,"colorAccent",color);put(r,pkg,map,"colorAccentAlt",color);
            File f=File.createTempFile("theme87_",".arsc",c.getCacheDir());
            android.content.res.loader.ResourcesProvider next=null;
            try{
                try(FileOutputStream out=new FileOutputStream(f)){out.write(ThemeTable87.build(pkg,map));}
                try(ParcelFileDescriptor fd=ParcelFileDescriptor.open(f,ParcelFileDescriptor.MODE_READ_ONLY)){
                    next=android.content.res.loader.ResourcesProvider.loadFromTable(fd,null);
                }
                if(loader==null)loader=new android.content.res.loader.ResourcesLoader();
                android.content.res.loader.ResourcesProvider prior=provider;
                loader.setProviders(java.util.Collections.singletonList(next));
                provider=next;
                if(prior!=null)try{prior.close();}catch(Throwable ignored){}
                attach(r);
                if(!matches(r,map))throw new IllegalStateException("color override mismatch");
                active=map;lastTheme=theme;lastAccent=saved;failedTheme=-1;
                state="native "+map.size()+" colors";CrashLog.note("Theme87 "+state);
            }catch(Throwable e){
                clear();
                if(next!=null)try{next.close();}catch(Throwable ignored){}
                failedTheme=theme;failedAccent=saved;
                throw new IllegalStateException("resource fallback",e);
            }finally{f.delete();}
        }
        private static boolean matches(Resources r,Map<Integer,ThemeTable87.Entry> map){
            for(Map.Entry<Integer,ThemeTable87.Entry> e:map.entrySet())
                if(r.getColor(e.getKey(),null)!=e.getValue().color)return false;
            return true;
        }
        private static void attach(Resources r){
            if(!attached.containsKey(r)){r.addLoaders(loader);attached.put(r,Boolean.TRUE);}
        }
        private static void rejectLocale(Context c){
            failedTheme=resolve(Preferences84.get(c,Option.THEME));
            failedAccent=Preferences84.get(c,Option.ACCENT);
            clear();
        }
        private static void clear(){
            if(loader!=null)try{loader.clearProviders();}catch(Throwable ignored){}
            if(provider!=null)try{provider.close();}catch(Throwable ignored){}
            provider=null;active=new TreeMap<>();lastTheme=-1;lastAccent=-3;
        }
    }
}
