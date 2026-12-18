package app.template.extension;

import android.app.Dialog;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.InsetDrawable;
import android.os.Build;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.NumberPicker;
import android.widget.PopupWindow;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

/** Stage77: exact native surfaces only. No model, callbacks, adapters or data changed. */
public final class InterfacePolish77 {
    private static final int FILTER_TAG=0x7e770001;
    private static final Set<Object> DETAIL_SHEETS=Collections.newSetFromMap(new WeakHashMap<>());
    private InterfacePolish77(){}
    private static int dp(View v,float n){return Math.round(n*v.getResources().getDisplayMetrics().density);}
    private static View find(View v,String name){
        int id=v.getResources().getIdentifier(name,"id",v.getContext().getPackageName());
        return id==0?null:v.findViewById(id);
    }
    private static boolean id(View v,String name){
        int id=v.getResources().getIdentifier(name,"id",v.getContext().getPackageName());
        return id!=0 && v.getId()==id;
    }
    private static final class Palette {
        final int bg,panel,ink,muted,line,accent;
        Palette(View v){
            int color=0;
            int rid=v.getResources().getIdentifier("primaryTextColor","color",v.getContext().getPackageName());
            if(rid!=0)color=v.getResources().getColor(rid,v.getContext().getTheme());
            boolean dark=color==0?(v.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)!=Configuration.UI_MODE_NIGHT_NO:
                Color.red(color)+Color.green(color)+Color.blue(color)>384;
            bg=dark?0xff07151d:0xfff1f4f6;panel=dark?0xff13252f:0xffffffff;ink=dark?0xffeef2f5:0xff182830;
            muted=dark?0xff9aadb9:0xff647783;line=dark?0xff273a45:0xffe1e7ea;accent=dark?0xff7ac5f3:0xff216da2;
        }
    }
    private static GradientDrawable surface(View v,int color,int radius){
        GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(v,radius));return d;
    }
    private static GradientDrawable topSurface(View v,int color,int radius){
        GradientDrawable d=new GradientDrawable();d.setColor(color);float r=dp(v,radius);
        d.setCornerRadii(new float[]{r,r,r,r,0,0,0,0});return d;
    }
    private static void background(View v,Drawable b){
        int l=v.getPaddingStart(),t=v.getPaddingTop(),r=v.getPaddingEnd(),bottom=v.getPaddingBottom();
        v.setBackground(b);v.setPaddingRelative(l,t,r,bottom);
    }
    public static void markSheet(Object sheet){try{if(sheet!=null)DETAIL_SHEETS.add(sheet);}catch(Throwable ignored){}}
    private static void note(String s){CrashLog.note("UI77b "+s);}
    private static void whenAttached(View root,Runnable task){
        if(root.isAttachedToWindow()){root.post(task);return;}
        root.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener(){
            @Override public void onViewAttachedToWindow(View v){
                v.removeOnAttachStateChangeListener(this);v.post(task);
            }
            @Override public void onViewDetachedFromWindow(View v){}
        });
    }
    public static void page(Object owner,View root){
        try{
            Diagnostic78.note("UI77_HOOK","page="+(owner==null?"null":owner.getClass().getSimpleName())+" root="+(root==null?"null":root.getClass().getSimpleName()));
        }catch(Throwable ignored){}
        if(root==null||owner==null)return;
        try{
            String name=owner.getClass().getName();
            final boolean sheet=name.equals("com.shabakaty.downloader.on");
            final boolean searchFilter=name.equals("com.shabakaty.downloader.u4");
            if(sheet&&!DETAIL_SHEETS.remove(owner))return;
            final String shortName=name.substring(name.lastIndexOf('.')+1);
            note("hook page="+shortName+" attached="+root.isAttachedToWindow());
            whenAttached(root,()->{
                try{
                    if(!root.isAttachedToWindow()){note("page detached "+shortName);return;}
                    Palette p=new Palette(root);
                    if(sheet){sheet(root,p);return;}
                    if(searchFilter){
                        View filterRoot=id(root,"filter_root_linear_layout")?root:find(root,"filter_root_linear_layout");
                        if(filterRoot==null)note("filter fallback: root missing");
                        else filter(filterRoot,p);
                    }
                    View progress=find(root,"status_progress_bar");
                    if(progress instanceof ProgressBar){
                        ((ProgressBar)progress).setIndeterminateTintList(ColorStateList.valueOf(p.accent));
                        note("progress styled page="+shortName);
                    }else note("progress not present page="+shortName);
                }catch(Throwable e){note("page error "+shortName+" "+e.getClass().getSimpleName());}
            });
        }catch(Throwable e){note("hook error "+e.getClass().getSimpleName());}
    }
    private static void sheet(View root,Palette p){
        if(!id(root,"bottom_list_root_linear_layout")||find(root,"recycler_bottom_lists")==null){note("detail sheet fallback root");return;}
        View handle=find(root,"bottom_sheet_handle_view");
        if(handle==null){note("detail sheet fallback handle");return;}
        // Original sheet shape/background and handle only. Native drag, adapters,
        // selection, click targets and bottom sheet behavior remain untouched.
        background(root,topSurface(root,p.panel,20));
        background(handle,surface(handle,p.muted,4));
        note("detail sheet styled");
        if(root instanceof ViewGroup){
            ViewGroup g=(ViewGroup)root;
            if(g.getChildCount()==3&&g.getChildAt(1) instanceof TextView)
                ((TextView)g.getChildAt(1)).setTextColor(p.ink);
        }
    }
    public static void popup(PopupWindow window,View anchor){
        try{
            if(window==null||anchor==null||!id(anchor,"filter_category_spinner")||
                !anchor.getClass().getName().equals("com.skydoves.powerspinner.PowerSpinnerView"))return;
            View content=window.getContentView();
            if(content==null){note("category popup fallback: content missing");return;}
            if(!id(content,"body")){content=find(content,"body");if(content==null){note("category popup fallback: body missing");return;}}
            Palette p=new Palette(anchor);
            // Retain window focus, dismiss/selection/outside-touch, size and positioning.
            background(content,surface(content,p.panel,14));
            content.setClipToOutline(true);
            Drawable old=window.getBackground();Rect padding=new Rect();if(old!=null)old.getPadding(padding);
            if(old!=null)window.setBackgroundDrawable(new InsetDrawable(surface(content,p.panel,14),padding.left,padding.top,padding.right,padding.bottom));
            note("category popup styled");
        }catch(Throwable e){CrashLog.note("UI77 popup: "+e.getClass().getSimpleName());}
    }
    public static void dialog(Dialog dialog){
        try{
            if(dialog==null||!dialog.isShowing())return;
            Window w=dialog.getWindow();if(w==null)return;View decor=w.getDecorView();
            Palette p=new Palette(decor);Drawable old=decor.getBackground();Rect pad=new Rect();if(old!=null)old.getPadding(pad);
            w.setBackgroundDrawable(new InsetDrawable(surface(decor,p.panel,18),pad.left,pad.top,pad.right,pad.bottom));
            note("native dialog styled");
        }catch(Throwable e){CrashLog.note("UI77 dialog: "+e.getClass().getSimpleName());}
    }
    @SuppressWarnings("deprecation")
    public static void toast(Toast toast){
        // Modern Android text toasts are system-managed. Never replace them with
        // custom overlays, request permissions, or interfere with delivery.
        if(toast==null||Build.VERSION.SDK_INT>=30)return;
        try{
            boolean allowed=false;
            for(StackTraceElement caller:Thread.currentThread().getStackTrace()){
                String s=caller.getClassName();
                if(s.startsWith("com.shabakaty.downloader.")){
                    String n=s.substring("com.shabakaty.downloader.".length());
                    if(n.equals("b34")||n.equals("e21")||n.equals("fb1")||n.equals("jb")||
                        n.equals("jg3")||n.equals("k13")||n.equals("tf4")||n.equals("vg4")||
                        n.equals("yy3")||n.equals("u4")||n.equals("d15")){allowed=true;break;}
                }
            }
            if(!allowed)return;
            View v=toast.getView();if(v==null)return;View msg=v.findViewById(android.R.id.message);
            if(!(msg instanceof TextView))return;
            Palette p=new Palette(v);
            background(v,surface(v,p.panel,14));
            ((TextView)msg).setTextColor(p.ink);
        }catch(Throwable ignored){}
    }

    private static void filter(View root,Palette p)throws Exception{
        if(root.getTag(FILTER_TAG)!=null)return;
        View scroll=find(root,"filter_root_scroll");
        if(!(scroll instanceof ViewGroup)||((ViewGroup)scroll).getChildCount()!=1){note("filter fallback: scroll structure");return;}
        View content=((ViewGroup)scroll).getChildAt(0);
        if(!(content instanceof ViewGroup)||!content.getClass().getName().equals("androidx.constraintlayout.widget.ConstraintLayout")){note("filter fallback: content class");return;}
        ViewGroup g=(ViewGroup)content;
        String[] names={"filter_year_txt","filter_first_year_picker","filter_year_to_txt","filter_second_year_picker",
            "filter_category_txt","filter_category_spinner","filter_rating_txt","filter_rating_slider","filter_staff_txt","textInputEditText"};
        if(g.getChildCount()!=11){note("filter fallback: child count="+g.getChildCount());return;}
        View[] children=new View[11];
        for(int i=0;i<names.length;i++){children[i]=find(g,names[i]);if(children[i]==null||children[i].getParent()!=g){note("filter fallback: missing "+names[i]);return;}}
        children[10]=g.getChildAt(10);
        if(!children[10].getClass().getName().equals("com.google.android.material.button.MaterialButton")||
            !(children[1] instanceof NumberPicker)||!(children[3] instanceof NumberPicker)||
            !children[5].getClass().getName().equals("com.skydoves.powerspinner.PowerSpinnerView")||
            !children[7].getClass().getName().equals("com.google.android.material.slider.Slider")||
            !(children[9] instanceof android.widget.EditText)){note("filter fallback: native control type");return;}
        if(new java.util.HashSet<>(java.util.Arrays.asList(children)).size()!=11){note("filter fallback: duplicate control");return;}
        note("filter structure verified");
        FilterState state=new FilterState(root,scroll,g,children,p);
        root.setTag(FILTER_TAG,state);
        scroll.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->state.update());
        root.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->state.update());
        root.getViewTreeObserver().addOnGlobalLayoutListener(state.initialLayout);
        root.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener(){
            @Override public void onViewAttachedToWindow(View v){state.update();}
            @Override public void onViewDetachedFromWindow(View v){state.stopInitial();}
        });
        state.update();
    }
    private static final class FilterState {
        final View root,scroll;final ViewGroup group;final View[] v;
        final ViewGroup.LayoutParams[] original=new ViewGroup.LayoutParams[11];
        final Drawable oldBackground;final int oldMinHeight,oldPaddingL,oldPaddingT,oldPaddingR,oldPaddingB;
        final Drawable[][] oldIcons=new Drawable[4][];final int[] oldIconPadding=new int[4];
        final int[] labelIndices={0,4,6,8};
        final Palette p;final Constructor<?> ctor;final Field top,start;
        int lastW=-1,lastH=-1,lastDir=-1;boolean applied=false,failed=false;
        String lastReport="";
        View sheet;int originalSheetWidth;boolean widened=false;
        final android.view.ViewTreeObserver.OnGlobalLayoutListener initialLayout=()->update();
        void report(String message){
            if(!message.equals(lastReport)){lastReport=message;note(message);}
        }
        void stopInitial(){
            if(root.getViewTreeObserver().isAlive())root.getViewTreeObserver().removeOnGlobalLayoutListener(initialLayout);
        }
        void restoreSheet(){
            if(!widened||sheet==null)return;
            ViewGroup.LayoutParams lp=sheet.getLayoutParams();
            if(lp!=null){lp.width=originalSheetWidth;sheet.setLayoutParams(lp);}
            widened=false;
        }
        // Only the filter's exact native bottom-sheet frame, never a shared theme
        // or other sheet. Use actual coordinator width when it is wider than sheet.
        boolean widenIfNeeded(){
            if(!(root.getParent() instanceof View))return false;
            View parent=(View)root.getParent();
            if(!id(parent,"design_bottom_sheet")||!(parent.getParent() instanceof ViewGroup))return false;
            ViewGroup coordinator=(ViewGroup)parent.getParent();
            if(!id(coordinator,"coordinator"))return false;
            ViewGroup.LayoutParams lp=parent.getLayoutParams();
            if(!(lp instanceof ViewGroup.MarginLayoutParams))return false;
            ViewGroup.MarginLayoutParams m=(ViewGroup.MarginLayoutParams)lp;
            int available=coordinator.getWidth()-coordinator.getPaddingLeft()-coordinator.getPaddingRight()-m.leftMargin-m.rightMargin;
            if(available<dp(root,720)||parent.getWidth()<=0||available-parent.getWidth()<dp(root,32))return false;
            if(widened&&m.width==available)return false;
            if(!widened){sheet=parent;originalSheetWidth=m.width;widened=true;}
            m.width=available;parent.setLayoutParams(m);
            report("filter widen sheet to "+Math.round(available/root.getResources().getDisplayMetrics().density)+"dp");
            return true;
        }
        FilterState(View root,View scroll,ViewGroup g,View[] views,Palette p)throws Exception{
            this.root=root;this.scroll=scroll;group=g;v=views;this.p=p;
            oldBackground=g.getBackground();oldMinHeight=g.getMinimumHeight();
            oldPaddingL=g.getPaddingStart();oldPaddingT=g.getPaddingTop();oldPaddingR=g.getPaddingEnd();oldPaddingB=g.getPaddingBottom();
            Class<?> type=v[0].getLayoutParams().getClass();
            if(!type.getName().equals("androidx.constraintlayout.widget.ConstraintLayout$a"))throw new IllegalStateException("constraint type");
            ctor=type.getConstructor(int.class,int.class);top=type.getField("h");start=type.getField("s");
            Field below=type.getField("i");
            for(int i=0;i<v.length;i++){
                original[i]=v[i].getLayoutParams();
                if(original[i].getClass()!=type)throw new IllegalStateException("constraint params");
            }
            if(top.getInt(original[0])!=0||start.getInt(original[0])!=0||
                below.getInt(original[1])!=v[0].getId()||below.getInt(original[5])!=v[4].getId()||
                below.getInt(original[7])!=v[6].getId()||below.getInt(original[9])!=v[8].getId())
                throw new IllegalStateException("original filter anchors");
            for(int i=0;i<4;i++){
                TextView label=(TextView)v[labelIndices[i]];
                oldIcons[i]=label.getCompoundDrawablesRelative();oldIconPadding[i]=label.getCompoundDrawablePadding();
            }
        }
        ViewGroup.MarginLayoutParams params(int w,int h,int x,int y)throws Exception{
            ViewGroup.MarginLayoutParams lp=(ViewGroup.MarginLayoutParams)ctor.newInstance(w,h);
            top.setInt(lp,0);start.setInt(lp,0);lp.setMarginStart(x);lp.topMargin=y;return lp;
        }
        void restore(){
            if(!applied)return;
            for(int i=0;i<v.length;i++)v[i].setLayoutParams(original[i]);
            group.setMinimumHeight(oldMinHeight);group.setBackground(oldBackground);
            group.setPaddingRelative(oldPaddingL,oldPaddingT,oldPaddingR,oldPaddingB);
            for(int i=0;i<4;i++){
                TextView label=(TextView)v[labelIndices[i]];Drawable[] d=oldIcons[i];
                label.setCompoundDrawablesRelative(d[0],d[1],d[2],d[3]);label.setCompoundDrawablePadding(oldIconPadding[i]);
            }
            applied=false;lastW=lastH=lastDir=-1;
        }
        void update(){
            if(failed||!root.isAttachedToWindow())return;
            try{
                Configuration c=root.getResources().getConfiguration();int w=scroll.getWidth(),h=scroll.getHeight(),dir=group.getLayoutDirection();
                int wd=Math.round(w/root.getResources().getDisplayMetrics().density);
                int hd=Math.round(h/root.getResources().getDisplayMetrics().density);
                String dims=" config="+c.screenWidthDp+"x"+c.screenHeightDp+
                    " sw="+c.smallestScreenWidthDp+" scroll="+wd+"x"+hd+" font="+c.fontScale+" orientation="+c.orientation;
                // Localized dialog configurations on some tablet ROMs report a
                // smaller smallest-width than the activity. Actual usable width
                // and height are also sufficient evidence; don't depend on SW alone.
                boolean landscape=c.orientation==Configuration.ORIENTATION_LANDSCAPE||
                    (root.getWidth()>root.getHeight()&&wd>=600);
                boolean tablet=c.smallestScreenWidthDp>=600||
                    (c.screenWidthDp>=800&&c.screenHeightDp>=480)||
                    (wd>=800&&hd>=360);
                if(!landscape||!tablet||c.fontScale>1.2f){
                    restore();restoreSheet();if(w>0&&h>0)stopInitial();report("filter native mode"+dims);return;
                }
                if(wd<720&&widenIfNeeded())return;
                if(wd<600||h<=0){
                    restore();if(w>0&&h>0)stopInitial();report("filter waiting/compact"+dims);return;
                }
                if(w==lastW&&h==lastH&&dir==lastDir){stopInitial();return;}
                int edge=dp(root,16),gap=dp(root,14),inside=dp(root,16),footer=dp(root,72);
                // Content always fits its full native scroll range; keyboard or
                // compact height can scroll rather than clipping the original controls.
                int area=Math.max(dp(root,400),h-footer-edge-dp(root,4));
                int col1=(int)((w-2*edge-gap)*0.46f),col2=w-2*edge-gap-col1;
                int x1=edge,x2=edge+col1+gap,y=edge;
                int row=(area-2*gap)/3;
                int inner1=col1-2*inside,inner2=col2-2*inside;
                int wheelGap=dp(root,40),wheelW=(inner1-wheelGap)/2,wheelH=Math.min(dp(root,240),Math.max(dp(root,120),area-dp(root,100)));
                int wheelY=y+(area-wheelH)/2+dp(root,10);
                int row2=y+row+gap,row3=y+2*(row+gap);
                int fieldY=row-dp(root,65),labelH=dp(root,42);
                int buttonY=y+area+dp(root,12);
                ViewGroup.MarginLayoutParams[] next=new ViewGroup.MarginLayoutParams[]{
                    params(inner1,labelH,x1+inside,y+dp(root,8)),
                    params(wheelW,wheelH,x1+inside,wheelY),
                    params(wheelGap,labelH,x1+inside+wheelW,wheelY+(wheelH-labelH)/2),
                    params(wheelW,wheelH,x1+inside+wheelW+wheelGap,wheelY),
                    params(inner2,labelH,x2+inside,y+dp(root,4)),
                    params(inner2,dp(root,52),x2+inside,y+fieldY),
                    params(inner2,labelH,x2+inside,row2+dp(root,4)),
                    params(inner2,dp(root,52),x2+inside,row2+fieldY),
                    params(inner2,labelH,x2+inside,row3+dp(root,4)),
                    params(inner2,dp(root,52),x2+inside,row3+fieldY),
                    params(w-2*edge,dp(root,54),edge,buttonY)
                };
                // Prevalidate all parameters, then update in place. Preserve IDs,
                // bindings, listeners, selection, focus, scroll and original parents.
                applied=true;
                for(int i=0;i<v.length;i++)v[i].setLayoutParams(next[i]);
                group.setMinimumHeight(buttonY+dp(root,64));
                group.setBackground(new Panels(p,w,dir==View.LAYOUT_DIRECTION_RTL,new int[][]{
                    {x1,y,col1,area},{x2,y,col2,row},{x2,row2,col2,row},{x2,row3,col2,row}
                },dp(root,16)));
                group.setPadding(0,0,0,0);
                for(int i=0;i<4;i++){
                    TextView label=(TextView)v[labelIndices[i]];
                    Drawable icon=new Symbol(i,p.muted,dp(root,19));icon.setBounds(0,0,dp(root,19),dp(root,19));
                    label.setCompoundDrawablesRelative(icon,oldIcons[i][1],oldIcons[i][2],oldIcons[i][3]);
                    label.setCompoundDrawablePadding(dp(root,9));
                }
                lastW=w;lastH=h;lastDir=dir;
                stopInitial();report("filter split applied"+dims);
            }catch(Throwable e){try{restore();restoreSheet();stopInitial();}catch(Throwable ignored){}failed=true;note("filter error "+e.getClass().getSimpleName());}
        }
    }
    private static final class Panels extends Drawable {
        final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);final Palette p;final int width,radius;final boolean rtl;final int[][] cards;
        Panels(Palette p,int width,boolean rtl,int[][] cards,int radius){this.p=p;this.width=width;this.rtl=rtl;this.cards=cards;this.radius=radius;}
        @Override public void draw(Canvas c){
            paint.setColor(p.bg);c.drawRect(getBounds(),paint);
            for(int[] card:cards){
                int x=rtl?width-card[0]-card[2]:card[0];paint.setColor(p.panel);
                c.drawRoundRect(x,card[1],x+card[2],card[1]+card[3],radius,radius,paint);
            }
        }
        @Override public void setAlpha(int a){}
        @Override public void setColorFilter(ColorFilter f){}
        @Override public int getOpacity(){return PixelFormat.OPAQUE;}
    }
    private static final class Symbol extends Drawable {
        final int kind,size;final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
        Symbol(int kind,int color,int size){this.kind=kind;this.size=size;paint.setColor(color);paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(1.7f);paint.setStrokeCap(Paint.Cap.ROUND);paint.setStrokeJoin(Paint.Join.ROUND);}
        @Override public void draw(Canvas c){
            Rect b=getBounds();int n=c.save();c.translate(b.left,b.top);c.scale(b.width()/24f,b.height()/24f);
            if(kind==0){c.drawRoundRect(3,5,21,22,3,3,paint);c.drawLine(3,10,21,10,paint);c.drawLine(8,2,8,7,paint);c.drawLine(16,2,16,7,paint);}
            else if(kind==1){for(int i=0;i<2;i++)for(int j=0;j<2;j++)c.drawRoundRect(3+i*10,3+j*10,11+i*10,11+j*10,2,2,paint);}
            else if(kind==2){Path p=new Path();for(int i=0;i<10;i++){double a=i*Math.PI/5-Math.PI/2;float r=i%2==0?10:4.5f;float x=12+(float)Math.cos(a)*r,y=12+(float)Math.sin(a)*r;if(i==0)p.moveTo(x,y);else p.lineTo(x,y);}p.close();c.drawPath(p,paint);}
            else{c.drawCircle(12,7,4,paint);c.drawRoundRect(4,13,20,22,5,5,paint);}
            c.restoreToCount(n);
        }
        @Override public void setAlpha(int a){paint.setAlpha(a);}
        @Override public void setColorFilter(ColorFilter f){paint.setColorFilter(f);}
        @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
        @Override public int getIntrinsicWidth(){return size;}
        @Override public int getIntrinsicHeight(){return size;}
    }
}
