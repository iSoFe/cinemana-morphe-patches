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
    private Appearance85(){}
    public static Context wrap(Activity activity,Context base){
        try{
            if(base==null||!"com.shabakaty.cinemana".equals(base.getPackageName()))return base;
            Context application=base.getApplicationContext();
            if(application!=null)app=application;
            int percent=Preferences84.get(base,Option.FONT), theme=Preferences84.get(base,Option.THEME);
            Context result=base;
            // All configuration changes are scoped to the activity context.
            if(percent!=100||theme!=0){
                Configuration override=new Configuration();
                override.fontScale=base.getResources().getConfiguration().fontScale*percent/100f;
                if(theme!=0)override.uiMode=(base.getResources().getConfiguration().uiMode&~Configuration.UI_MODE_NIGHT_MASK)
                    |(Theme87.light(theme)?Configuration.UI_MODE_NIGHT_NO:Configuration.UI_MODE_NIGHT_YES);
                android.view.ContextThemeWrapper wrapped=new android.view.ContextThemeWrapper(base,0);
                wrapped.applyOverrideConfiguration(override);
                result=wrapped;
            }
            if(application!=null)Theme87.apply(application);
            Theme87.apply(result);
            return result;
        }catch(Throwable ignored){return base;}
    }
    static int get(Option o){Context c=app;return c==null?o.defaultValue:Preferences84.get(c,o);}
    static int color(int original,int role){return preview(get(Option.THEME),original,role);}
    static int preview(int theme,int original,int role){return Theme87.role(theme,original,role);}
    static int accent(int original){return Theme87.accent(get(Option.THEME),get(Option.ACCENT),original);}
    static int playerAccent(int original){int v=get(Option.PLAYER_ACCENT);return v<0?(get(Option.ACCENT)<0?original:0xff000000|get(Option.ACCENT)):0xff000000|v;}
    static int onAccent(int original,int base){if(get(Option.ACCENT)<0&&get(Option.PLAYER_ACCENT)<0)return original;return Color.luminance(playerAccent(base))>.179?Color.BLACK:Color.WHITE;}
    static int scale(int value,Option o){int pct=get(o);return pct==100?value:Math.round(value*pct/100f);}
    static float radius(float value){int pct=get(Option.RADIUS);return pct==100?value:value*pct/100f;}
    static long duration(long millis){int pct=get(Option.ANIMATION);return pct==100?millis:Math.round(millis*pct/100.0);}
    static int navHeight(){return scale(56,Option.NAV_SIZE);}
    static int navColor(){return Theme87.withAlpha(color(0xff192a35,PANEL),get(Option.NAV_OPACITY)<<24);}
    static void optional(View v,Option o){
        if(get(o)!=0)return;
        v.setAlpha(0f);v.setVisibility(View.INVISIBLE);v.setClickable(false);v.setFocusable(false);
        v.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
    }
}
