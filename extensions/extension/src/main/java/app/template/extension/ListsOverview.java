package app.template.extension;

import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.style.RelativeSizeSpan;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Native user-list previews, bounded to one server page per kind. */
public final class ListsOverview {
    private static final String P = "com.shabakaty.downloader.";
    private static final String VIDEO = "com.shabakaty.cinemana.domain.models.local.VideoModel";
    private static final int STATE = 0x7e620001, ROW = 0x7e620002;
    private static final int LIMIT = 10;
    private ListsOverview() {}

    static boolean enabled(int smallest, int orientation) {
        return smallest >= 600 && orientation == Configuration.ORIENTATION_LANDSCAPE;
    }
    private static boolean enabled(View v) {
        Configuration c = v.getResources().getConfiguration();
        return enabled(c.smallestScreenWidthDp, c.orientation);
    }
    private static int dp(View v, float n) { return Math.round(n*v.getResources().getDisplayMetrics().density); }
    private static View named(View root, String n) {
        int id=root.getResources().getIdentifier(n,"id",root.getContext().getPackageName());
        return id==0?null:root.findViewById(id);
    }
    private static Class<?> type(Object host, String name) throws Exception {
        return Class.forName(name,false,host.getClass().getClassLoader());
    }
    private static Field field(Object o,String n) throws Exception {
        for(Class<?> c=o.getClass();c!=null;c=c.getSuperclass()) {
            try { Field f=c.getDeclaredField(n);f.setAccessible(true);return f; }
            catch(NoSuchFieldException ignored) {}
        }
        throw new NoSuchFieldException(n);
    }
    private static Object call(Object o,String n,Class<?>[] sig,Object... args) throws Exception {
        Method m;
        try { m=o.getClass().getMethod(n,sig); }
        catch(NoSuchMethodException missing) {
            Class<?> c=o.getClass();m=null;
            while(c!=null&&m==null) {
                try {m=c.getDeclaredMethod(n,sig);}catch(NoSuchMethodException ignored){c=c.getSuperclass();}
            }
            if(m==null)throw missing;
        }
        m.setAccessible(true);return m.invoke(o,args);
    }
    private static Object call(Object o,String n) throws Exception {return call(o,n,new Class<?>[0]);}
    private static Object proxy(Class<?> iface, java.lang.reflect.InvocationHandler handler) {
        return Proxy.newProxyInstance(iface.getClassLoader(),new Class<?>[]{iface},(p,m,a)->{
            if(m.getDeclaringClass()==Object.class) {
                if(m.getName().equals("hashCode"))return System.identityHashCode(p);
                if(m.getName().equals("equals"))return p==a[0];
                return iface.getSimpleName();
            }
            return handler.invoke(p,m,a);
        });
    }
    /** Called after hj.onViewCreated, when the native factory and binding have been injected. */
    public static void install(Object fragment) {
        try {
            if(fragment==null||!fragment.getClass().getName().equals(P+"dy4"))return;
            Object v=call(fragment,"getView");
            if(!(v instanceof ViewGroup))return;
            ViewGroup root=(ViewGroup)v;
            if(root.getResources().getConfiguration().smallestScreenWidthDp<600||root.getTag(STATE)!=null)return;
            State s=new State(fragment,root);
            root.setTag(STATE,s);
            root.addOnLayoutChangeListener((a,b,c,d,e,f,g,h,i)->s.update());
            root.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener(){
                @Override public void onViewAttachedToWindow(View v){s.update();}
                @Override public void onViewDetachedFromWindow(View v){s.stop();}
            });
            s.update();
        } catch(Throwable e){CrashLog.note("Lists62 install: "+e);}
    }
    public static void destroy(Object fragment) {
        try {
            if(fragment==null||!fragment.getClass().getName().equals(P+"dy4"))return;
            Object v=call(fragment,"getView");
            if(v instanceof View&&((View)v).getTag(STATE) instanceof State)
                ((State)((View)v).getTag(STATE)).stop();
        }catch(Throwable ignored){}
    }

    public static boolean isPreviewRow(View row) {return row.getTag(ROW) instanceof String;}
    private static String rowKind(View v) {
        for(ViewParent p=v.getParent();p instanceof View;p=p.getParent()) {
            Object tag=((View)p).getTag(ROW);
            if(tag instanceof String)return (String)tag;
        }
        return null;
    }
    static String episodeLabel(String season,String episode) {
        if(season==null||episode==null||!season.matches("[0-9]+")||!episode.matches("[0-9]+"))return "";
        try {
            int s=Integer.parseInt(season),e=Integer.parseInt(episode);
            if(s<0||e<=0)return "";
            return "S"+(s<10?"0":"")+s+" E"+(e<10?"0":"")+e;
        }catch(NumberFormatException ignored){return "";}
    }
    /** Also called after native binding; attachment hook covers binding before insertion. */
    public static void onCardBound(Object binding) {
        try {
            View card=(View)field(binding,"V").get(binding);
            decorateAttached(card);
        }catch(Throwable ignored){}
    }
    public static void decorateAttached(View card) {
        try {
            String kind=rowKind(card);
            if(kind==null)return;
            Object model=HomeLayout.boundVideo(card);
            if(model==null)return;
            TextView title=(TextView)named(card,"video_title");
            if(title==null)return;
            View views=named(card,"videoViews");if(views!=null)views.setVisibility(View.GONE);
            View progress=named(card,"watching_progress");if(progress!=null)progress.setVisibility(View.GONE);
            View rating=named(card,"videoRatingIMDB");
            if(rating instanceof TextView&&!TextUtils.isEmpty(((TextView)rating).getText()))rating.setVisibility(View.VISIBLE);
            if("3".equals(kind))return;
            String name=String.valueOf(call(model,"c"));
            String ep=episodeLabel((String)field(model,"season").get(model),(String)field(model,"episodeNummer").get(model));
            // Native kind 2 is a series, as checked in the native watched binding.
            if(!"2".equals(String.valueOf(field(model,"kind").get(model))))ep="";
            if(ep.isEmpty())return;
            SpannableString label=new SpannableString(name+"\n"+ep);
            label.setSpan(new RelativeSizeSpan(.78f),name.length()+1,label.length(),Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            title.setSingleLine(false);title.setMaxLines(3);title.setEllipsize(TextUtils.TruncateAt.END);
            title.setText(label);
        }catch(Throwable ignored){}
    }

    private static final class State {
        final Object fragment;
        final ViewGroup root;
        final View[] nativeCards;
        final int[] originalVisibility=new int[3];
        final List<Section> sections=new ArrayList<>();
        ScrollView scroll;
        boolean active,failed,changing;
        State(Object fragment,ViewGroup root) {
            this.fragment=fragment;this.root=root;
            nativeCards=new View[]{named(root,"user_lists_favorites_item"),named(root,"user_lists_watch_later_item"),named(root,"user_lists_watched_item")};
            for(int i=0;i<3;i++){
                if(nativeCards[i]==null||nativeCards[i].getParent()!=root)throw new IllegalStateException("native list cards");
                originalVisibility[i]=nativeCards[i].getVisibility();
            }
        }
        void update() {
            if(failed||changing||!root.isAttachedToWindow())return;
            boolean want=enabled(root);
            if(want==active)return;
            if(!want){stop();return;}
            changing=true;try {start();}catch(Throwable e){failed=true;stop();CrashLog.note("Lists62 fallback: "+e);}finally{changing=false;}
        }
        void start() throws Exception {
            Object factory=call(fragment,"Y1");
            Object owner=call(fragment,"getViewLifecycleOwner");
            Context context=root.getContext();
            scroll=new ScrollView(context);
            scroll.setLayoutDirection(root.getLayoutDirection());scroll.setFillViewport(false);scroll.setClipToPadding(false);
            LinearLayout column=new LinearLayout(context);column.setOrientation(LinearLayout.VERTICAL);column.setLayoutDirection(root.getLayoutDirection());
            scroll.addView(column,new ScrollView.LayoutParams(-1,-2));
            String[] kinds={"3","1","2"},routes={"S0","p","K1"};
            String[] labels={"favorites_txt","watch_later_txt","watched_txt"};
            for(int i=0;i<3;i++)sections.add(new Section(this,column,factory,owner,kinds[i],routes[i],labels[i]));
            // Keep the existing fragment/binding intact. Only hide its three tiles.
            for(View card:nativeCards)card.setVisibility(View.GONE);
            root.addView(scroll,new ViewGroup.LayoutParams(-1,-1));
            active=true;
            for(Section s:sections)s.load();
            CrashLog.note("Lists62: three independent first pages");
        }
        void stop() {
            active=false;
            for(Section s:sections)s.close();
            sections.clear();
            if(scroll!=null&&scroll.getParent()==root)root.removeView(scroll);
            scroll=null;
            for(int i=0;i<3;i++)nativeCards[i].setVisibility(originalVisibility[i]);
        }
        void route(String route) {
            if(!active)return;
            try {call(fragment,route);}catch(Throwable e){CrashLog.note("Lists62 view all: "+e);}
        }
        void open(Object model,View card) {
            if(!active||model==null||card==null)return;
            try{
                View thumb=card.findViewWithTag("VideoThumb");
                if(thumb==null)return;
                Class<?> navHost=type(fragment,"androidx.navigation.fragment.NavHostFragment");
                Object nav=navHost.getMethod("X1",type(fragment,"androidx.fragment.app.Fragment")).invoke(null,fragment);
                Class<?> nativeRoute=type(fragment,P+"uo1");
                nativeRoute.getMethod("f",type(fragment,"androidx.navigation.NavController"),
                    type(fragment,"com.facebook.drawee.view.SimpleDraweeView"),type(fragment,VIDEO),Bundle.class,int.class)
                    .invoke(null,nav,thumb,model,null,4);
            }catch(Throwable e){CrashLog.note("Lists62 open: "+e);}
        }
    }

    private static final class Section {
        final State state;final Object vm,live,owner;
        final Class<?> observerType;
        final String kind,label;
        final View row;final TextView title,status;
        Object observer; boolean started,closed;
        Section(State state,LinearLayout column,Object factory,Object owner,String kind,String route,String labelRes)throws Exception {
            this.state=state;this.owner=owner;this.kind=kind;
            Context c=column.getContext();
            int id=c.getResources().getIdentifier(labelRes,"string",c.getPackageName());
            label=c.getString(id);
            LinearLayout header=new LinearLayout(c);header.setOrientation(LinearLayout.HORIZONTAL);header.setGravity(Gravity.CENTER_VERTICAL);
            header.setPadding(dp(column,16),dp(column,12),dp(column,16),dp(column,4));
            title=new TextView(c);title.setText(label);title.setTextSize(18);title.setTypeface(null,Typeface.BOLD);title.setTextColor(0xffedf3f6);
            header.addView(title,new LinearLayout.LayoutParams(0,-2,1));
            TextView all=new TextView(c);all.setText("عرض الكل");all.setTextSize(13);all.setTextColor(0xffc0cdd5);
            all.setPadding(dp(column,10),dp(column,8),dp(column,10),dp(column,8));
            all.setOnClickListener(v->state.route(route));header.addView(all,new LinearLayout.LayoutParams(-2,-2));
            column.addView(header,new LinearLayout.LayoutParams(-1,-2));
            status=new TextView(c);status.setText("جارٍ التحميل…");status.setTextColor(0xffa4b3bd);status.setTextSize(14);
            status.setPadding(dp(column,16),dp(column,8),dp(column,16),dp(column,12));column.addView(status,new LinearLayout.LayoutParams(-1,-2));
            int layout=c.getResources().getIdentifier("item_horizontal_scroll_videos","layout",c.getPackageName());
            row=LayoutInflater.from(c).inflate(layout,column,false);
            row.setTag(ROW,kind);
            View rv=named(row,"videos_recycler");
            if(rv==null)throw new IllegalStateException("native horizontal recycler");
            int width=Math.round(c.getResources().getDisplayMetrics().widthPixels/5.5f-dp(row,16));
            ViewGroup.LayoutParams rp=rv.getLayoutParams();
            rp.height=Math.round(width/0.660574f)+dp(row,112);rv.setLayoutParams(rp);rv.setNestedScrollingEnabled(false);
            row.setVisibility(View.GONE);
            column.addView(row,new LinearLayout.LayoutParams(-1,-2));
            Class<?> pk=type(state.fragment,P+"pk");
            Object listener=proxy(pk,(p,m,a)->{if(a!=null&&a.length==2&&a[1] instanceof View)state.open(a[0],(View)a[1]);return null;});
            call(row,"setItemsListener",new Class<?>[]{pk},listener);
            call(row,"setItemCount",new Class<?>[]{int.class},LIMIT);
            vm=call(factory,"a",new Class<?>[]{Class.class},type(state.fragment,P+"by4"));
            Object kindLive=field(vm,"i").get(vm);
            call(kindLive,"setValue",new Class<?>[]{Object.class},kind);
            live=field(vm,"j").get(vm);observerType=type(state.fragment,P+"r53");
        }
        void load() {
            try {
                // Exactly one native first-page request. No scroll-to-end callback.
                call(vm,"l");started=true;
                observer=proxy(observerType,(p,m,a)->{if(a!=null&&a.length==1)render(a[0]);return null;});
                call(live,"observe",new Class<?>[]{type(state.fragment,P+"rh2"),observerType},owner,observer);
            }catch(Throwable e){error(e);}
        }
        void render(Object value) {
            if(closed||!started||!state.active||value==null)return;
            try{
                String phase=String.valueOf(field(value,"a").get(value));
                if("LOADING".equals(phase))return;
                if("ERROR".equals(phase)){error(null);return;}
                if(!"SUCCESS".equals(phase)&&!"EMPTY".equals(phase))return;
                Object raw=field(value,"b").get(value);
                List<?> list=raw instanceof List?(List<?>)raw:Collections.emptyList();
                List<?> preview=new ArrayList<>(list.subList(0,Math.min(LIMIT,list.size())));
                title.setText(label+"  "+(preview.size()==LIMIT?"10+":String.valueOf(preview.size())));
                if(preview.isEmpty()){
                    row.setVisibility(View.GONE);status.setText("لا توجد أعمال");status.setVisibility(View.VISIBLE);return;
                }
                call(row,"setVideos",new Class<?>[]{List.class},preview);
                call(row,"u");
                View h=named(row,"videos_title"),more=named(row,"more_button");
                if(h!=null)h.setVisibility(View.GONE);if(more!=null)more.setVisibility(View.GONE);
                row.setVisibility(View.VISIBLE);status.setVisibility(View.GONE);
                HomeLayout.onRow(row);
            }catch(Throwable e){error(e);}
        }
        void error(Throwable e){row.setVisibility(View.GONE);status.setText("تعذر تحميل القائمة. يمكنك فتح عرض الكل.");status.setVisibility(View.VISIBLE);if(e!=null)CrashLog.note("Lists62 "+kind+": "+e);}
        void close(){
            closed=true;
            try{if(observer!=null)call(live,"removeObserver",new Class<?>[]{observerType},observer);}catch(Throwable ignored){}
            try{call(vm,"onCleared");}catch(Throwable ignored){}
        }
    }
}
