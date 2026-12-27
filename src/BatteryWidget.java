package io.github.n0valid.simpl3vr;

import android.content.*;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.os.BatteryManager;
import android.view.Gravity;
import android.widget.TextView;

/** Small headset battery meter, active only while its library header is attached. */
final class BatteryWidget extends TextView {
    private final Main host;
    private final Meter meter;
    private boolean registered;
    private final BroadcastReceiver receiver=new BroadcastReceiver(){
        @Override public void onReceive(Context context,Intent intent){
            if(Intent.ACTION_BATTERY_CHANGED.equals(intent.getAction()))update(intent);
        }
    };

    BatteryWidget(Main host){
        super(host);
        this.host=host;
        setTextSize(13);
        setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
        setGravity(Gravity.CENTER_VERTICAL);
        setSingleLine();
        setIncludeFontPadding(false);
        setMinHeight(host.dp(22));
        setPaddingRelative(host.dp(6),0,0,0);
        meter=new Meter();
        meter.setBounds(0,0,host.dp(20),host.dp(12));
        setCompoundDrawablePadding(host.dp(4));
        setCompoundDrawablesRelative(meter,null,null,null);
        update(null);
    }
    @Override protected void onAttachedToWindow(){
        super.onAttachedToWindow();
        if(registered)return;
        Intent snapshot=host.registerReceiver(receiver,new IntentFilter(Intent.ACTION_BATTERY_CHANGED),
                Context.RECEIVER_NOT_EXPORTED);
        registered=true;
        if(snapshot!=null)update(snapshot);
    }
    @Override protected void onDetachedFromWindow(){
        if(registered){
            host.unregisterReceiver(receiver);
            registered=false;
        }
        super.onDetachedFromWindow();
    }
    static int percent(int level,int scale){
        if(level<0||scale<=0)return -1;
        return Math.min(100,Math.round(100f*level/scale));
    }
    void update(Intent data){
        int level=data==null?-1:percent(data.getIntExtra(BatteryManager.EXTRA_LEVEL,-1),
                data.getIntExtra(BatteryManager.EXTRA_SCALE,-1));
        boolean charging=data!=null&&data.getIntExtra(BatteryManager.EXTRA_STATUS,0)==BatteryManager.BATTERY_STATUS_CHARGING;
        meter.level=level;
        meter.charging=charging;
        meter.invalidateSelf();
        setTextColor(charging?host.ACCENT:host.DIM);
        setText(level<0?"—":level+"%");
        setContentDescription((level<0?"Headset battery unavailable":"Headset battery "+level+"%")
                +(charging?", charging":""));
    }

    private final class Meter extends Drawable {
        private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path bolt=new Path();
        private int level,alpha=255;
        private boolean charging;
        Meter(){
            bolt.moveTo(10.6f,.6f);bolt.lineTo(6f,6.5f);bolt.lineTo(9f,6.5f);
            bolt.lineTo(7.8f,11.4f);bolt.lineTo(13f,5f);bolt.lineTo(10f,5f);bolt.close();
            paint.setStrokeJoin(Paint.Join.ROUND);
        }
        @Override public void draw(Canvas canvas){
            Rect b=getBounds();
            int save=canvas.save();
            canvas.translate(b.left,b.top);canvas.scale(b.width()/20f,b.height()/12f);
            paint.setColor(charging?host.ACCENT:host.DIM);paint.setAlpha(alpha);
            paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(1.2f);
            canvas.drawRoundRect(.7f,1f,17.3f,11f,2,2,paint);
            paint.setStyle(Paint.Style.FILL);
            canvas.drawRoundRect(18.5f,4f,20f,8f,.7f,.7f,paint);
            if(level>0)canvas.drawRoundRect(2.2f,2.5f,2.2f+13.6f*level/100f,9.5f,.9f,.9f,paint);
            if(charging){
                paint.setColor(host.BG);paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(1.5f);canvas.drawPath(bolt,paint);
                paint.setColor(host.ACCENT);paint.setAlpha(alpha);paint.setStyle(Paint.Style.FILL);
                canvas.drawPath(bolt,paint);
            }
            canvas.restoreToCount(save);
        }
        @Override public void setAlpha(int value){alpha=value;invalidateSelf();}
        @Override public void setColorFilter(ColorFilter filter){paint.setColorFilter(filter);invalidateSelf();}
        @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
    }
}
