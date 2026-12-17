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
    private static final String SCOPE = "com.shabakaty.cinemana.utils.download.IdleDownloadScope";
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
            if (current != null && current.getParent() == circle) {
                if(top.getAlpha()!=0f) top.setAlpha(0f);
                return;
            }
            restore(top,current);
            SeasonIcon cover = new SeasonIcon(top.getContext(),top.getAlpha());
            cover.setContentDescription("تنزيل الموسم");
            cover.setOnClickListener(v -> open(root));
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

    private static void open(View root) {
        Context ctx=root.getContext();
        if (!tablet(root)) return;
        if (active != null) { active.show(); return; }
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
            new Picker(root,frag,vm,season,current,new ArrayList<>(ordered.values())).show();
        } catch (Throwable e) { log(ctx,"open",e); toast(ctx,"تعذر فتح قائمة التنزيل"); }
    }

    private static final class Picker {
        final View root; final Object fragment, vm; final List<Object> episodes;
        final int season; final Object current; final Context ctx;
        final List<CheckBox> checks=new ArrayList<>();
        int quality=1080;
        boolean changingAll;
        Dialog dialog;
        TextView toggle, download;
        Picker(View r,Object f,Object v,int s,Object c,List<Object> items) {
            root=r; fragment=f; vm=v; season=s; current=c; episodes=items; ctx=r.getContext();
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
            TextView choose=action(ctx,"الجودة  1080p  ▾",false);
            choose.setOnClickListener(v->{
                PopupMenu menu=new PopupMenu(ctx,choose);
                for(int q:new int[]{1080,720,480,360}) menu.getMenu().add(0,q,0,q+"p");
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
                if(active!=null || count()==0) return;
                List<Object> chosen=new ArrayList<>();
                for(int i=0;i<checks.size();i++)if(checks.get(i).isChecked())chosen.add(episodes.get(i));
                dialog.dismiss();
                active=new Batch(root,fragment,vm,chosen,quality);
                active.show();active.next();
            });
            LinearLayout footer=row(ctx);
            LinearLayout.LayoutParams primary=new LinearLayout.LayoutParams(0,dp(ctx,48),1);
            primary.setMargins(dp(ctx,8),dp(ctx,8),0,0);
            footer.addView(download,primary);
            LinearLayout.LayoutParams secondary=new LinearLayout.LayoutParams(-2,dp(ctx,48));
            secondary.setMargins(0,dp(ctx,8),0,0);
            footer.addView(choose,secondary);
            panel.addView(footer); update(); display(dialog,panel,ctx);
        }
        int count(){int n=0;for(CheckBox b:checks)if(b.isChecked())n++;return n;}
        void update(){if(download==null)return;int n=count();toggle.setText(n==checks.size()?"إلغاء تحديد الكل":"تحديد الكل");
            download.setText(n==checks.size()?"تنزيل الكل ("+n+")":"تنزيل المحدد ("+n+")");
            download.setEnabled(n>0);download.setAlpha(n>0?1f:.5f);}
    }

    private static final class Launch {
        final Batch batch; final Object model, quality;
        boolean handled;
        Launch(Batch b,Object m,Object q){batch=b;model=m;quality=q;}
    }

    /** Called from the original quality-dialog lambda. Only the exact in-flight batch scope bypasses it. */
    public static boolean autoQuality(Object lambda) {
        Launch l=pending;
        if(l==null)return false;
        try {
            Object scope=field(lambda,"r");
            if(field(scope,"w")!=l.model || field(scope,"x")!=l.batch.fragment)return false;
            l.handled=true;
            l.batch.scope=scope;
            MAIN.post(()->{
                if(active!=l.batch)return;
                if(!l.batch.root.isAttachedToWindow()){l.batch.finish("تم إيقاف المتبقي بعد مغادرة الصفحة");return;}
                try { Object callback=construct(P+"wx1",scope); invoke(callback,"a",l.quality); }
                catch(Throwable e){l.batch.fail("تعذر بدء التنزيل",e);}
            });
            return true;
        } catch(Throwable e){ l.batch.fail("تعذر تجهيز التنزيل",e);return true; }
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
        final View root; final Context ctx; final Object fragment,vm; final List<Object> selected; final int wanted;
        int index, skipped, serial; boolean launched; long missingSince;
        Hydration hydration; Object scope,preparedModel,preparedQuality; int preparedHeight; Dialog dialog; TextView status;
        String message="جارٍ التجهيز…";
        Batch(View r,Object f,Object v,List<Object> s,int q){root=r;ctx=r.getContext();fragment=f;vm=v;selected=s;wanted=q;}
        boolean live(int token){return active==this && serial==token;}
        void show(){
            if(dialog!=null && dialog.isShowing())return;
            dialog=new Dialog(ctx);LinearLayout p=panel(ctx);
            p.addView(label(ctx,"تنزيل الموسم",23,Color.WHITE));
            status=label(ctx,message,18,Color.WHITE);p.addView(status,new LinearLayout.LayoutParams(-1,0,1));
            TextView hide=action(ctx,"إخفاء",false);hide.setOnClickListener(v->dialog.dismiss());p.addView(hide);
            TextView stop=action(ctx,"إيقاف المتبقي",false);stop.setOnClickListener(v->finish("تم إيقاف المتبقي؛ التنزيل الجاري لا يتغير"));p.addView(stop);
            display(dialog,p,ctx);
        }
        void say(String s){message=s;if(status!=null)status.setText(s);}
        void next(){
            release();
            serial++; launched=false;missingSince=0;preparedModel=null;preparedQuality=null;
            if(index>=selected.size()){finish("اكتمل التنزيل: "+(index-skipped)+" / "+selected.size()+(skipped>0?"، تعذر "+skipped:""));return;}
            if(!root.isAttachedToWindow()){finish("تم إيقاف المتبقي بعد مغادرة الصفحة");return;}
            say("الحلقة "+str(selected.get(index),"episodeNummer")+"  •  "+(index+1)+" / "+selected.size()+"\nجارٍ التحقق…");
            poll(serial);
        }
        void poll(int token){
            if(!live(token))return;
            if(!root.isAttachedToWindow()){finish("تم إيقاف المتبقي بعد مغادرة الصفحة");return;}
            try {
                Object dao=invokeStatic(P+"vy0","b");
                String id=str(selected.get(index),"nb");
                AtomicBoolean delivered=new AtomicBoolean();
                java.util.function.Consumer<Object> result=o->{
                    if(delivered.compareAndSet(false,true))MAIN.post(()->{
                        if(!live(token))return;
                        try {
                            // A fresh episode has no database record; null is a valid successful
                            // suspend result, NOT a missing method or Kotlin failure.
                            if(o!=null)invokeStatic(P+"j96","i",o);
                            handle(token,o);
                        }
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
            } catch(Throwable e){fail("تعذر التحقق من التنزيل",e);}
        }
        void handle(int token,Object record){
            if(record!=null && !clsUnchecked(P+"pw0",record)){fail("حالة تنزيل غير معروفة",null);return;}
            Object state=field(record,"z");
            String nativeState=record==null?null:state instanceof Enum?((Enum<?>)state).name():"UNKNOWN";
            switch(SeasonDownloadPolicy.status(nativeState,launched)){
                case NEXT: DebugLog.log(ctx,"Season47: episode completed"); index++;next();return;
                case STOP: fail("توقف تنزيل الحلقة "+str(selected.get(index),"episodeNummer")+" ("+nativeState+")",null);return;
                case START:
                    if(preparedModel==null){DebugLog.log(ctx,"Season47: no download record; preparing episode");hydrate(token);}
                    else launchPrepared(token);
                    return;
                case WAIT:
                    if(nativeState==null){
                        if(missingSince==0)missingSince=android.os.SystemClock.elapsedRealtime();
                        if(android.os.SystemClock.elapsedRealtime()-missingSince>90000){fail("لم يبدأ التنزيل؛ تحقق من الأذونات",null);return;}
                    }else{launched=true;missingSince=0;}
                    say("تنزيل الحلقة "+str(selected.get(index),"episodeNummer")+"  •  "+(index+1)+" / "+selected.size()+"\nبانتظار اكتمال الحلقة");
                    MAIN.postDelayed(()->poll(token),1800);return;
            }
        }
        void hydrate(int token){
            if(!live(token) || hydration!=null)return;
            // Capture native references on the main thread. Repository construction and
            // subscription may perform synchronous authenticated I/O despite returning Rx types.
            final String id=str(selected.get(index),"nb");
            final Object repo=field(vm,"h"), user=field(vm,"j"), jw=field(vm,"k"), ox=field(vm,"i");
            final Hydration request=new Hydration();
            hydration=request;
            say("الحلقة "+str(selected.get(index),"episodeNummer")+"  •  "+(index+1)+" / "+selected.size()+"\nجارٍ جلب بيانات الحلقة…");
            DebugLog.log(ctx,"Season47: metadata worker started");
            try{
                request.worker=new Thread(()->{
                    String phase="view model";
                    try{
                        if(request.cancelled.get())return;
                        Object isolated=construct(P+"m91",user,jw,ox,repo);
                        phase="metadata source";
                        Object source=invoke(repo,"b",id);
                        if(request.cancelled.get())return;
                        phase="quality source";
                        Object quality=invoke(repo,"a",id);
                        if(request.cancelled.get())return;
                        phase="combine";
                        Object combined=invoke(source,"p",quality,field(isolated,"l"));
                        Object success=consumer(o->{
                            if(request.claim())MAIN.post(()->{
                                if(live(token)&&hydration==request&&!request.cancelled.get()){
                                    DebugLog.log(ctx,"Season47: metadata received");
                                    ready(token,field(o,"b"));
                                }
                            });
                        });
                        Object error=consumer(o->{
                            if(request.claim())MAIN.post(()->{
                                if(live(token)&&hydration==request&&!request.cancelled.get())
                                    hydrationFailed("native subscription",o instanceof Throwable?(Throwable)o:null);
                            });
                        });
                        if(request.cancelled.get())return;
                        phase="subscribe";
                        request.attach(invoke(combined,"k",success,error));
                    }catch(Throwable e){
                        final String failedPhase=phase;
                        if(request.claim())MAIN.post(()->{
                            if(live(token)&&hydration==request&&!request.cancelled.get())
                                hydrationFailed(failedPhase,e);
                        });
                    }
                },"Cinemana-season-metadata");
                request.worker.setDaemon(true);
                request.worker.start();
                MAIN.postDelayed(()->{
                    if(live(token)&&hydration==request&&!request.cancelled.get()&&!request.done.get())
                        fail("انتهت مهلة جلب الجودة",null);
                },45000);
            }catch(Throwable e){hydrationFailed("worker",e);}
        }
        void hydrationFailed(String phase,Throwable error){
            if(error!=null)log(ctx,"metadata "+phase,error);
            else DebugLog.log(ctx,"Season47: metadata "+phase+" failed");
            finish("تعذر جلب بيانات الحلقة");
        }
        void ready(int token,Object model){
            if(!live(token))return;
            if(!root.isAttachedToWindow()){finish("تم إيقاف المتبقي بعد مغادرة الصفحة");return;}
            try{
                if(!cls(MODEL).isInstance(model)||!str(model,"nb").equals(str(selected.get(index),"nb")))throw new IllegalStateException("identity");
                Object list=field(model,"qualities"),best=null;int height=-1;
                if(list instanceof Collection)for(Object q:(Collection<?>)list){
                    int h=SeasonDownloadPolicy.height(str(q,"resolution"),str(q,"name"));
                    if(!str(q,"url").isEmpty() && SeasonDownloadPolicy.better(h,height,wanted)){height=h;best=q;}
                }
                if(best==null){skipped++;index++;next();return;}
                preparedModel=model;preparedQuality=best;preparedHeight=height;
                // An individual download could have started while metadata was loading.
                // Recheck the native record before creating the actual native scope.
                poll(token);
            }catch(Throwable e){fail("تعذر تجهيز التنزيل",e);}
        }
        void launchPrepared(int token){
            if(!live(token))return;
            if(!root.isAttachedToWindow()){finish("تم إيقاف المتبقي بعد مغادرة الصفحة");return;}
            try{
                launched=true;
                say("تنزيل الحلقة "+str(preparedModel,"episodeNummer")+"  •  "+preparedHeight+"p");
                Launch l=new Launch(this,preparedModel,preparedQuality);pending=l;
                try{construct(SCOPE,preparedModel,fragment);}finally{pending=null;}
                if(!l.handled)throw new IllegalStateException("quality hook");
                DebugLog.log(ctx,"Season47: native download requested "+preparedHeight+"p");
                preparedModel=null;preparedQuality=null;
                MAIN.postDelayed(()->poll(token),1800);
            }catch(Throwable e){fail("تعذر بدء التنزيل",e);}
        }
        void release(){
            if(hydration!=null){Hydration request=hydration;hydration=null;request.cancel();}
            if(scope!=null){try{invoke(invoke(fragment,"getLifecycle"),"c",scope);}catch(Throwable ignored){}scope=null;}
        }
        void fail(String s,Throwable e){if(e!=null)log(ctx,"batch",e);finish(s);}
        void finish(String s){if(active!=this)return;active=null;serial++;release();if(dialog!=null)dialog.dismiss();toast(ctx,s);DebugLog.log(ctx,"Season47: "+s);}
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
        if(m.getName().equals("toString"))return "Season45 callback";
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
        DebugLog.log(c,"Season47: "+where+" "+detail);
    }
}
