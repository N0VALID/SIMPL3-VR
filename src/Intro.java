package io.github.n0valid.simpl3vr;

import android.animation.*;
import android.view.View;
import android.graphics.*;
import android.widget.FrameLayout;

final class Intro extends View implements Signal.Ink {
    final Paint ink=new Paint(Paint.ANTI_ALIAS_FLAG);
    final char[] letter=new char[1];
    Canvas surface;
    float time;
    static void show(FrameLayout stage){
        Intro view=new Intro(stage);
        stage.addView(view);
        ValueAnimator clock=ValueAnimator.ofFloat(0,1);
        clock.setDuration(Signal.DURATION);
        clock.setInterpolator(null);
        clock.addUpdateListener(a->{
            view.time=(float)a.getAnimatedValue();
            view.setAlpha(1-Signal.ease((view.time-.92f)*12.5f));
            view.invalidate();
        });
        clock.addListener(new AnimatorListenerAdapter(){
            public void onAnimationEnd(Animator a){stage.removeView(view);}
        });
        view.setOnClickListener(v->clock.cancel());
        clock.start();
    }
    Intro(FrameLayout parent){
        super(parent.getContext());
        setBackgroundColor(Color.BLACK);
        setContentDescription("Skip SIMPL3 VR intro");
        ink.setTypeface(Typeface.create(Typeface.MONOSPACE,Typeface.BOLD));
        ink.setTextAlign(Paint.Align.CENTER);
    }
    public void glyph(char ch,float x,float y,int light,boolean title){
        ink.setColor(Color.rgb(light,light,Math.min(255,light+light/9)));
        ink.setTextSize(title?21:16);
        letter[0]=ch;
        surface.drawText(letter,0,1,x,y+(title?7:5),ink);
    }
    protected void onDraw(Canvas c){
        float scale=Math.max(getWidth()/1024f,getHeight()/720f);
        if(scale<=0)return;
        c.save();c.translate(getWidth()/2f,getHeight()/2f);c.scale(scale,scale);
        surface=c;
        Signal.frame(this,time,getWidth()/scale,getHeight()/scale);
        surface=null;c.restore();
    }
}
