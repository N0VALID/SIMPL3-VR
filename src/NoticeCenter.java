package io.github.n0valid.simpl3vr;

import android.animation.ValueAnimator;
import android.content.SharedPreferences;
import android.graphics.*;
import android.graphics.drawable.*;
import android.text.format.DateUtils;
import android.view.*;
import android.widget.*;
import org.json.*;

/** Recent events created by SIMPL3. No Android notification listener or cloud sync. */
final class NoticeCenter extends View {
    static final String LOG="notifications.history",NEW="notifications.unread",MUTE="notifications.quiet";
    private static final int LIMIT=30;
    private final Main host;
    private final SharedPreferences prefs;
    private final Paint brush=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path outline=new Path();
    private final ValueAnimator ring=ValueAnimator.ofFloat(0,-10,7,-3,0);
    private int count;
    private float angle;
    private final SharedPreferences.OnSharedPreferenceChangeListener observer=(p,key)->{
        if(key==null||NEW.equals(key))updateBadge();
    };
    NoticeCenter(Main host){
        super(host);
        this.host=host;
        prefs=host.prefs;
        setBackground(new RippleDrawable(android.content.res.ColorStateList.valueOf(0x44ffffff),host.shape(host.PANEL,16),null));
        setTooltipText("Notifications");
        setOnClickListener(v->open());
        host.react(this);
        ring.setDuration(320);
        ring.setInterpolator(new android.view.animation.LinearInterpolator());
        ring.addUpdateListener(v->{angle=(float)v.getAnimatedValue();invalidate();});
        outline.moveTo(15,31);outline.lineTo(35,31);
        outline.cubicTo(30,26,36,16,25,15);
        outline.cubicTo(14,16,20,26,15,31);
        outline.moveTo(23,35);outline.quadTo(25,37,27,35);
        outline.moveTo(25,13);outline.lineTo(25,15);
        updateBadge();
    }
    @Override protected void onAttachedToWindow(){
        super.onAttachedToWindow();prefs.registerOnSharedPreferenceChangeListener(observer);updateBadge();
    }
    @Override protected void onDetachedFromWindow(){
        prefs.unregisterOnSharedPreferenceChangeListener(observer);
        ring.cancel();
        angle=0;
        super.onDetachedFromWindow();
    }
    int unread(){return prefs.getInt(NEW,0);}
    void updateBadge(){
        int next=unread();
        boolean incoming=next>count;
        count=next;
        setContentDescription("Notifications, "+count+" unread");
        ring.cancel();
        angle=0;
        if(incoming&&isShown()&&!quiet()&&host.motion())ring.start();
        invalidate();
    }
    @Override protected void onDraw(Canvas canvas){
        super.onDraw(canvas);
        canvas.save();canvas.scale(getWidth()/50f,getHeight()/50f);
        brush.setColor(host.WHITE);brush.setStyle(Paint.Style.STROKE);brush.setStrokeWidth(2);
        brush.setStrokeCap(Paint.Cap.ROUND);brush.setStrokeJoin(Paint.Join.ROUND);
        canvas.save();
        canvas.rotate(angle,25,14);
        canvas.drawPath(outline,brush);
        canvas.restore();
        int n=count;
        if(n>0){
            float scale=1f+Math.abs(angle)*.009f;
            canvas.scale(scale,scale,37,12);
            brush.setStyle(Paint.Style.FILL);brush.setColor(host.PANEL);
            canvas.drawCircle(37,12,11,brush);
            brush.setColor(host.ACCENT);canvas.drawCircle(37,12,9,brush);
            brush.setTypeface(Typeface.DEFAULT_BOLD);brush.setTextAlign(Paint.Align.CENTER);
            brush.setTextSize(n<10?12:10);brush.setColor(host.BG);
            canvas.drawText(String.valueOf(n),37,16,brush);
        }
        canvas.restore();
    }
    JSONArray history(){
        try{return new JSONArray(prefs.getString(LOG,"[]"));}
        catch(JSONException bad){return new JSONArray();}
    }
    boolean quiet(){return prefs.getBoolean(MUTE,false);}
    void record(String type,String message){
        long now=System.currentTimeMillis();
        JSONArray list=history(),last=list.optJSONArray(0);
        if(last!=null&&message.equals(last.optString(2))&&now-last.optLong(0)<5000)return;
        JSONArray updated=new JSONArray().put(new JSONArray().put(now).put(type).put(message));
        for(int i=0;i<list.length()&&updated.length()<LIMIT;i++){
            JSONArray item=list.optJSONArray(i);
            if(item!=null)updated.put(item);
        }
        prefs.edit().putString(LOG,updated.toString()).putInt(NEW,Math.min(LIMIT,unread()+1)).apply();
    }
    static String badge(String type){
        if(type.equals("Downloads"))return "↓";
        if(type.equals("Updates"))return "↑";
        if(type.equals("Browser"))return "☆";
        if(type.equals("RustDesk"))return "↗";
        return "i";
    }
    private void open(){
        if(host.browser!=null||host.updateDialog!=null)return;
        LinearLayout box=host.panel("NOTIFICATIONS");
        int n=unread();
        prefs.edit().putInt(NEW,0).apply();
        LinearLayout top=host.row(false);
        TextView count=host.label(n==0?"Recent activity":n+" new",19,host.WHITE);
        host.add(top,count,0,-2,1);
        TextView silence=host.button(quiet()?"Show banners":"Mute banners",false,()->{});
        silence.setOnClickListener(v->{
            boolean muted=!quiet();
            prefs.edit().putBoolean(MUTE,muted).apply();
            silence.setText(muted?"Show banners":"Mute banners");
        });
        host.add(top,silence,-2,44,0);
        TextView clear=host.button("Clear all",false,()->{});
        host.add(top,clear,-2,44,0);
        host.add(box,top,-1,-2,0);
        JSONArray list=history();
        LinearLayout feed=host.row(true);
        box.addView(feed,-1,-2);
        Runnable empty=()->{
            for(int i=0;i<feed.getChildCount();i++)feed.getChildAt(i).animate().cancel();
            feed.removeAllViews();
            clear.setVisibility(GONE);
            count.setText("All caught up");
            TextView message=host.label("Your latest SIMPL3 alerts will appear here.",16,host.DIM);
            message.setBackground(host.shape(host.PANEL,20));
            message.setGravity(Gravity.CENTER);
            message.setPadding(host.dp(20),host.dp(50),host.dp(20),host.dp(50));
            host.add(feed,message,-1,-2,0);
            if(host.motion())host.appear(message,4);
        };
        clear.setOnClickListener(v->{
            prefs.edit().remove(LOG).putInt(NEW,0).apply();
            empty.run();
        });
        if(list.length()==0){empty.run();return;}
        boolean reveal=host.motion();
        for(int i=0;i<list.length();i++){
            JSONArray item=list.optJSONArray(i);
            if(item==null)continue;
            String type=item.optString(1);
            LinearLayout row=host.row(false);
            row.setPadding(host.dp(10),host.dp(8),host.dp(14),host.dp(8));
            GradientDrawable bg=host.shape(i<n?host.PANEL:host.backdrop,16);
            bg.setStroke(host.dp(1),i<n?host.heroColor:host.PANEL);
            row.setBackground(bg);
            TextView icon=host.label(badge(type),21,i<n?host.BG:host.ACCENT);
            icon.setGravity(Gravity.CENTER);
            icon.setBackground(host.shape(i<n?host.ACCENT:host.heroColor,20));
            host.add(row,icon,40,40,0);
            LinearLayout text=host.row(true);
            LinearLayout meta=host.row(false);
            host.add(meta,host.label(type,13,host.ACCENT),0,-2,1);
            long when=item.optLong(0);
            long now=System.currentTimeMillis();
            String time=now-when<60000?"Just now":DateUtils.getRelativeTimeSpanString(when,now,DateUtils.MINUTE_IN_MILLIS).toString();
            host.add(meta,host.label(time,13,host.DIM),-2,-2,0);
            text.addView(meta);
            host.add(text,host.label(item.optString(2),16,host.WHITE),-1,-2,0);
            host.add(row,text,0,-2,1);
            host.add(feed,row,-1,-2,0);
            // Limit the stagger to the first screenful, even for a full history.
            if(reveal&&i<6){
                row.setAlpha(.48f);
                row.setTranslationY(host.dp(6));
                row.animate().alpha(1f).translationY(0).setDuration(155).setStartDelay(i*22L)
                    .setInterpolator(new android.view.animation.DecelerateInterpolator()).start();
            }
        }
    }
}
