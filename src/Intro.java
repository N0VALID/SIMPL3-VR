package io.github.n0valid.simpl3vr;

import android.animation.*;
import android.view.*;
import android.graphics.*;
import android.widget.FrameLayout;

final class Intro extends View {
    final Paint ink=new Paint(Paint.ANTI_ALIAS_FLAG);
    float time;
    static void show(FrameLayout stage){
        Intro view=new Intro(stage);
        stage.addView(view);
        ValueAnimator clock=ValueAnimator.ofFloat(0,1);
        clock.setDuration(2400);
        clock.setInterpolator(null);
        clock.addUpdateListener(a->{
            view.time=(float)a.getAnimatedValue();
            view.setAlpha(Math.min(1,(1-view.time)*6));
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
        setBackgroundColor(Main.BG);
        setContentDescription("Skip SIMPL3 VR intro");
    }
    float ease(float t){
        t=Math.max(0,Math.min(1,t));return t*t*(3-2*t);
    }
    protected void onDraw(Canvas c){
        float w=getWidth()/2f,h=getHeight()/2f;
        c.translate(w,h);
        float scale=Math.min(w/250,h/165);
        c.scale(scale,scale);
        ink.setShader(new RadialGradient(0,-30,220,0x4421dec5,0x0021dec5,Shader.TileMode.CLAMP));
        c.drawCircle(0,-30,220,ink);ink.setShader(null);
        for(int i=0;i<90;i++){
            double a=i*2.4;
            float r=(float)Math.pow((time*1.45+i*.617)%1,2)*530;
            ink.setColor(i%3==0?0x887a97ff:0x8868f4cf);
            ink.setAlpha((int)(120*(1-ease((time-.32f)*3))));
            float x=(float)Math.cos(a)*r,y=(float)Math.sin(a)*r;
            c.drawLine(x,y-30,x*1.12f,y*1.12f-30,ink);
        }
        for(int i=0;i<3;i++){
            c.save();
            float p=ease((time-.08f*i)*3.5f);
            c.translate((i==1?-1:1)*(1-p)*340,-65+23*i);
            c.skew(-.5f,0);
            ink.setColor(Main.MINT);
            int width=i==1?28:44;
            c.drawRoundRect(-width,-7,width,7,3,3,ink);c.restore();
        }
        ink.setTextAlign(Paint.Align.CENTER);
        ink.setTypeface(Typeface.DEFAULT_BOLD);ink.setTextSize(40);ink.setLetterSpacing(.09f);
        ink.setColor(Main.WHITE);float reveal=ease((time-.35f)*4);
        ink.setAlpha((int)(255*reveal));
        c.drawText("SIMPL3 VR",0,52+20*(1-reveal),ink);
        ink.setColor(Main.DIM); ink.setTextSize(11);
        c.drawText("TAP TO SKIP",0,h/scale-22,ink);
    }
}
