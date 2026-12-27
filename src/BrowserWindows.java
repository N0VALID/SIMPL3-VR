package io.github.n0valid.simpl3vr;

import android.content.*;
import android.view.*;
import android.widget.*;

/** Owns the independent browsers that share a panel, including in immersive mode. */
final class BrowserWindows extends LinearLayout {
    final Main host;
    final View divider;
    Browser first,second;
    float ratio=.5f;
    BrowserWindows(Main host){
        super(host);
        this.host=host;
        setOrientation(HORIZONTAL);
        setBackgroundColor(host.BG);
        setClickable(true);
        first=new Browser(host);
        addView(first,new LayoutParams(0,-1,1));
        divider=new View(host);
        divider.setBackground(host.shape(host.heroColor,5));
        divider.setContentDescription("Resize browser windows. Tap to center.");
        divider.setOnClickListener(v->resize(.5f));
        divider.setOnTouchListener(new OnTouchListener(){
            float start,initial;
            boolean dragged;
            @Override public boolean onTouch(View v,MotionEvent event){
                switch(event.getActionMasked()){
                    case MotionEvent.ACTION_DOWN:
                        start=event.getRawX();initial=ratio;dragged=false;return true;
                    case MotionEvent.ACTION_MOVE:
                        float delta=event.getRawX()-start;
                        if(Math.abs(delta)>host.dp(3))dragged=true;
                        if(dragged)resize(initial+delta/Math.max(1,getWidth()-v.getWidth()));
                        return true;
                    case MotionEvent.ACTION_UP:
                        if(!dragged)v.performClick();
                        return true;
                    default:return true;
                }
            }
        });
    }
    void focus(Browser target){
        if(target==first||target==second)host.browser=target;
    }
    void resize(float fraction){
        if(second==null)return;
        int width=Math.max(1,getWidth()-host.dp(14));
        float min=Math.min(.5f,host.dp(350)/(float)width);
        ratio=Math.max(min,Math.min(1f-min,fraction));
        ((LayoutParams)first.getLayoutParams()).weight=ratio;
        ((LayoutParams)second.getLayoutParams()).weight=1f-ratio;
        requestLayout();
    }
    @Override protected void onSizeChanged(int w,int h,int oldW,int oldH){
        super.onSizeChanged(w,h,oldW,oldH);
        if(w!=oldW&&second!=null)post(()->resize(ratio));
    }
    static boolean launchTask(Main host,String url){
        Intent intent=new Intent(host,BrowserWindow.class)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_NEW_DOCUMENT|
                Intent.FLAG_ACTIVITY_MULTIPLE_TASK|Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT);
        if(WebAddress.allowed(url))intent.putExtra("page",url);
        try{host.startActivity(intent);return true;}
        catch(ActivityNotFoundException|SecurityException unavailable){return false;}
    }
    void open(String url,boolean split){
        if(host.updateDialog!=null)return;
        if(!split&&!host.full()&&launchTask(host,url))return;
        if(second!=null){host.toast("Two windows are already open in this panel.");return;}
        if(getWidth()>0&&getWidth()<host.dp(700)){
            host.toast("Widen this panel for side-by-side windows.");return;
        }
        try{second=new Browser(host);}
        catch(RuntimeException|LinkageError unavailable){host.toast("Couldn’t create a second browser window.");return;}
        addView(divider,new LayoutParams(host.dp(14),-1));
        addView(second,new LayoutParams(0,-1,.5f));
        resize(.5f);
        focus(second);
        if(WebAddress.allowed(url))second.open(url);
        host.appear(second,8);
    }
    void close(Browser target){
        if(target!=first&&target!=second)return;
        if(second==null){host.closeBrowser();return;}
        removeView(target);
        removeView(divider);
        if(target==first)first=second;
        second=null;
        target.dispose();
        first.setLayoutParams(new LayoutParams(0,-1,1));
        focus(first);
    }
    void pause(){
        first.web.onPause();
        if(second!=null)second.web.onPause();
    }
    void resume(){
        if(!first.homeVisible())first.web.onResume();
        if(second!=null&&!second.homeVisible())second.web.onResume();
    }
    void dispose(){
        first.dispose();
        if(second!=null)second.dispose();
    }
}
