package io.github.n0valid.simpl3vr;

import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.text.InputType;
import android.view.*;
import android.view.inputmethod.EditorInfo;
import android.widget.*;

/** A local connection screen. RustDesk owns authentication and the live desktop. */
final class RustDeskPanel extends ScrollView {
    static final String PACKAGE="com.carriez.flutter_hbb";
    static final String SAVED="rustDeskComputer";
    private TextView forget;
    private final Main host;
    private final LinearLayout card;
    private Intent launcher;
    private enum Client { READY, MISSING, BLOCKED }
    private Client state;
    EditText computerId;

    RustDeskPanel(Main a){
        super(a);
        host=a;
        setFillViewport(true);
        setBackgroundColor(a.BG);
        FrameLayout screen=new FrameLayout(a);
        screen.setFocusableInTouchMode(true);
        addView(screen,-1,-2);
        screen.addView(new SignalBackdrop(a,true),-1,-1);
        TextView back=a.button("‹  Back",false,()->{a.closePage();a.appear(a.root,6);});
        FrameLayout.LayoutParams top=new FrameLayout.LayoutParams(-2,a.dp(48),Gravity.TOP|Gravity.START);
        top.setMargins(a.dp(20),a.dp(16),0,0);
        screen.addView(back,top);
        card=new LinearLayout(a){
            @Override protected void onMeasure(int width,int height){
                int w=Math.min(a.dp(474),MeasureSpec.getSize(width));
                super.onMeasure(MeasureSpec.makeMeasureSpec(w,MeasureSpec.EXACTLY),height);
            }
        };
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(a.dp(18),a.dp(17),a.dp(18),a.dp(18));
        GradientDrawable panel=a.shape(a.backdrop,22);
        panel.setStroke(a.dp(1),a.heroColor);
        card.setBackground(panel);
        FrameLayout.LayoutParams bounds=new FrameLayout.LayoutParams(-2,-2,Gravity.TOP|Gravity.CENTER_HORIZONTAL);
        bounds.setMargins(a.dp(14),a.dp(177),a.dp(14),a.dp(36));
        screen.addView(card,bounds);
        refreshClient();
    }

    void refreshClient(){
        Client current=Client.BLOCKED;
        try{
            PackageManager pm=host.getPackageManager();
            launcher=pm.getLaunchIntentForPackage(PACKAGE);
            if(launcher!=null)current=Client.READY;
            else pm.getApplicationInfo(PACKAGE,0);
        }catch(PackageManager.NameNotFoundException missing){
            current=Client.MISSING;
        }catch(SecurityException denied){
            launcher=null;
        }
        if(state==current)return;
        state=current;
        card.removeAllViews();
        computerId=null;
        LinearLayout heading=host.row(false);
        host.add(heading,new Monitor(host),42,42,0);
        LinearLayout text=host.row(true);
        text.setPadding(host.dp(5),0,0,0);
        text.addView(host.label("RustDesk",22,host.WHITE));
        text.addView(host.label("Remote desktop",14,host.DIM));
        host.add(heading,text,0,-2,1);
        card.addView(heading);
        if(state==Client.READY)connection();
        else if(state==Client.MISSING){
            description("Download the official RustDesk app for Quest, then open the APK in Downloads with your installer. Run RustDesk on your computer too.");
            host.add(card,host.button("Download RustDesk",true,host::downloadRustDesk),-1,50,0);
            host.add(card,host.button("Check again",false,this::retry),-1,46,0);
        }else{
            description("Quest couldn’t open RustDesk. Check that it’s enabled and try launching it from Quest Home.");
            host.add(card,host.button("Check again",false,this::retry),-1,48,0);
        }
    }
    private void retry(){
        refreshClient();
        if(state!=Client.READY)host.notifyUser("RustDesk",state==Client.MISSING?"RustDesk isn’t installed yet.":"RustDesk is unavailable on this headset.");
    }
    private void description(String message){
        TextView hint=host.label(message,15,host.DIM);
        hint.setPadding(0,host.dp(9),0,host.dp(9));
        hint.setLineSpacing(host.dp(3),1f);
        host.add(card,hint,-1,-2,0);
    }
    private void connection(){
        description("Connect saves this computer ID on your headset. Approve the request on your computer.");
        computerId=new EditText(host);
        computerId.setHint("Computer ID");
        computerId.setContentDescription("RustDesk computer ID");
        computerId.setSingleLine();
        computerId.setTextSize(18);
        computerId.setTypeface(Typeface.MONOSPACE);
        computerId.setHintTextColor(host.DIM);
        computerId.setTextColor(host.WHITE);
        computerId.setBackground(host.shape(host.PANEL,14));
        computerId.setPadding(host.dp(15),0,host.dp(12),0);
        computerId.setSaveEnabled(false);
        computerId.setImportantForAutofill(IMPORTANT_FOR_AUTOFILL_NO);
        // Request a numeric keyboard while preserving pasted input for full validation.
        computerId.setRawInputType(InputType.TYPE_CLASS_NUMBER);
        computerId.setImeOptions(EditorInfo.IME_ACTION_GO|EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
        computerId.setOnEditorActionListener((v,id,e)->{
            if(id!=EditorInfo.IME_ACTION_GO)return false;
            connect();return true;
        });
        String saved=host.prefs.getString(SAVED,"");
        if(saved.matches("[0-9]{6,16}"))computerId.setText(saved);
        computerId.setSelectAllOnFocus(true);
        host.add(card,computerId,-1,56,0);
        host.add(card,host.button("Connect",true,this::connect),-1,52,0);
        TextView manual=host.button("Open RustDesk",false,this::openClient);
        manual.setBackground(null);
        manual.setTextColor(host.DIM);
        LinearLayout links=host.row(false);
        host.add(links,manual,0,46,1);
        forget=host.button("Forget ID",false,()->{
            host.prefs.edit().remove(SAVED).apply();
            computerId.setText("");
            computerId.setError(null);
            forget.setVisibility(GONE);
            host.notifyUser("RustDesk","Computer ID removed from SIMPL3.");
        });
        forget.setBackground(null);
        forget.setTextColor(host.DIM);
        forget.setVisibility(computerId.length()==0?GONE:VISIBLE);
        host.add(links,forget,0,46,1);
        card.addView(links);
    }
    private void connect(){
        String id=computerId.getText().toString().replace(" ","");
        if(!id.matches("[0-9]{6,16}")){
            computerId.setError("Enter a numeric computer ID, or open RustDesk for a custom ID.");
            computerId.requestFocus();
            return;
        }
        Uri address=new Uri.Builder().scheme("rustdesk").authority("connection")
            .appendPath("new").appendPath(id).appendQueryParameter("request-approval","true").build();
        // Always pin this URI to RustDesk. No passwords, server configuration or browser fallback.
        Intent request=new Intent(Intent.ACTION_VIEW,address).setPackage(PACKAGE);
        try{
            // Launch the session directly on this back stack when the client permits.
            host.startActivity(request);
        }catch(android.content.ActivityNotFoundException unavailable){
            host.notifyUser("RustDesk","Update RustDesk to connect by ID, or choose Open RustDesk.");
            return;
        }catch(SecurityException blocked){
            host.notifyUser("RustDesk","Quest blocked the connection request.");
            return;
        }
        host.prefs.edit().putString(SAVED,id).apply();
        computerId.setText(id);
        computerId.clearFocus();
        forget.setVisibility(VISIBLE);
    }
    private void openClient(){
        if(launcher==null||!host.external(new Intent(launcher))){
            host.notifyUser("RustDesk","Quest couldn’t open RustDesk. Try launching it from Quest Home.");
            refreshClient();
            return;
        }
        if(computerId!=null)computerId.clearFocus();
    }
    private static final class Monitor extends View {
        final Paint ink=new Paint(Paint.ANTI_ALIAS_FLAG);
        Monitor(Main host){
            super(host);
            setBackground(host.shape(host.PANEL,12));
            ink.setColor(host.ACCENT);
            ink.setStyle(Paint.Style.STROKE);
            ink.setStrokeCap(Paint.Cap.ROUND);
            ink.setStrokeWidth(1.8f);
        }
        @Override protected void onDraw(Canvas canvas){
            canvas.save();
            canvas.scale(getWidth()/42f,getHeight()/42f);
            canvas.drawRoundRect(9,10,33,26,3,3,ink);
            canvas.drawLine(21,26,21,31,ink);
            canvas.drawLine(15,31,27,31,ink);
            canvas.restore();
        }
    }
}
