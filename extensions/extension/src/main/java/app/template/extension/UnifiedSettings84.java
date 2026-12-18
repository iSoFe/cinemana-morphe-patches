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
    private static final String[] AR={"المظهر والتخصيص","المشغل والإيماءات","التنزيلات","الصور والكاش","الإعدادات المتقدمة"};
    private static final String[] EN={"Appearance and customization","Player and gestures","Downloads","Artwork and cache","Advanced"};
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
            bg=Appearance85.color(dark?0xff06151e:0xfff1f4f7,Appearance85.BG);panel=Appearance85.color(dark?0xff13252f:0xffffffff,Appearance85.PANEL);ink=Appearance85.color(dark?0xffeef2f5:0xff182830,Appearance85.INK);
            muted=Appearance85.color(dark?0xff9aadb9:0xff647783,Appearance85.MUTED);line=Appearance85.color(dark?0xff243640:0xffe0e6ea,Appearance85.LINE);accent=Appearance85.accent(dark?0xff82c8f2:0xff246e9e);
        }
    }
    private static GradientDrawable shape(Context c,int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(c,Appearance85.radius(radius)));return d;}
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
    private static void colorRow(LinearLayout g,Context c,Palette p,String title,Option option,Runnable refresh){
        boolean ar=arabic(c);int current=Preferences84.get(c,option);
        String label=current<0?(ar?"افتراضي":"Default"):String.format(java.util.Locale.ROOT,"#%06X",current);
        row(g,c,p,title,label,()->{
            LinearLayout content=column(c);content.setPadding(dp(c,20),dp(c,12),dp(c,20),dp(c,12));
            android.widget.EditText input=new android.widget.EditText(c);input.setSingleLine(true);input.setHint("#82C8F2");
            input.setText(current<0?"":label);content.addView(input);
            TextView preview=text(c,ar?"معاينة اللون":"Color preview",16,p.ink);
            preview.setPadding(dp(c,12),dp(c,12),dp(c,12),dp(c,12));content.addView(preview);
            Runnable update=()->{try{int color=parseColor(input.getText().toString());preview.setBackground(shape(c,0xff000000|color,12));preview.setTextColor(Color.luminance(0xff000000|color)>.179?Color.BLACK:Color.WHITE);}catch(IllegalArgumentException ignored){}};
            input.addTextChangedListener(new android.text.TextWatcher(){
                public void beforeTextChanged(CharSequence s,int start,int count,int after){}
                public void onTextChanged(CharSequence s,int start,int before,int count){update.run();}
                public void afterTextChanged(android.text.Editable e){}
            });update.run();
            AlertDialog dialog=new AlertDialog.Builder(c).setTitle(title).setView(content)
                .setPositiveButton(ar?"حفظ":"Save",null)
                .setNeutralButton(ar?"افتراضي":"Default",(dd,w)->{Preferences84.put(c,option,-1);refresh.run();})
                .setNegativeButton(ar?"إلغاء":"Cancel",null).create();
            dialog.show();dialog.getButton(android.content.DialogInterface.BUTTON_POSITIVE).setOnClickListener(v->{
                try{Preferences84.put(c,option,parseColor(input.getText().toString()));dialog.dismiss();refresh.run();}
                catch(IllegalArgumentException e){input.setError(ar?"اكتب ست خانات HEX":"Enter six HEX digits");}
            });
        });
    }
    private static int parseColor(String s){String v=s.trim();if(v.startsWith("#"))v=v.substring(1);if(!v.matches("[0-9a-fA-F]{6}"))throw new IllegalArgumentException();return Integer.parseInt(v,16);}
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
            fill86(detail,c,p,ar,section[0],show[0]);
        };
        show[0].run();dialog.setContentView(root);dialog.show();
        Window w=dialog.getWindow();if(w!=null){w.setBackgroundDrawable(new ColorDrawable(p.bg));w.setLayout(-1,-1);}
    }
    private static final Option[][] RESET86={
        {Option.THEME,Option.ACCENT,Option.FONT,Option.RADIUS,Option.POSTER,Option.GRID,Option.NAV_OPACITY,Option.NAV_SIZE,Option.BANNER,Option.STORY,Option.EPISODE,Option.ANIMATION,Option.FLOATING_NAV},
        {Option.VOLUME,Option.BRIGHTNESS,Option.BOOST,Option.AUTO_BRIGHTNESS,Option.VOLUME_SENSITIVITY,Option.BRIGHTNESS_SENSITIVITY,Option.EDGE,Option.HOLD,Option.HOLD_ENABLED,Option.PLAYER_ACCENT,Option.SHOW_QUALITY,Option.SHOW_SUBTITLES,Option.SHOW_SPEED,Option.SHOW_LOCK,Option.MODERN_PLAYER,Option.MODERN_QUALITY},
        {Option.SEASON_QUALITY,Option.DOWNLOAD_QUALITY,Option.REMEMBER_DOWNLOAD,Option.LAST_DOWNLOAD},
        {Option.LOGO_LANGUAGE,Option.HOME_CONTINUE,Option.SHOW_BACKDROP,Option.SHOW_LOGO,Option.SHOW_STILLS}
    };
    private static void fill86(LinearLayout detail,Context c,Palette p,boolean ar,int section,Runnable refresh){
        if(section==0){
            fill(detail,c,p,ar,4,refresh);fill(detail,c,p,ar,5,refresh);
        }else if(section==1){
            LinearLayout nativeGroup=group(c,p);heading(detail,c,p,ar?"التشغيل":"Playback");detail.addView(nativeGroup);
            String current=Settings86.quality(c);
            row(nativeGroup,c,p,ar?"الجودة المفضلة للتشغيل":"Preferred playback quality",current==null?"":current,()->{
                int[] values={240,360,480,720,1080,2160};
                String[] labels={"240p","360p","480p","720p","1080p","2160p"};
                new AlertDialog.Builder(c).setTitle(ar?"جودة التشغيل المفضلة":"Preferred playback quality")
                    .setItems(labels,(d,w)->{try{Settings86.quality(c,values[w]);refresh.run();}catch(Throwable e){feedback86(c,ar?"تعذر تغيير الجودة":"Unable to set quality");}})
                    .setNegativeButton(ar?"إلغاء":"Cancel",null).show();
            });
            divider(nativeGroup,c,p);
            LinearLayout r=line(c);TextView t=text(c,ar?"تشغيل الحلقة التالية تلقائياً":"Autoplay next episode",16,p.ink);
            r.addView(t,new LinearLayout.LayoutParams(0,-2,1));Switch sw=new Switch(c);sw.setChecked(Settings86.autoplay(c));sw.setContentDescription(t.getText());r.addView(sw);
            sw.setOnCheckedChangeListener((b,on)->{try{Settings86.autoplay(c,on);}catch(Throwable e){CrashLog.note("Settings86 autoplay unavailable");}});
            nativeGroup.addView(r);
            heading(detail,c,p,ar?"يستخدم المشغل تفضيل الجودة الأصلي ويتذكر اختيارك اليدوي؛ إن لم تتوفر الجودة يختار التطبيق جودته الأصلية البديلة.":"Native player remembers your manual quality; if unavailable, its original fallback is used.");
            fill(detail,c,p,ar,0,refresh);
            heading(detail,c,p,ar?"مظهر المشغل والأزرار":"Player appearance and shortcuts");fill(detail,c,p,ar,6,refresh);
        }else if(section==2){
            fill(detail,c,p,ar,1,refresh);
        }else if(section==3){
            fill(detail,c,p,ar,2,refresh);
        }else{
            fill(detail,c,p,ar,3,refresh);
        }
        if(section<RESET86.length){
            heading(detail,c,p,ar?"إدارة القسم":"Section management");LinearLayout g=group(c,p);detail.addView(g);
            row(g,c,p,ar?"استعادة تخصيصات هذا القسم":"Reset this section's customizations","",()->new AlertDialog.Builder(c)
                .setTitle(ar?"استعادة تخصيصات القسم؟":"Reset section preferences?")
                .setMessage(ar?"تعود خيارات الباتش فقط؛ إعدادات سينمانا الأصلية والتنزيلات لا تتغير.":"Only patch preferences reset; native settings and downloads stay unchanged.")
                .setPositiveButton(ar?"استعادة":"Reset",(d,w)->{Preferences84.resetSection(c,RESET86[section]);if(section==1)SwipeGestures.clearBoost84();refresh.run();})
                .setNegativeButton(ar?"إلغاء":"Cancel",null).show());
        }
    }
    private static void feedback86(Context c,String message){android.widget.Toast.makeText(c,message,android.widget.Toast.LENGTH_LONG).show();}
    private static void export86(Context c,boolean ar){
        try{
            String raw=Settings86.exportPrefs(c);
            android.content.ClipboardManager cb=(android.content.ClipboardManager)c.getSystemService(Context.CLIPBOARD_SERVICE);
            if(cb==null)throw new IllegalStateException();
            cb.setPrimaryClip(android.content.ClipData.newPlainText("Cinemana settings",raw));
            feedback86(c,ar?"تم نسخ إعدادات الباتش؛ احفظ النص في مكان آمن.":"Patch settings copied; keep the text somewhere safe.");
        }catch(Exception e){feedback86(c,ar?"تعذر نسخ الإعدادات":"Unable to export settings");}
    }
    private static void import86(Context c,boolean ar,Runnable refresh){
        android.widget.EditText input=new android.widget.EditText(c);input.setMinLines(4);input.setMaxLines(9);
        input.setHint(ar?"الصق نص النسخة الاحتياطية":"Paste backup text");
        input.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(16384)});
        AlertDialog d=new AlertDialog.Builder(c).setTitle(ar?"استيراد إعدادات الباتش":"Import patch settings").setView(input)
            .setPositiveButton(ar?"استيراد":"Import",null).setNegativeButton(ar?"إلغاء":"Cancel",null).create();
        d.show();d.getButton(android.content.DialogInterface.BUTTON_POSITIVE).setOnClickListener(v->{
            try{Settings86.importPrefs(c,input.getText().toString());SwipeGestures.clearBoost84();d.dismiss();refresh.run();
                feedback86(c,ar?"تم الاستيراد. أغلق التطبيق وافتحه.":"Imported. Reopen the app to apply all changes.");}
            catch(Exception e){input.setError(ar?"نسخة غير صالحة؛ لم تتغير الإعدادات":"Invalid backup; settings unchanged");}
        });
    }
    private static void cache86(LinearLayout detail,Context c,Palette p,boolean ar,Runnable refresh){
        heading(detail,c,p,ar?"الكاش المحلي للصور":"Local artwork cache");LinearLayout g=group(c,p);detail.addView(g);
        long bytes=TmdbImages.imageCacheSize86(c);
        String size=bytes<0?(ar?"غير متاح":"Unavailable"):String.format(java.util.Locale.ROOT,"%.1f MB",bytes/1048576.0);
        row(g,c,p,ar?"مسح كاش الصور المؤقتة":"Clear temporary artwork cache",size,()->new AlertDialog.Builder(c)
            .setTitle(ar?"مسح كاش الصور؟":"Clear artwork cache?")
            .setMessage(ar?"تُحذف الصور المؤقتة الخاصة بالباتش فقط. تبقى التنزيلات والبيانات والكاش الخارجي كما هي. قد تعود الصور مع الطلبات الجارية.":"Only temporary patch image files are cleared. Downloads, data and shared cache stay intact. In-flight requests may repopulate the cache.")
            .setPositiveButton(ar?"مسح":"Clear",(d,w)->{
                new Thread(()->{int count;try{count=TmdbImages.clearImages86(c.getApplicationContext());}catch(Throwable e){count=-1;}final int result=count;new android.os.Handler(android.os.Looper.getMainLooper()).post(()->{
                    feedback86(c,result<0?(ar?"تعذر مسح الكاش":"Unable to clear cache"):(ar?"الملفات المحذوفة: ":"Files removed: ")+result);refresh.run();});},"morphe-cache86").start();
            }).setNegativeButton(ar?"إلغاء":"Cancel",null).show());
        String recent=TmdbImages.recentTitle86();String token=TmdbImages.recentToken86();
        if(!recent.isEmpty()){
            divider(g,c,p);
            row(g,c,p,ar?"تحديث بيانات صور آخر عمل":"Refresh last opened title's artwork data",recent,()->new AlertDialog.Builder(c)
                .setTitle(recent).setMessage(ar?"مسح بيانات الصور المحلية لهذا العمل فقط. أعد فتح صفحة العمل. قد يستمر الكاش الخارجي بتقديم الصور القديمة إلى انتهاء صلاحيته.":"Invalidate local artwork metadata only. Reopen details. Shared cache may still serve older metadata until expiry.")
                .setPositiveButton(ar?"تحديث محلي":"Refresh locally",(d,w)->{
                    boolean found;try{found=TmdbImages.refreshRecent86(c,token);}catch(Throwable e){found=false;}
                    feedback86(c,found?(ar?"تم مسح بيانات الصور المحلية":"Local artwork metadata invalidated"):(ar?"لا توجد مطابقة محلية محفوظة لهذا العمل":"No saved identity for this title"));
                }).setNegativeButton(ar?"إلغاء":"Cancel",null).show());
        }else heading(detail,c,p,ar?"افتح صفحة عمل أولاً لتظهر إمكانية تحديث بيانات صوره هنا.":"Open a title first to enable targeted local artwork refresh.");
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
            toggle(g,c,p,ar?"التسريع بالضغط المطوّل":"Hold to speed",Option.HOLD_ENABLED);divider(g,c,p);
            choice(g,c,p,ar?"سرعة الضغط المطوّل":"Hold speed",Option.HOLD,new int[]{125,150,175,200,250,300},new String[]{"1.25×","1.5×","1.75×","2×","2.5×","3×"},refresh);
        }else if(section==1){
            heading(detail,c,p,ar?"الجودة الافتراضية للموسم":"Default season quality");detail.addView(g);
            choice(g,c,p,ar?"تنزيل الموسم":"Season downloads",Option.SEASON_QUALITY,new int[]{240,360,480,720,1080,2160},new String[]{"240p","360p","480p","720p","1080p","2160p"},refresh);
            heading(detail,c,p,ar?"الحلقات والأفلام":"Movies and individual episodes");g=group(c,p);detail.addView(g);
            choice(g,c,p,ar?"الجودة المفضلة (تمييز في القائمة)":"Preferred quality (highlight in menu)",Option.DOWNLOAD_QUALITY,new int[]{0,240,360,480,720,1080,2160},ar?new String[]{"بدون تفضيل","240p","360p","480p","720p","1080p","2160p"}:new String[]{"No preference","240p","360p","480p","720p","1080p","2160p"},refresh);
            divider(g,c,p);toggle(g,c,p,ar?"تذكر آخر جودة تنزيل":"Remember last download quality",Option.REMEMBER_DOWNLOAD);
            heading(detail,c,p,ar?"يُميَّز الخيار في قائمة تنزيل التابلت الأفقي. يبقى الاختيار والتأكيد اليدوي والجودات المتاحة كما هي؛ لا يبدأ التنزيل تلقائياً.":"Highlights the choice in the landscape tablet download menu. Manual confirmation and actual available qualities remain; no automatic transfer.");
        }else if(section==2){
            heading(detail,c,p,ar?"الصور":"Artwork");detail.addView(g);
            choice(g,c,p,ar?"لغة Clear Logo المفضلة":"Preferred Clear Logo language",Option.LOGO_LANGUAGE,new int[]{0,1},ar?new String[]{"العربية ثم الإنجليزية","الإنجليزية ثم العربية"}:new String[]{"Arabic then English","English then Arabic"},refresh);
            divider(g,c,p);toggle(g,c,p,ar?"صور TMDb السينمائية":"TMDb cinematic backdrops",Option.SHOW_BACKDROP);
            divider(g,c,p);toggle(g,c,p,ar?"إظهار Clear Logo":"Show Clear Logo",Option.SHOW_LOGO);
            divider(g,c,p);toggle(g,c,p,ar?"صور حلقات TMDb":"TMDb episode stills",Option.SHOW_STILLS);
            heading(detail,c,p,ar?"الصفحة الرئيسية":"Home");g=group(c,p);detail.addView(g);
            toggle(g,c,p,ar?"إظهار قسم متابعة المشاهدة":"Show Continue watching shelf",Option.HOME_CONTINUE);
            heading(detail,c,p,ar?"أغلق التطبيق وافتحه لتطبيق تغييرات الصور. الصور الأصلية تبقى متاحة.":"Reopen the app to apply artwork changes. Native images remain available.");
            cache86(detail,c,p,ar,refresh);
        }else if(section==3){
            heading(detail,c,p,ar?"التشخيص والتفضيلات":"Diagnostics and preferences");detail.addView(g);
            row(g,c,p,ar?"نسخ إعدادات الباتش والثيم":"Copy patch settings and theme","",()->export86(c,ar));divider(g,c,p);
            row(g,c,p,ar?"استيراد إعدادات الباتش":"Import patch settings","",()->import86(c,ar,refresh));divider(g,c,p);
            row(g,c,p,ar?"تصدير سجل التشخيص":"Export diagnostic log","",()->Diagnostic78.export(c,ar));divider(g,c,p);
            row(g,c,p,ar?"استعادة إعدادات التخصيص":"Reset customization settings","",()->new AlertDialog.Builder(c)
                .setTitle(ar?"استعادة الإعدادات؟":"Reset preferences?")
                .setMessage(ar?"تعود خيارات التخصيص فقط إلى قيمها الأصلية، دون حذف التنزيلات أو الحساب أو الكاش.":"Only customization preferences return to defaults; downloads, account and cache are untouched.")
                .setPositiveButton(ar?"استعادة":"Reset",(d,w)->{try{Preferences84.reset(c);SwipeGestures.clearBoost84();refresh.run();}catch(Throwable e){CrashLog.note("Settings84 reset: "+e.getClass().getSimpleName());}})
                .setNegativeButton(ar?"إلغاء":"Cancel",null).show());
        }else if(section==4){
            heading(detail,c,p,ar?"الثيم (الواجهات المعدلة)":"Theme (modernized screens)");detail.addView(g);
            int theme=Preferences84.get(c,Option.THEME);
            String[] names=ar?new String[]{"Ocean (الحالي)","AMOLED","Graphite","Light"}:new String[]{"Ocean (current)","AMOLED","Graphite","Light"};
            for(int i=0;i<names.length;i++){
                final int n=i;LinearLayout r=line(c);
                int surface=Appearance85.preview(n,0xff13252f,Appearance85.PANEL);
                TextView sample=text(c,names[i],16,Appearance85.preview(n,0xffeef2f5,Appearance85.INK));
                sample.setPadding(dp(c,12),dp(c,8),dp(c,12),dp(c,8));sample.setBackground(shape(c,surface,12));
                r.addView(sample,new LinearLayout.LayoutParams(0,-2,1));
                if(theme==i)r.addView(text(c,"  ✓",18,p.accent));
                r.setOnClickListener(v->{Preferences84.put(c,Option.THEME,n);refresh.run();});g.addView(r);
                if(i<names.length-1)divider(g,c,p);
            }
            heading(detail,c,p,ar?"الألوان":"Colors");g=group(c,p);detail.addView(g);
            colorRow(g,c,p,ar?"لون التمييز":"Accent color",Option.ACCENT,refresh);
            heading(detail,c,p,ar?"الثيم يخص الواجهات المعدلة؛ مظهر سينمانا الأصلي يبقى ضمن الإعدادات العامة. أغلق التطبيق وافتحه لتطبيق المظهر.":"Themes style modernized screens; native appearance stays in General. Fully reopen the app to apply appearance.");
        }else if(section==5){
            detail.addView(g);
            choice(g,c,p,ar?"حجم الخط داخل سينمانا":"Cinemana font size",Option.FONT,new int[]{90,100,110,115},new String[]{"90%","100%","110%","115%"},refresh);divider(g,c,p);
            choice(g,c,p,ar?"استدارة البطاقات":"Card corners",Option.RADIUS,new int[]{75,100,125},new String[]{"75%","100%","125%"},refresh);divider(g,c,p);
            choice(g,c,p,ar?"حجم البوسترات بالرئيسية":"Home poster size",Option.POSTER,new int[]{85,100,115},new String[]{"85%","100%","115%"},refresh);divider(g,c,p);
            choice(g,c,p,ar?"أعمدة الأعمال (أفقي)":"Works columns (landscape)",Option.GRID,new int[]{4,5,6},new String[]{"4","5","6"},refresh);divider(g,c,p);
            toggle(g,c,p,ar?"شريط التنقل العائم":"Floating navigation",Option.FLOATING_NAV);divider(g,c,p);
            choice(g,c,p,ar?"شفافية شريط التنقل":"Navigation opacity",Option.NAV_OPACITY,new int[]{160,200,230,255},new String[]{"63%","78%","90%","100%"},refresh);divider(g,c,p);
            choice(g,c,p,ar?"حجم شريط التنقل":"Navigation size",Option.NAV_SIZE,new int[]{95,100,115},new String[]{"95%","100%","115%"},refresh);divider(g,c,p);
            choice(g,c,p,ar?"ارتفاع البانر":"Banner height",Option.BANNER,new int[]{90,100,115},new String[]{"90%","100%","115%"},refresh);divider(g,c,p);
            choice(g,c,p,ar?"أسطر القصة":"Story lines",Option.STORY,new int[]{2,3,5,0},ar?new String[]{"2","3","5","كاملة"}:new String[]{"2","3","5","Full"},refresh);divider(g,c,p);
            choice(g,c,p,ar?"حجم بطاقة الحلقة":"Episode card size",Option.EPISODE,new int[]{85,100,115},new String[]{"85%","100%","115%"},refresh);divider(g,c,p);
            choice(g,c,p,ar?"حركات الواجهات المعدلة":"Custom animations",Option.ANIMATION,new int[]{100,70,0},ar?new String[]{"عادية","سريعة","تقليل الحركة"}:new String[]{"Normal","Fast","Reduced motion"},refresh);
            heading(detail,c,p,ar?"100% يعني الحجم الحالي حسب خط النظام، ولا يعدل إعدادات النظام. أغلق التطبيق وافتحه بعد التغيير.":"100% follows the current system font without changing it. Fully reopen after changes.");
        }else if(section==6){
            detail.addView(g);
            colorRow(g,c,p,ar?"لون المشغل":"Player accent",Option.PLAYER_ACCENT,refresh);divider(g,c,p);
            toggle(g,c,p,ar?"زر الجودة الإضافي":"Quality shortcut",Option.SHOW_QUALITY);divider(g,c,p);
            toggle(g,c,p,ar?"زر الترجمة الإضافي":"Subtitle shortcut",Option.SHOW_SUBTITLES);divider(g,c,p);
            toggle(g,c,p,ar?"زر السرعة الإضافي":"Speed shortcut",Option.SHOW_SPEED);divider(g,c,p);
            toggle(g,c,p,ar?"زر القفل الإضافي":"Lock shortcut",Option.SHOW_LOCK);divider(g,c,p);
            heading(detail,c,p,ar?"التوافق (خيارات سابقة)":"Compatibility (existing options)");g=group(c,p);detail.addView(g);
            toggle(g,c,p,ar?"قائمة المشغل الحديثة":"Modern player menu",Option.MODERN_PLAYER);divider(g,c,p);
            toggle(g,c,p,ar?"قائمة الجودة الحديثة":"Modern quality menu",Option.MODERN_QUALITY);
            heading(detail,c,p,ar?"تبقى أزرار التشغيل الأساسية متاحة. تُطبق التغييرات عند إعادة فتح التطبيق.":"Core playback controls remain available. Changes apply on reopening the app.");
        }
    }
}
