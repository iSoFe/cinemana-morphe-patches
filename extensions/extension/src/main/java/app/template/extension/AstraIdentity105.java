package app.template.extension;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.InsetDrawable;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import java.lang.reflect.Field;

/** Decorates only the native main toolbar's exact Cinemana title, not its stored navigation label. */
public final class AstraIdentity105 {
    private static final int TAG=0x7e750105;
    private static final String TOOLBAR="androidx.appcompat.widget.Toolbar";
    private static final String APPBAR="com.google.android.material.appbar.AppBarLayout";
    private AstraIdentity105(){}
    static String suffix(String title){
        if("سينمانا".equals(title))return " أسترا";
        if("Cinemana".equals(title))return " Astra";
        return "";
    }
    private static int id(View v,String name){
        return v.getResources().getIdentifier(name,"id",v.getContext().getPackageName());
    }
    private static int dp(View v,float value){return Math.round(v.getResources().getDisplayMetrics().density*value);}
    private static int[] padding(View v){return new int[]{v.getPaddingStart(),v.getPaddingTop(),v.getPaddingEnd(),v.getPaddingBottom()};}
    private static void padding(View v,int[] p){v.setPaddingRelative(p[0],p[1],p[2],p[3]);}
    private static ViewGroup parent(View bar){
        if(!(bar.getParent() instanceof ViewGroup))return null;
        ViewGroup p=(ViewGroup)bar.getParent();
        return APPBAR.equals(p.getClass().getName())&&p.getId()==id(bar,"main_app_bar")?p:null;
    }
    /** Called after the original setTitle(CharSequence); never changes visibility, size or navigation. */
    public static void afterTitle(View bar){
        if(bar==null||!TOOLBAR.equals(bar.getClass().getName()))return;
        try{
            if(bar.getId()!=id(bar,"main_nav_toolbar")||bar.getId()==View.NO_ID)return;
            if(parent(bar)==null){
                // During inflation the existing toolbar can receive its title before it has a parent.
                // Read the latest native title once after insertion, never replay an obsolete title.
                bar.post(()->refresh(bar));return;
            }
            refresh(bar);
        }catch(Throwable ignored){}
    }
    private static void refresh(View bar){
        State state=null;
        try{
            Object old=bar.getTag(TAG);state=old instanceof State?(State)old:null;
            ViewGroup host=parent(bar);
            CharSequence raw=(CharSequence)bar.getClass().getMethod("getTitle").invoke(bar);
            String tail=suffix(raw==null?"":raw.toString());
            if(host==null||tail.isEmpty()){
                if(state!=null){state.restore();bar.setTag(TAG,null);}
                return;
            }
            // 5.3.3 Toolbar.s is the title TextView, verified from setTitle's own field accesses.
            Field field=bar.getClass().getDeclaredField("s");field.setAccessible(true);
            Object child=field.get(bar);
            if(!(child instanceof TextView)||((TextView)child).getParent()!=bar){
                if(state!=null){state.restore();bar.setTag(TAG,null);}return;
            }
            TextView label=(TextView)child;
            if(state!=null&&(state.host!=host||state.label!=label)){
                state.restore();bar.setTag(TAG,null);state=null;
            }
            if(state==null){state=new State(bar,host,label);bar.setTag(TAG,state);}
            state.raw=raw;
            state.apply(tail);
        }catch(Throwable t){
            if(state!=null)try{state.restore();bar.setTag(TAG,null);}catch(Throwable ignored){}
            try{CrashLog.note("Stage105 brand "+t.getClass().getSimpleName());}catch(Throwable ignored){}
        }
    }
    private static final class State {
        final View bar,host;
        final TextView label;
        final Drawable nativeBar,nativeHost;
        final int[] barPadding,hostPadding;
        Drawable capsule,transparent;
        CharSequence raw;
        String decorated;
        State(View bar,ViewGroup host,TextView label){
            this.bar=bar;this.host=host;this.label=label;
            nativeBar=bar.getBackground();nativeHost=host.getBackground();
            barPadding=padding(bar);hostPadding=padding(host);
        }
        void apply(String tail){
            Context c=bar.getContext();
            int fallback=Theme87.isLight(c,Appearance85.get(Preferences84.Option.THEME))?0xfff0f0f0:0xff172b36;
            int colorId=c.getResources().getIdentifier("colorPrimary","color",c.getPackageName());
            if(nativeBar instanceof ColorDrawable)fallback=((ColorDrawable)nativeBar).getColor();
            else if(colorId!=0)fallback=c.getColor(colorId);
            int surface=Appearance85.color(fallback,Appearance85.PANEL);
            int accent=Theme87.readable(Appearance85.accent(0xffc4161c),surface);
            GradientDrawable pill=new GradientDrawable();pill.setColor(surface);
            // A true capsule across the existing toolbar, with small gutters. No altered
            // app-bar height, margins, scroll flags, clipping, elevation or other controls.
            pill.setCornerRadius(dp(bar,64));
            capsule=new InsetDrawable(pill,dp(bar,8),dp(bar,3),dp(bar,8),dp(bar,3));
            WidgetBackground.set(bar,capsule,barPadding);
            transparent=new ColorDrawable(Color.TRANSPARENT);
            WidgetBackground.set(host,transparent,hostPadding);
            SpannableStringBuilder title=new SpannableStringBuilder(raw);
            int start=title.length();title.append(tail);
            title.setSpan(new ForegroundColorSpan(accent),start+1,title.length(),Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            decorated=title.toString();
            // Only the displayed TextView receives the suffix. Toolbar.getTitle(), action
            // bar, original logo, title foreground, menu and content descriptions stay native.
            label.setText(title);
        }
        void restore(){
            if(bar.getBackground()==capsule)WidgetBackground.set(bar,nativeBar,barPadding);
            if(host.getBackground()==transparent)WidgetBackground.set(host,nativeHost,hostPadding);
            if(decorated!=null&&decorated.contentEquals(label.getText()))label.setText(raw);
        }
    }
    private static final class WidgetBackground {
        static void set(View view,Drawable background,int[] old){view.setBackground(background);padding(view,old);}
    }
}
