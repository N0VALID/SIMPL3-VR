package io.github.n0valid.simpl3vr;

import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.view.animation.DecelerateInterpolator;
import android.widget.*;

/** Kept on the same surface as the launcher, including in immersive VR. */
final class ToolSheet extends FrameLayout {
    private final Main host;
    private final int focusMode, accessibility;
    private final LinearLayout list;
    private final ScrollView surface;
    private final boolean narrow;

    ToolSheet(Main host){
        super(host);
        this.host=host;
        narrow=(host.stage.getWidth()>0?host.stage.getWidth():host.getResources().getDisplayMetrics().widthPixels)<host.dp(520);
        focusMode=host.workspace.getDescendantFocusability();
        accessibility=host.workspace.getImportantForAccessibility();
        setAccessibilityPaneTitle("Quick tools");
        setBackgroundColor(0x99000000);
        setFocusableInTouchMode(true);
        setOnClickListener(v->host.closeTools());
        setOnGenericMotionListener((v,e)->true);

        surface=new ScrollView(host);
        surface.setClickable(true);
        surface.setElevation(host.dp(9));
        GradientDrawable backing=host.shape(host.backdrop,24);
        backing.setStroke(host.dp(1),host.heroColor);
        surface.setBackground(backing);
        surface.setClipToOutline(true);
        LayoutParams params=new LayoutParams(-2,-2,Gravity.TOP|Gravity.END);
        int inset=host.dp(16);
        params.setMargins(inset,inset,inset,inset);
        addView(surface,params);
        list=host.row(true);
        int pad=host.dp(12);
        list.setPadding(pad,pad,pad,pad);
        surface.addView(list);
        LinearLayout heading=host.row(false);
        TextView title=host.label("Quick tools",21,host.WHITE);
        title.setPadding(host.dp(7),0,0,0);
        title.setAccessibilityHeading(true);
        host.add(heading,title,0,-2,1);
        TextView close=host.button("×",false,host::closeTools);
        close.setTextSize(23);
        close.setPadding(0,0,0,0);
        close.setContentDescription("Close quick tools");
        host.add(heading,close,48,48,0);
        list.addView(heading);
        pair(tile("RustDesk","Virtual display",host::rustDesk),
             tile("Download Storage","Downloads",()->host.select(5)));
        pair(tile(host.modeName(),"VR",host::toggleFull),
             tile("Refresh library","Refresh",host::refresh));
        if(host.full())single(tile("Recenter view","Recenter",Immersive::resetView));
        View rule=new View(host);
        rule.setBackgroundColor(host.heroColor);
        host.add(list,rule,-1,1,0);
        pair(tile("Meta settings","Controls",()->QuestControls.show(host)),
             tile("Android settings","Android",host::systemSettings));
        pair(tile("SIMPL3 settings","Settings",host::settings),
             tile("Join our Discord","Chat",host::discord));
    }

    @Override protected void onMeasure(int width,int height){
        LayoutParams p=(LayoutParams)surface.getLayoutParams();
        p.width=Math.max(0,Math.min(host.dp(496),MeasureSpec.getSize(width)-p.leftMargin-p.rightMargin));
        super.onMeasure(width,height);
    }

    private TextView tile(String title,String icon,Runnable action){
        TextView button=host.button(title,false,()->{
            if(host.tools!=this)return;
            host.closeTools();
            action.run();
        });
        button.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
        button.setMinHeight(host.dp(62));
        button.setPadding(host.dp(14),host.dp(9),host.dp(9),host.dp(9));
        ControlIcon.attach(host,button,icon);
        return button;
    }
    private void single(TextView button){host.add(list,button,-1,-2,0);}
    private void pair(TextView left,TextView right){
        if(narrow){single(left);single(right);return;}
        LinearLayout row=host.row(false);
        host.add(row,left,0,-2,1);
        host.add(row,right,0,-2,1);
        list.addView(row);
    }

    void open(){
        host.workspace.cancelPendingInputEvents();
        host.workspace.setDescendantFocusability(FOCUS_BLOCK_DESCENDANTS);
        host.workspace.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        host.stage.addView(this);
        requestFocus();
        if(!host.motion())return;
        setAlpha(0);
        animate().alpha(1).setDuration(140).start();
        surface.setScaleX(.93f);surface.setScaleY(.93f);
        surface.setTranslationY(-host.dp(6));
        surface.setPivotY(0);
        surface.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->v.setPivotX(r-l));
        surface.animate().translationY(0).scaleX(1).scaleY(1).setDuration(210)
            .setInterpolator(new DecelerateInterpolator()).start();
        host.revealRows(list,1);
    }
    void close(){
        animate().cancel();
        surface.animate().cancel();
        host.stage.removeView(this);
        host.workspace.setDescendantFocusability(focusMode);
        host.workspace.setImportantForAccessibility(accessibility);
    }
}
