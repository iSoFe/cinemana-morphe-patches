package app.template.extension;

import android.app.AlertDialog;
import android.app.Dialog;
import android.content.Context;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import app.template.extension.Preferences84.Option;

/** Extend only the native settings list. Original three entries, IDs, and listeners stay intact. */
final class UnifiedSettings84 {
    private static final int TAG=0x7e840001;
    private static final String[] AR={"المشغل والإيماءات","التنزيلات","الصور ومتابعة المشاهدة","متقدم"};
    private static final String[] EN={"Player and gestures","Downloads","Artwork and continue watching","Advanced"};
    private UnifiedSettings84(){}
    static void install(View root){
        if(root==null||root.getTag(TAG)!=null)return;
        LinearLayout added=null;
        try{
            if(!(root instanceof ScrollView))return;
            View[] nativeRows=new View[3];String[] names={"settings_general_item","settings_filter_item","settings_subtitles_item"};
            for(int i=0;i<3;i++){
                int id=root.getResources().getIdentifier(names[i],"id",root.getContext().getPackageName());
                nativeRows[i]=id==0?null:root.findViewById(id);
                if(nativeRows[i]==null)return;
            }
            ViewGroup parent=(ViewGroup)nativeRows[0].getParent();
            if(!"androidx.appcompat.widget.LinearLayoutCompat".equals(parent.getClass().getName())
                    ||parent!=nativeRows[1].getParent()||parent!=nativeRows[2].getParent()||parent.getChildCount()!=3)return;
            Context c=root.getContext();Palette p=new Palette(c);boolean ar=arabic(c);
            added=column(c);added.setPadding(dp(c,12),dp(c,14),dp(c,12),dp(c,14));
            TextView title=text(c,ar?"التخصيص":"Customization",13,p.muted);
            title.setPadding(dp(c,12),0,0,dp(c,8));added.addView(title);
            LinearLayout group=group(c,p);added.addView(group);
            for(int i=0;i<AR.length;i++){
                final int section=i;
                if(i>0)divider(group,c,p);
                row(group,c,p,ar?AR[i]:EN[i],"",()->open(c,section));
            }
            parent.addView(added,new ViewGroup.LayoutParams(-1,-2));
            root.setTag(TAG,Boolean.TRUE);
            CrashLog.note("Settings84 installed");
        }catch(Throwable e){
            if(added!=null&&added.getParent() instanceof ViewGroup)((ViewGroup)added.getParent()).removeView(added);
            CrashLog.note("Settings84 install: "+e.getClass().getSimpleName());
        }
    }
    private static boolean arabic(Context c){return "ar".equals(c.getResources().getConfiguration().getLocales().get(0).getLanguage());}
    private static int dp(Context c,float d){return Math.round(c.getResources().getDisplayMetrics().density*d);}
    private static final class Palette{
        final int bg,panel,ink,muted,line,accent;
        Palette(Context c){
            int value=0;
            try{int id=c.getResources().getIdentifier("primaryTextColor","color",c.getPackageName());if(id!=0)value=c.getResources().getColor(id,c.getTheme());}catch(Throwable ignored){}
            boolean dark=value==0?(c.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)!=Configuration.UI_MODE_NIGHT_NO:
                Color.red(value)+Color.green(value)+Color.blue(value)>384;
            bg=dark?0xff06151e:0xfff1f4f7;panel=dark?0xff13252f:0xffffffff;ink=dark?0xffeef2f5:0xff182830;
            muted=dark?0xff9aadb9:0xff647783;line=dark?0xff243640:0xffe0e6ea;accent=dark?0xff82c8f2:0xff246e9e;
        }
    }
    private static GradientDrawable shape(Context c,int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(c,radius));return d;}
    private static LinearLayout column(Context c){LinearLayout l=new LinearLayout(c);l.setOrientation(LinearLayout.VERTICAL);return l;}
    private static TextView text(Context c,String s,int size,int color){
        TextView t=new TextView(c);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);return t;
    }
    private static LinearLayout group(Context c,Palette p){LinearLayout l=column(c);l.setBackground(shape(c,p.panel,16));l.setClipToOutline(true);return l;}
    private static void divider(LinearLayout g,Context c,Palette p){View line=new View(c);line.setBackgroundColor(p.line);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(c,1));lp.setMarginStart(dp(c,16));lp.setMarginEnd(dp(c,16));g.addView(line,lp);}
    private static LinearLayout line(Context c){
        LinearLayout r=new LinearLayout(c);r.setGravity(Gravity.CENTER_VERTICAL);r.setPaddingRelative(dp(c,16),dp(c,12),dp(c,16),dp(c,12));r.setMinimumHeight(dp(c,56));return r;
    }
    private static void row(LinearLayout g,Context c,Palette p,String label,String value,Runnable click){
        LinearLayout r=line(c);TextView t=text(c,label,16,p.ink);r.addView(t,new LinearLayout.LayoutParams(0,-2,1));
        if(!value.isEmpty()){TextView v=text(c,value,14,p.muted);v.setMaxWidth(dp(c,Math.min(240,c.getResources().getConfiguration().screenWidthDp/3)));v.setPaddingRelative(dp(c,8),0,dp(c,8),0);r.addView(v,new LinearLayout.LayoutParams(-2,-2));}
        TextView arrow=text(c,arabic(c)?"‹":"›",23,p.muted);r.addView(arrow);
        r.setBackground(new RippleDrawable(ColorStateList.valueOf(0x2082c8f2),null,shape(c,Color.WHITE,0)));
        r.setFocusable(true);r.setOnClickListener(v->{try{click.run();}catch(Throwable e){CrashLog.note("Settings84 action: "+e.getClass().getSimpleName());}});g.addView(r);
    }
    private static void toggle(LinearLayout g,Context c,Palette p,String label,Option o){
        LinearLayout r=line(c);TextView t=text(c,label,16,p.ink);r.addView(t,new LinearLayout.LayoutParams(0,-2,1));
        Switch sw=new Switch(c);sw.setContentDescription(label);sw.setChecked(Preferences84.enabled(c,o));r.addView(sw);
        sw.setOnCheckedChangeListener((button,checked)->{
            try{Preferences84.put(c,o,checked?1:0);if(o==Option.BOOST&&!checked)SwipeGestures.clearBoost84();}
            catch(Throwable e){CrashLog.note("Settings84 toggle: "+e.getClass().getSimpleName());}
        });g.addView(r);
    }
    private static void choice(LinearLayout g,Context c,Palette p,String label,Option o,int[] values,String[] labels,Runnable refresh){
        int current=Preferences84.get(c,o),idx=0;for(int i=0;i<values.length;i++)if(values[i]==current)idx=i;
        final int selected=idx;
        row(g,c,p,label,labels[idx],()->new AlertDialog.Builder(c).setTitle(label)
            .setSingleChoiceItems(labels,selected,(d,which)->{try{Preferences84.put(c,o,values[which]);d.dismiss();refresh.run();}catch(Throwable e){CrashLog.note("Settings84 choice: "+e.getClass().getSimpleName());}})
            .setNegativeButton(arabic(c)?"إلغاء":"Cancel",null).show());
    }
    private static void heading(LinearLayout parent,Context c,Palette p,String s){
        TextView t=text(c,s,13,p.muted);t.setPaddingRelative(dp(c,8),dp(c,14),dp(c,8),dp(c,7));parent.addView(t);
    }
    private static void open(Context c,int start){
        Dialog dialog=new Dialog(c);dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        Palette p=new Palette(c);boolean ar=arabic(c);
        LinearLayout root=column(c);root.setBackgroundColor(p.bg);root.setLayoutDirection(ar?View.LAYOUT_DIRECTION_RTL:View.LAYOUT_DIRECTION_LTR);
        LinearLayout header=line(c);TextView title=text(c,ar?"الإعدادات":"Settings",20,p.ink);title.setTypeface(null,Typeface.BOLD);header.addView(title,new LinearLayout.LayoutParams(0,-2,1));
        TextView done=text(c,ar?"تم":"Done",16,p.accent);done.setPadding(dp(c,12),dp(c,8),dp(c,12),dp(c,8));done.setOnClickListener(v->dialog.dismiss());header.addView(done);root.addView(header);
        Configuration cfg=c.getResources().getConfiguration();boolean wide=cfg.screenWidthDp>=760 && cfg.orientation==Configuration.ORIENTATION_LANDSCAPE;
        LinearLayout body=new LinearLayout(c);body.setOrientation(wide?LinearLayout.HORIZONTAL:LinearLayout.VERTICAL);root.addView(body,new LinearLayout.LayoutParams(-1,0,1));
        ScrollView navScroll=new ScrollView(c);LinearLayout nav=column(c);nav.setPadding(dp(c,12),dp(c,4),dp(c,12),dp(c,4));navScroll.addView(nav);
        body.addView(navScroll,wide?new LinearLayout.LayoutParams(dp(c,230),-1):new LinearLayout.LayoutParams(-1,dp(c,196)));
        ScrollView scroll=new ScrollView(c);LinearLayout detail=column(c);detail.setPadding(dp(c,16),dp(c,8),dp(c,16),dp(c,18));scroll.addView(detail);
        body.addView(scroll,wide?new LinearLayout.LayoutParams(0,-1,1):new LinearLayout.LayoutParams(-1,0,1));
        int[] section={start};Runnable[] show=new Runnable[1];
        show[0]=()->{
            nav.removeAllViews();detail.removeAllViews();
            for(int i=0;i<AR.length;i++){final int n=i;TextView t=text(c,ar?AR[i]:EN[i],15,i==section[0]?p.accent:p.ink);
                t.setMinimumHeight(dp(c,46));t.setPaddingRelative(dp(c,12),dp(c,8),dp(c,12),dp(c,8));if(i==section[0])t.setBackground(shape(c,p.panel,12));
                t.setOnClickListener(v->{section[0]=n;show[0].run();scroll.scrollTo(0,0);});nav.addView(t);}
            TextView h=text(c,ar?AR[section[0]]:EN[section[0]],23,p.ink);h.setTypeface(null,Typeface.BOLD);detail.addView(h);
            fill(detail,c,p,ar,section[0],show[0]);
        };
        show[0].run();dialog.setContentView(root);dialog.show();
        Window w=dialog.getWindow();if(w!=null){w.setBackgroundDrawable(new ColorDrawable(p.bg));w.setLayout(-1,-1);}
    }
    private static void fill(LinearLayout detail,Context c,Palette p,boolean ar,int section,Runnable refresh){
        LinearLayout g=group(c,p);
        if(section==0){
            heading(detail,c,p,ar?"السحب":"Swipes");detail.addView(g);
            toggle(g,c,p,ar?"إيماءة الصوت":"Volume gesture",Option.VOLUME);divider(g,c,p);
            toggle(g,c,p,ar?"إيماءة السطوع":"Brightness gesture",Option.BRIGHTNESS);divider(g,c,p);
            toggle(g,c,p,ar?"رفع الصوت إلى 150%":"Volume boost to 150%",Option.BOOST);divider(g,c,p);
            toggle(g,c,p,ar?"السطوع التلقائي عند الحد الأدنى":"Auto brightness at minimum",Option.AUTO_BRIGHTNESS);divider(g,c,p);
            String[] sensitivity=ar?new String[]{"مرتفعة","عادية","منخفضة"}:new String[]{"High","Normal","Low"};
            choice(g,c,p,ar?"حساسية الصوت":"Volume sensitivity",Option.VOLUME_SENSITIVITY,new int[]{60,80,100},sensitivity,refresh);divider(g,c,p);
            choice(g,c,p,ar?"حساسية السطوع":"Brightness sensitivity",Option.BRIGHTNESS_SENSITIVITY,new int[]{60,80,100},sensitivity,refresh);divider(g,c,p);
            choice(g,c,p,ar?"المسافة عن الحواف":"Edge margin",Option.EDGE,new int[]{16,28,40},new String[]{"16 dp","28 dp","40 dp"},refresh);
            heading(detail,c,p,ar?"الضغط المطوّل":"Hold to speed");g=group(c,p);detail.addView(g);
            choice(g,c,p,ar?"سرعة الضغط المطوّل":"Hold speed",Option.HOLD,new int[]{125,150,175,200,250,300},new String[]{"1.25×","1.5×","1.75×","2×","2.5×","3×"},refresh);
        }else if(section==1){
            heading(detail,c,p,ar?"الجودة الافتراضية للموسم":"Default season quality");detail.addView(g);
            choice(g,c,p,ar?"تنزيل الموسم":"Season downloads",Option.SEASON_QUALITY,new int[]{240,360,480,720,1080,2160},new String[]{"240p","360p","480p","720p","1080p","2160p"},refresh);
            heading(detail,c,p,ar?"اختيار مبدئي فقط؛ تبقى قائمة الجودات الفعلية والتأكيد اليدوي كما هي.":"Initial preference only; real available qualities and confirmation remain.");
        }else if(section==2){
            heading(detail,c,p,ar?"الصور":"Artwork");detail.addView(g);
            choice(g,c,p,ar?"لغة Clear Logo المفضلة":"Preferred Clear Logo language",Option.LOGO_LANGUAGE,new int[]{0,1},ar?new String[]{"العربية ثم الإنجليزية","الإنجليزية ثم العربية"}:new String[]{"Arabic then English","English then Arabic"},refresh);
            heading(detail,c,p,ar?"الصفحة الرئيسية":"Home");g=group(c,p);detail.addView(g);
            toggle(g,c,p,ar?"إظهار قسم متابعة المشاهدة":"Show Continue watching shelf",Option.HOME_CONTINUE);
            heading(detail,c,p,ar?"تطبق التغييرات عند فتح صفحة العمل أو العودة للرئيسية.":"Changes apply when reopening details or returning home.");
        }else{
            heading(detail,c,p,ar?"التشخيص والتفضيلات":"Diagnostics and preferences");detail.addView(g);
            row(g,c,p,ar?"تصدير سجل التشخيص":"Export diagnostic log","",()->Diagnostic78.export(c,ar));divider(g,c,p);
            row(g,c,p,ar?"استعادة إعدادات التخصيص":"Reset customization settings","",()->new AlertDialog.Builder(c)
                .setTitle(ar?"استعادة الإعدادات؟":"Reset preferences?")
                .setMessage(ar?"تعود خيارات التخصيص فقط إلى قيمها الأصلية، دون حذف التنزيلات أو الحساب أو الكاش.":"Only customization preferences return to defaults; downloads, account and cache are untouched.")
                .setPositiveButton(ar?"استعادة":"Reset",(d,w)->{try{Preferences84.reset(c);refresh.run();}catch(Throwable e){CrashLog.note("Settings84 reset: "+e.getClass().getSimpleName());}})
                .setNegativeButton(ar?"إلغاء":"Cancel",null).show());
        }
    }
}
