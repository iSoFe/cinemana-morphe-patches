package app.template.extension;

import android.app.Activity;
import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Color;
import android.view.View;
import app.template.extension.Preferences84.Option;

/** Local appearance preferences. No global configuration or native preference writes. */
public final class Appearance85 {
    static final int BG=0,PANEL=1,INK=2,MUTED=3,LINE=4,CHIP=5,SELECTED=6;
    private static volatile Context app;
    private static final int[][] COLORS={
        {},
        {0xff000000,0xff151515,0xfff2f2f2,0xffa9a9a9,0xff303030,0xff202020,0xff343434},
        {0xff18191c,0xff25272b,0xfff2f2f4,0xffb4b7bd,0xff414349,0xff303238,0xff454a55},
        {0xfff1f4f7,0xffffffff,0xff182830,0xff647783,0xffdce3e8,0xffeef2f5,0xffd4e4ef}
    };
    private Appearance85(){}
    public static Context wrap(Activity activity,Context base){
        try{
            if(base==null||!"com.shabakaty.cinemana".equals(base.getPackageName()))return base;
            Context application=base.getApplicationContext();
            if(application!=null)app=application;
            int percent=Preferences84.get(base,Option.FONT);
            if(percent==100)return base;
            Configuration override=new Configuration();
            override.fontScale=base.getResources().getConfiguration().fontScale*percent/100f;
            android.view.ContextThemeWrapper wrapped=new android.view.ContextThemeWrapper(base,0);
            wrapped.applyOverrideConfiguration(override);
            return wrapped;
        }catch(Throwable ignored){return base;}
    }
    static int get(Option o){Context c=app;return c==null?o.defaultValue:Preferences84.get(c,o);}
    static int color(int original,int role){return preview(get(Option.THEME),original,role);}
    static int preview(int theme,int original,int role){return theme>0&&theme<COLORS.length&&role>=0&&role<COLORS[theme].length?COLORS[theme][role]:original;}
    static int accent(int original){int v=get(Option.ACCENT);return v<0?original:0xff000000|v;}
    static int playerAccent(int original){int v=get(Option.PLAYER_ACCENT);return v<0?accent(original):0xff000000|v;}
    static int onAccent(int original,int base){if(get(Option.ACCENT)<0&&get(Option.PLAYER_ACCENT)<0)return original;return Color.luminance(playerAccent(base))>.179?Color.BLACK:Color.WHITE;}
    static int scale(int value,Option o){int pct=get(o);return pct==100?value:Math.round(value*pct/100f);}
    static float radius(float value){int pct=get(Option.RADIUS);return pct==100?value:value*pct/100f;}
    static long duration(long millis){int pct=get(Option.ANIMATION);return pct==100?millis:Math.round(millis*pct/100.0);}
    static int navHeight(){return scale(56,Option.NAV_SIZE);}
    static int navColor(){int theme=get(Option.THEME);int rgb=theme==1?0x151515:theme==2?0x25272b:0x192a35;return (get(Option.NAV_OPACITY)<<24)|rgb;}
    static void optional(View v,Option o){
        if(get(o)!=0)return;
        v.setAlpha(0f);v.setVisibility(View.INVISIBLE);v.setClickable(false);v.setFocusable(false);
        v.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
    }
}
