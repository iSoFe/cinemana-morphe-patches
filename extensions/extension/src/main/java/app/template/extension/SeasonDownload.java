package app.template.extension;

import android.app.Dialog;
import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.*;
import java.lang.reflect.*;
import java.util.*;
import java.lang.ref.WeakReference;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

/** Tablet TV-only season dialog. All actual transfers go through the original app's downloader. */
public final class SeasonDownload {
    private static final String P = "com.shabakaty.downloader.";
    private static final String MODEL = "com.shabakaty.cinemana.domain.models.local.VideoModel";
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    static final String CIRCLE_TAG = "morphe_season_download_circle";
    private static final Map<View,WeakReference<SeasonIcon>> OVERLAYS = new WeakHashMap<>();
    private static Batch active;
    private static Launch pending;
    private SeasonDownload() {}

    static void bind(View root, Object binding, Object model) {
        try {
            Object button = field(field(binding,"e0"),"S");
            if (!(button instanceof FrameLayout)) return;
            FrameLayout top = (FrameLayout) button;
            WeakReference<SeasonIcon> ref = OVERLAYS.get(top);
            SeasonIcon current = ref == null ? null : ref.get();
            if (tablet(root)) {
                try {
                    Object fragment=invokeStatic(P+"jl3","b",root);
                    if(cls(P+"d15").isInstance(fragment))model=invoke(fragment,"j2");
                } catch(Throwable ignored) {}
            }
            if (!tablet(root) || !"2".equals(str(model,"kind"))) {
                restore(top,current);
                return;
            }
            // DetailsContent already owns the 48dp circular background. Put a transparent
            // icon/touch target over that whole circle, not a second circle inside the 26dp
            // native icon. The next bind can safely restore the actual native download button.
            Object parent = top.getParent();
            if (!(parent instanceof FrameLayout) || !CIRCLE_TAG.equals(((View)parent).getTag())) {
                restore(top,current);
                return;
            }
            FrameLayout circle = (FrameLayout)parent;
            if(active!=null) active.rebind(root,top,model);
            if (current != null && current.getParent() == circle) {
                if(top.getAlpha()!=0f) top.setAlpha(0f);
                return;
            }
            restore(top,current);
            SeasonIcon cover = new SeasonIcon(top.getContext(),top.getAlpha());
            cover.setContentDescription("تنزيل الموسم");
            cover.setOnClickListener(v -> open(root,top));
            circle.addView(cover,new FrameLayout.LayoutParams(-1,-1));
            top.setAlpha(0f);
            OVERLAYS.put(top,new WeakReference<>(cover));
        } catch (Throwable e) { log(root.getContext(),"install",e); }
    }

    private static void restore(View top, SeasonIcon overlay) {
        if (overlay != null) {
            if (overlay.getParent() instanceof ViewGroup) ((ViewGroup)overlay.getParent()).removeView(overlay);
            top.setAlpha(overlay.originalAlpha);
        }
        OVERLAYS.remove(top);
    }

    /** A small crisp arrow, centered in the existing native action capsule. */
    private static final class SeasonIcon extends View {
        final float originalAlpha;
        final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        SeasonIcon(Context c,float alpha) {
            super(c); originalAlpha=alpha;
            paint.setColor(Color.WHITE); paint.setStrokeWidth(dp(c,2));
            paint.setStrokeCap(Paint.Cap.ROUND); paint.setStyle(Paint.Style.STROKE);
        }
        @Override protected void onDraw(Canvas c) {
            super.onDraw(c);
            float x=getWidth()/2f,y=getHeight()/2f,h=dp(getContext(),8),w=dp(getContext(),5);
            c.drawLine(x,y-h,x,y+h,paint);
            c.drawLine(x-w,y+h-w,x,y+h,paint);
            c.drawLine(x+w,y+h-w,x,y+h,paint);
        }
    }

    private static boolean tablet(View v) {
        Configuration c=v.getResources().getConfiguration();
        return c.smallestScreenWidthDp>=600 && c.orientation==Configuration.ORIENTATION_LANDSCAPE;
    }

    private static void open(View root,View nativeButton) {
        Context ctx=root.getContext();
        if (!tablet(root)) return;
        if (active != null) {
            try{
                Object f=invokeStatic(P+"jl3","b",root);
                active.rebind(root,nativeButton,invoke(f,"j2"));
            }catch(Throwable ignored){}
            active.show();return;
        }
        try {
            Object frag=invokeStatic(P+"jl3","b",root);
            if (!cls(P+"d15").isInstance(frag)) return;
            Object current=invoke(frag,"j2");
            if (!"2".equals(str(current,"kind"))) return;
            int season=num(str(current,"season"));
            Object vm=invoke(frag,"c2");
            Object data=field(invoke(field(vm,"v"),"getValue"),"b");
            if (!(data instanceof Collection) || season<1) { toast(ctx,"الحلقات غير جاهزة بعد"); return; }
            TreeMap<Integer,Object> ordered=new TreeMap<>();
            Set<String> ids=new HashSet<>();
            for (Object item:(Collection<?>)data) {
                int n=num(str(item,"episodeNummer"));
                String id=str(item,"nb");
                if (num(str(item,"season"))==season && n>0 && !id.isEmpty() && ids.add(id))
                    ordered.putIfAbsent(n,item);
            }
            if (ordered.isEmpty()) { toast(ctx,"لا توجد حلقات متاحة"); return; }
            new Picker(root,nativeButton,frag,vm,season,current,new ArrayList<>(ordered.values())).show();
        } catch (Throwable e) { log(ctx,"open",e); toast(ctx,"تعذر فتح قائمة التنزيل"); }
    }

    private static final class Picker {
        final View root,nativeButton; final Object fragment, vm; final List<Object> episodes;
        final int season; final Object current; final Context ctx;
        final List<CheckBox> checks=new ArrayList<>();
        int quality=1080;
        boolean changingAll,closed;
        Dialog dialog;
        TextView toggle, download, choose;
        String sampleId="";
        final TreeSet<Integer> available=new TreeSet<>();
        Hydration qualityRequest;
        Picker(View r,View b,Object f,Object v,int s,Object c,List<Object> items) {
            root=r; nativeButton=b; fragment=f; vm=v; season=s; current=c; episodes=items; ctx=r.getContext();
        }
        void show() {
            dialog=new Dialog(ctx);
            LinearLayout panel=panel(ctx);
            LinearLayout header=row(ctx);
            TextView title=label(ctx,"تنزيل الموسم "+season,23,Color.WHITE);
            title.setTypeface(null,1);
            header.addView(title,new LinearLayout.LayoutParams(0,-2,1));
            TextView close=action(ctx,"×",false);
            close.setOnClickListener(v->dialog.dismiss()); header.addView(close);
            panel.addView(header);
            String series=str(current,"arTitle"); if(series.isEmpty())series=str(current,"enTitle");
            panel.addView(label(ctx,series+"  •  "+episodes.size()+" حلقة",14,0xFFABBBC5));
            choose=action(ctx,"جارٍ جلب الجودات…",false);
            choose.setOnClickListener(v->{
                if(available.isEmpty()){sampleId="";refreshQualities();return;}
                PopupMenu menu=new PopupMenu(ctx,choose);
                for(int q:available) menu.getMenu().add(0,q,0,q+"p");
                menu.setOnMenuItemClickListener(i->{quality=i.getItemId();choose.setText("الجودة  "+quality+"p  ▾");return true;});
                menu.show();
            });
            toggle=action(ctx,"إلغاء تحديد الكل",false);
            toggle.setOnClickListener(v->{
                boolean pick=count()!=checks.size();
                changingAll=true;
                try {
                    for(CheckBox b:checks) {
                        if(b.isChecked()!=pick)b.setChecked(pick);
                        b.jumpDrawablesToCurrentState();
                    }
                } finally {changingAll=false;}
                update();
            });
            panel.addView(toggle);
            ScrollView list=new ScrollView(ctx);
            LinearLayout body=new LinearLayout(ctx);body.setOrientation(LinearLayout.VERTICAL);
            list.addView(body);
            for(int i=0;i<episodes.size();i+=2) {
                LinearLayout line=row(ctx);
                for(int j=i;j<Math.min(i+2,episodes.size());j++) {
                    Object ep=episodes.get(j);
                    CheckBox cb=new CheckBox(ctx);
                    cb.setText("الحلقة "+str(ep,"episodeNummer"));cb.setTextColor(Color.WHITE);
                    cb.setButtonTintList(android.content.res.ColorStateList.valueOf(0xFFDAE7F1));
                    cb.setTextSize(15);cb.setChecked(true);cb.setGravity(Gravity.CENTER_VERTICAL);
                    cb.setPadding(dp(ctx,10),0,dp(ctx,10),0);
                    cb.setBackground(shape(0xFF253640,dp(ctx,12)));
                    LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(ctx,54),1);
                    lp.setMargins(dp(ctx,4),dp(ctx,4),dp(ctx,4),dp(ctx,4));
                    line.addView(cb,lp); checks.add(cb);
                    cb.setOnCheckedChangeListener((b,on)->{b.jumpDrawablesToCurrentState();if(!changingAll)update();});
                    cb.jumpDrawablesToCurrentState();
                }
                if(i+1==episodes.size())line.addView(new View(ctx),new LinearLayout.LayoutParams(0,dp(ctx,54),1));
                body.addView(line);
            }
            panel.addView(list,new LinearLayout.LayoutParams(-1,0,1));
            download=action(ctx,"",true);
            download.setOnClickListener(v->{
                if(active!=null || count()==0 || !available.contains(quality)) return;
                List<Object> chosen=new ArrayList<>();
                for(int i=0;i<checks.size();i++)if(checks.get(i).isChecked())chosen.add(episodes.get(i));
                dialog.dismiss();
                active=new Batch(root,nativeButton,fragment,chosen,quality);
                active.show();active.next();
            });
            LinearLayout footer=row(ctx);
            LinearLayout.LayoutParams primary=new LinearLayout.LayoutParams(0,dp(ctx,48),1);
            primary.setMargins(dp(ctx,8),dp(ctx,8),0,0);
            footer.addView(download,primary);
            LinearLayout.LayoutParams secondary=new LinearLayout.LayoutParams(-2,dp(ctx,48));
            secondary.setMargins(0,dp(ctx,8),0,0);
            footer.addView(choose,secondary);
            panel.addView(footer);
            dialog.setOnDismissListener(d->{closed=true;if(qualityRequest!=null)qualityRequest.cancel();});
            display(dialog,panel,ctx); update();
        }
        int count(){int n=0;for(CheckBox b:checks)if(b.isChecked())n++;return n;}
        void update(){
            if(download==null)return;
            int n=count();
            toggle.setText(n==checks.size()?"إلغاء تحديد الكل":"تحديد الكل");
            download.setText(n==checks.size()?"تنزيل الكل ("+n+")":"تنزيل المحدد ("+n+")");
            refreshQualities(); updateEnabled();
        }
        void updateEnabled(){
            boolean enabled=count()>0 && available.contains(quality);
            download.setEnabled(enabled);download.setAlpha(enabled?1f:.5f);
        }
        void refreshQualities(){
            if(closed || choose==null)return;
            Object first=null;
            for(int i=0;i<checks.size();i++)if(checks.get(i).isChecked()){first=episodes.get(i);break;}
            String id=str(first,"nb");
            if(id.equals(sampleId))return;
            sampleId=id;available.clear();
            if(qualityRequest!=null){qualityRequest.cancel();qualityRequest=null;}
            if(id.isEmpty()){choose.setText("الجودة");updateEnabled();return;}
            // The native selected-details model has already loaded the transcode list.
            // Lightweight episode cards are not authoritative; query the actual quality
            // endpoint when the first selected episode differs from the current details.
            TreeSet<Integer> known=id.equals(str(current,"nb"))?heights(field(current,"qualities")):new TreeSet<>();
            if(!known.isEmpty()){applyQualities(known);return;}
            choose.setText("جارٍ جلب الجودات…");updateEnabled();
            final Object repo=field(vm,"h");
            final Hydration request=new Hydration();qualityRequest=request;
            request.worker=new Thread(()->{
                try{
                    if(request.cancelled.get())return;
                    Object source=invoke(repo,"a",id);
                    Object success=consumer(o->{
                        if(request.claim())MAIN.post(()->{
                            if(!closed && qualityRequest==request && !request.cancelled.get())
                                applyQualities(heights(field(o,"b")));
                        });
                    });
                    Object error=consumer(o->{
                        if(request.claim())MAIN.post(()->{
                            if(!closed && qualityRequest==request && !request.cancelled.get())applyQualities(new TreeSet<>());
                        });
                    });
                    if(!request.cancelled.get())request.attach(invoke(source,"k",success,error));
                }catch(Throwable e){
                    if(request.claim())MAIN.post(()->{
                        if(!closed && qualityRequest==request && !request.cancelled.get()){
                            log(ctx,"quality list",e);applyQualities(new TreeSet<>());
                        }
                    });
                }
            },"Cinemana-season-qualities");
            request.worker.setDaemon(true);request.worker.start();
            MAIN.postDelayed(()->{
                if(!closed && qualityRequest==request && !request.done.get()){
                    request.cancel();applyQualities(new TreeSet<>());
                }
            },20000);
        }
        void applyQualities(TreeSet<Integer> values){
            available.clear();available.addAll(values);
            if(available.isEmpty())choose.setText("إعادة جلب الجودات");
            else{
                if(!available.contains(quality)){
                    Integer lower=available.floor(quality);
                    quality=lower==null?available.first():lower;
                }
                choose.setText("الجودة  "+quality+"p  ▾");
                DebugLog.log(ctx,"Season48: real qualities "+available);
            }
            updateEnabled();
        }
    }

    private static TreeSet<Integer> heights(Object list){
        TreeSet<Integer> result=new TreeSet<>();
        if(list instanceof Collection)for(Object q:(Collection<?>)list){
            int h=SeasonDownloadPolicy.height(str(q,"resolution"),str(q,"name"));
            if(h>0 && (!str(q,"url").isEmpty() || !str(q,"videoUrl").isEmpty()))result.add(h);
        }
        return result;
    }

    private static final class Launch {
        final Batch batch; final Object owner; final String id; final int token;
        boolean handled;
        Launch(Batch b,String i,int t){batch=b;owner=b.fragment;id=i;token=t;}
    }

    /** Match only the expected native episode and owner, then let the genuine single-download
     * initializer finish before calling its own quality callback. */
    public static boolean autoQuality(Object lambda) {
        Launch l=pending;
        if(l==null || !l.batch.live(l.token))return false;
        try {
            Object scope=field(lambda,"r"), model=field(scope,"w");
            if(!l.id.equals(str(model,"nb")) || field(scope,"x")!=l.owner)return false;
            l.handled=true;pending=null;
            l.batch.scope=scope;l.batch.scopeOwner=l.owner;
            Object best=null;int height=-1;
            Object list=field(model,"qualities");
            if(list instanceof Collection)for(Object q:(Collection<?>)list){
                int h=SeasonDownloadPolicy.height(str(q,"resolution"),str(q,"name"));
                if(!str(q,"url").isEmpty() && SeasonDownloadPolicy.better(h,height,l.batch.wanted)){height=h;best=q;}
            }
            final Object picked=best;final int actual=height;
            MAIN.post(()->{
                if(!l.batch.live(l.token))return;
                if(picked==null){l.batch.skipped++;l.batch.index++;l.batch.next();return;}
                try{
                    // n2 -> he0.p -> d15$b initializes the native button and its callbacks.
                    // Do not bypass that initialization or manufacture a separate VideoModel.
                    Object callback=construct(P+"wx1",scope);
                    invoke(callback,"a",picked);
                    l.batch.launched=true;l.batch.missingSince=android.os.SystemClock.elapsedRealtime();
                    l.batch.say("تنزيل الحلقة "+str(model,"episodeNummer")+"  •  "+actual+"p\nبانتظار تسجيل التنزيل");
                    DebugLog.log(l.batch.ctx,"Season48: original download callback returned "+actual+"p");
                    MAIN.postDelayed(()->l.batch.poll(l.token),1800);
                }catch(Throwable e){l.batch.fail("تعذر بدء التنزيل الأصلي",e);}
            });
            return true;
        }catch(Throwable e){l.batch.fail("تعذر تجهيز التنزيل الأصلي",e);return true;}
    }

    /** Owns one native metadata subscription, even if it returns after cancellation.
     * Callbacks may be synchronous, on the worker, or on a native Rx scheduler.
     * Only the main handler may change the batch state or touch Android views.
     */
    private static final class Hydration {
        final AtomicBoolean cancelled=new AtomicBoolean();
        final AtomicBoolean done=new AtomicBoolean();
        final AtomicReference<Object> disposable=new AtomicReference<>();
        Thread worker;
        boolean claim(){return !cancelled.get() && done.compareAndSet(false,true);}
        void attach(Object d){
            if(d==null)return;
            disposable.set(d);
            if(cancelled.get())dispose(disposable.getAndSet(null));
        }
        void cancel(){
            if(!cancelled.compareAndSet(false,true))return;
            if(worker!=null && !done.get())worker.interrupt();
            dispose(disposable.getAndSet(null));
        }
        private static void dispose(Object d){
            if(d!=null)try{invoke(d,"h");}catch(Throwable ignored){}
        }
    }

    private static final class Batch {
        View root,nativeButton; final Context ctx; Object fragment; final List<Object> selected; final int wanted;
        final String seriesId;
        int index,skipped,serial; boolean launched,paused,recordSeen; long missingSince;
        Object scope,scopeOwner; Dialog dialog; TextView status;
        String message="جارٍ التجهيز…";
        Batch(View r,View button,Object f,List<Object> s,int q){
            root=r;nativeButton=button;ctx=r.getContext();fragment=f;selected=s;wanted=q;seriesId=str(s.get(0),"rootSeries");
        }
        boolean live(int token){return active==this && serial==token;}
        void rebind(View nextRoot,View button,Object model){
            boolean same=!seriesId.isEmpty()&&!"0".equals(seriesId)&&seriesId.equals(str(model,"rootSeries"));
            if(!same)for(Object ep:selected)if(str(ep,"nb").equals(str(model,"nb"))){same=true;break;}
            if(!same || !nextRoot.isAttachedToWindow())return;
            try{
                Object f=invokeStatic(P+"jl3","b",nextRoot);
                if(!cls(P+"d15").isInstance(f))return;
                root=nextRoot;nativeButton=button;fragment=f;
                if(paused){paused=false;MAIN.post(()->poll(serial));}
            }catch(Throwable e){log(ctx,"rebind",e);}
        }
        void show(){
            if(dialog!=null && dialog.isShowing())return;
            dialog=new Dialog(ctx);LinearLayout p=panel(ctx);
            p.addView(label(ctx,"تنزيل الموسم",23,Color.WHITE));
            status=label(ctx,message,18,Color.WHITE);p.addView(status,new LinearLayout.LayoutParams(-1,0,1));
            LinearLayout actions=row(ctx);
            TextView hide=action(ctx,"إخفاء",false);hide.setOnClickListener(v->dialog.dismiss());
            TextView stop=action(ctx,"إيقاف المتبقي",false);stop.setOnClickListener(v->finish("تم إيقاف المتبقي؛ التنزيل الجاري لا يتغير"));
            actions.addView(hide,new LinearLayout.LayoutParams(0,dp(ctx,48),1));
            LinearLayout.LayoutParams stopLp=new LinearLayout.LayoutParams(0,dp(ctx,48),1);
            stopLp.setMargins(dp(ctx,8),0,0,0);actions.addView(stop,stopLp);p.addView(actions);
            display(dialog,p,ctx);
        }
        void say(String s){message=s;if(status!=null)status.setText(s);}
        void next(){
            release();serial++;launched=false;paused=false;recordSeen=false;missingSince=0;
            if(index>=selected.size()){finish("اكتمل التنزيل: "+(index-skipped)+" / "+selected.size()+(skipped>0?"، تعذر "+skipped:""));return;}
            say("الحلقة "+str(selected.get(index),"episodeNummer")+"  •  "+(index+1)+" / "+selected.size()+"\nجارٍ التحقق…");
            poll(serial);
        }
        void poll(int token){
            if(!live(token))return;
            try{
                Object dao=invokeStatic(P+"vy0","b");
                String id=str(selected.get(index),"nb");
                AtomicBoolean delivered=new AtomicBoolean();
                java.util.function.Consumer<Object> result=o->{
                    if(delivered.compareAndSet(false,true))MAIN.post(()->{
                        if(!live(token))return;
                        try{if(o!=null)invokeStatic(P+"j96","i",o);handle(token,o);}
                        catch(Throwable e){fail("تعذر التحقق من التنزيل",e);}
                    });
                };
                Object continuation=Proxy.newProxyInstance(cls(P+"ud0").getClassLoader(),new Class[]{cls(P+"ud0")},(proxy,m,args)->{
                    if(m.getName().equals("a"))return staticField(P+"s21","r");
                    if(m.getName().equals("i")){result.accept(args[0]);return null;}
                    return objectMethod(proxy,m,args);
                });
                Object returned=invoke(dao,"e",id,continuation);
                if(returned!=staticField(P+"te0","r"))result.accept(returned);
                MAIN.postDelayed(()->{if(live(token)&&delivered.compareAndSet(false,true))fail("انتهت مهلة التحقق",null);},20000);
            }catch(Throwable e){fail("تعذر التحقق من التنزيل",e);}
        }
        void handle(int token,Object record){
            if(record!=null && !clsUnchecked(P+"pw0",record)){fail("حالة تنزيل غير معروفة",null);return;}
            Object state=field(record,"z");
            String nativeState=record==null?null:state instanceof Enum?((Enum<?>)state).name():"UNKNOWN";
            if(record!=null && !recordSeen){recordSeen=true;DebugLog.log(ctx,"Season48: native download record visible ("+nativeState+")");}
            switch(SeasonDownloadPolicy.status(nativeState,launched)){
                case NEXT: DebugLog.log(ctx,"Season48: episode completed");index++;next();return;
                case STOP: fail("توقف تنزيل الحلقة "+str(selected.get(index),"episodeNummer")+" ("+nativeState+")",null);return;
                case START: requestNative(token);return;
                case WAIT:
                    if(nativeState==null){
                        if(missingSince==0)missingSince=android.os.SystemClock.elapsedRealtime();
                        if(android.os.SystemClock.elapsedRealtime()-missingSince>30000){
                            fail(recordSeen?"اختفى سجل التنزيل الأصلي":"لم يسجّل التطبيق التنزيل؛ تحقق من قسم التنزيلات",null);return;}
                    }else{launched=true;missingSince=0;}
                    say("الحلقة "+str(selected.get(index),"episodeNummer")+"  •  "+(index+1)+" / "+selected.size()+
                        (nativeState==null?"\nبانتظار تسجيل التنزيل":"\nبانتظار اكتمال التنزيل الأصلي"));
                    MAIN.postDelayed(()->poll(token),1800);return;
            }
        }
        void requestNative(int token){
            if(!live(token)||pending!=null)return;
            if(!root.isAttachedToWindow()){
                paused=true;say("ارجع إلى صفحة المسلسل لبدء الحلقة التالية");
                DebugLog.log(ctx,"Season48: next episode paused away from details");return;
            }
            Object episode=selected.get(index);
            Launch l=new Launch(this,str(episode,"nb"),token);pending=l;
            say("الحلقة "+str(episode,"episodeNummer")+"  •  "+(index+1)+" / "+selected.size()+"\nجارٍ تجهيز التنزيل الأصلي…");
            try{
                DebugLog.log(ctx,"Season48: invoking original episode button");
                // Exact same handler as tapping a single episode's native download icon.
                invoke(fragment,"n2",episode,nativeButton);
                MAIN.postDelayed(()->{
                    if(live(token)&&pending==l){pending=null;fail("لم تظهر الجودات الأصلية في الوقت المحدد",null);}
                },45000);
            }catch(Throwable e){if(pending==l)pending=null;fail("تعذر تشغيل زر الحلقة الأصلي",e);}
        }
        void release(){
            if(pending!=null&&pending.batch==this)pending=null;
            if(scope!=null){
                try{invoke(invoke(scopeOwner,"getLifecycle"),"c",scope);}catch(Throwable ignored){}
                scope=null;scopeOwner=null;
            }
        }
        void fail(String s,Throwable e){if(e!=null)log(ctx,"batch",e);finish(s);}
        void finish(String s){if(active!=this)return;active=null;serial++;release();if(dialog!=null)dialog.dismiss();toast(ctx,s);DebugLog.log(ctx,"Season48: "+s);}
    }

    private static Object consumer(java.util.function.Consumer<Object> fn)throws Exception{
        Class<?> c=cls(P+"xc0");
        return Proxy.newProxyInstance(c.getClassLoader(),new Class[]{c},(p,m,a)->{
            if(m.getName().equals("accept")){fn.accept(a[0]);return null;}return objectMethod(p,m,a);
        });
    }
    private static Object objectMethod(Object p,Method m,Object[] a){
        if(m.getName().equals("hashCode"))return System.identityHashCode(p);
        if(m.getName().equals("equals"))return p==a[0];
        if(m.getName().equals("toString"))return "Season48 callback";
        return null;
    }
    private static Class<?> cls(String n)throws Exception{return Class.forName(n,false,SeasonDownload.class.getClassLoader());}
    private static boolean clsUnchecked(String n,Object o){try{return cls(n).isInstance(o);}catch(Throwable e){return false;}}
    private static Object staticField(String c,String n)throws Exception{Field f=cls(c).getDeclaredField(n);f.setAccessible(true);return f.get(null);}
    private static Object field(Object o,String n){if(o==null)return null;for(Class<?> c=o.getClass();c!=null;c=c.getSuperclass())try{Field f=c.getDeclaredField(n);f.setAccessible(true);return f.get(o);}catch(NoSuchFieldException e){}catch(Throwable e){return null;}return null;}
    private static String str(Object o,String n){Object v=field(o,n);return v==null?"":String.valueOf(v);}
    private static int num(String s){try{return Integer.parseInt(s);}catch(Exception e){return -1;}}
    private static boolean matches(Class<?>[] p,Object[] a){if(p.length!=a.length)return false;for(int i=0;i<p.length;i++)if(a[i]==null?p[i].isPrimitive():!p[i].isInstance(a[i]))return false;return true;}
    private static Object construct(String n,Object...a)throws Exception{for(Constructor<?> c:cls(n).getDeclaredConstructors())if(matches(c.getParameterTypes(),a)){c.setAccessible(true);return c.newInstance(a);}throw new NoSuchMethodException(n);}
    private static Object invokeStatic(String c,String n,Object...a)throws Exception{return invokeOn(cls(c),null,n,a);}
    private static Object invoke(Object o,String n,Object...a)throws Exception{if(o==null)throw new IllegalStateException(n);return invokeOn(o.getClass(),o,n,a);}
    private static Object invokeOn(Class<?> c,Object o,String n,Object[] a)throws Exception{
        for(Method m:c.getMethods())if(m.getName().equals(n)&&(o!=null||Modifier.isStatic(m.getModifiers()))&&matches(m.getParameterTypes(),a)){m.setAccessible(true);return m.invoke(o,a);}
        for(Class<?> k=c;k!=null;k=k.getSuperclass())for(Method m:k.getDeclaredMethods())if(m.getName().equals(n)&&(o!=null||Modifier.isStatic(m.getModifiers()))&&matches(m.getParameterTypes(),a)){m.setAccessible(true);return m.invoke(o,a);}
        throw new NoSuchMethodException(c.getName()+"."+n);
    }
    private static int dp(Context c,int n){return Math.round(c.getResources().getDisplayMetrics().density*n);}
    private static GradientDrawable shape(int c,int r){GradientDrawable d=new GradientDrawable();d.setColor(c);d.setCornerRadius(r);return d;}
    private static TextView label(Context c,String s,int size,int color){TextView t=new TextView(c);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);t.setPadding(dp(c,4),dp(c,6),dp(c,4),dp(c,6));return t;}
    private static TextView action(Context c,String s,boolean prime){TextView t=label(c,s,15,prime?0xFF10202A:Color.WHITE);t.setGravity(Gravity.CENTER);t.setBackground(shape(prime?0xFFF5F8FA:0xFF263741,dp(c,18)));t.setPadding(dp(c,18),dp(c,12),dp(c,18),dp(c,12));return t;}
    private static LinearLayout row(Context c){LinearLayout l=new LinearLayout(c);l.setGravity(Gravity.CENTER_VERTICAL);l.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);return l;}
    private static LinearLayout panel(Context c){LinearLayout l=new LinearLayout(c);l.setOrientation(LinearLayout.VERTICAL);l.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);l.setPadding(dp(c,20),dp(c,16),dp(c,20),dp(c,16));l.setBackground(shape(0xFF14252F,dp(c,22)));return l;}
    private static void display(Dialog d,LinearLayout p,Context c){d.requestWindowFeature(Window.FEATURE_NO_TITLE);d.setContentView(p);d.show();Window w=d.getWindow();if(w!=null){w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));w.setLayout(Math.min(dp(c,760),(int)(c.getResources().getDisplayMetrics().widthPixels*.86)),Math.min(dp(c,570),(int)(c.getResources().getDisplayMetrics().heightPixels*.88)));}}
    private static void toast(Context c,String s){Toast.makeText(c,s,Toast.LENGTH_LONG).show();}
    private static void log(Context c,String where,Throwable e){
        Throwable cause=e;
        while(cause instanceof InvocationTargetException && cause.getCause()!=null)cause=cause.getCause();
        String detail=cause.getClass().getSimpleName();
        if(cause instanceof NoSuchMethodException && cause.getMessage()!=null
                && cause.getMessage().matches("[A-Za-z0-9_.$]+")) detail+=" "+cause.getMessage();
        DebugLog.log(c,"Season48: "+where+" "+detail);
    }
}
