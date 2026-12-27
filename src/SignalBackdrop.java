package io.github.n0valid.simpl3vr;

import android.graphics.*;
import android.os.SystemClock;
import android.view.View;

/** The intro's actual glyph field, held in its legible middle phase after the reveal. */
final class SignalBackdrop extends View implements Signal.Ink {
    private final Main host;
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final char[] letter=new char[1];
    private final boolean animate,remote;
    private long started;
    private boolean visible;
    private Canvas surface;

    SignalBackdrop(Main host){this(host,false);}
    SignalBackdrop(Main host,boolean remote){
        super(host);
        this.remote=remote;
        this.host=host;
        animate=host.motion();
        setBackgroundColor(host.BG);
        paint.setTypeface(Typeface.create(Typeface.MONOSPACE,Typeface.BOLD));
        paint.setTextAlign(Paint.Align.CENTER);
        setContentDescription("SIMPL3 VR");
    }

    @Override public void onVisibilityAggregated(boolean shown){
        super.onVisibilityAggregated(shown);
        visible=shown;
        if(shown){
            started=SystemClock.uptimeMillis();
            invalidate();
        }
    }

    @Override protected void onDraw(Canvas canvas){
        float w=getWidth(),h=getHeight();
        float scale=Math.max(w/720f,h/510f);
        if(scale<=0)return;
        float seconds=(SystemClock.uptimeMillis()-started)/1000f;
        float phase=.475f;
        if(animate){
            // Keep every letter visible during the slow loop, including at its turning points.
            phase=seconds<1.45f ? .12f+.355f*Signal.ease(seconds/1.45f)
                : .585f-.11f*(float)Math.cos((seconds-1.45f)*.55);
        }
        float cy=remote?host.dp(119):Math.max(0,h-host.dp(64))*.5f;
        if(remote)scale=Math.min(scale,host.dp(2));
        canvas.save();
        canvas.translate(w*.5f,cy);
        canvas.scale(scale,scale);
        surface=canvas;
        Signal.frame(this,phase,w/scale,(h-cy)*2/scale);
        surface=null;
        canvas.restore();
        if(visible&&animate)postInvalidateDelayed(50);
    }

    @Override public void glyph(char ch,float x,float y,int light,boolean title){
        paint.setColor(title?host.WHITE:host.ACCENT);
        paint.setAlpha(title?light:Math.min(100,light*2));
        paint.setTextSize(title?24:15);
        letter[0]=ch;
        surface.drawText(letter,0,1,x,y+(title?8:5),paint);
    }
}
