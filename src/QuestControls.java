package io.github.n0valid.simpl3vr;

import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.*;
import android.content.res.ColorStateList;
import android.media.AudioManager;
import android.provider.MediaStore;
import android.provider.Settings;
import android.view.WindowManager;
import android.widget.*;
import java.util.function.IntConsumer;

/** Controls the active SIMPL3 window and the public Android media stream. */
final class QuestControls {
    private static final int MUSIC=AudioManager.STREAM_MUSIC;
    private static final String VIDEO="Hold the Meta button and long-press the right trigger. Repeat to stop recording.";
    private static final String PHOTO="Hold the Meta button and tap the right trigger.";

    static void show(Main host){
        LinearLayout box=host.panel("META SETTINGS");
        boolean narrow=host.getResources().getConfiguration().screenWidthDp<640;
        LinearLayout controls=host.row(narrow);
        host.add(controls,volume(host),narrow?-1:0,-2,narrow?0:1);
        host.add(controls,brightness(host),narrow?-1:0,-2,narrow?0:1);
        host.add(box,controls,-1,-2,0);
        host.add(box,host.button("Open Quest settings  ↗",true,host::questSettings),-1,50,0);
        host.add(box,host.label("For headset brightness, volume and Wi-Fi, press Meta and select the time and battery in Navigator.",14,host.DIM),-1,-2,0);

        TextView heading=host.label("CAMERA & RECORDING",13,host.ACCENT);
        heading.setAccessibilityHeading(true);
        heading.setPadding(0,host.dp(14),0,0);
        host.add(box,heading,-1,-2,0);
        LinearLayout actions=host.row(false);
        host.add(actions,host.button("Camera",false,()->camera(host)),0,50,1);
        host.add(actions,host.button("View captures",false,()->{
            if(!host.systemLink("systemux://file-manager","/media/"))
                host.toast("Open Files in the Quest library and select Media.");
        }),0,50,1);
        host.add(box,actions,-1,-2,0);
        guide(host,box,"Record video",VIDEO,narrow);
        guide(host,box,"Screenshot",PHOTO,narrow);
    }

    private static void guide(Main host,LinearLayout box,String title,String text,boolean narrow){
        LinearLayout line=host.row(narrow);
        host.add(line,host.label(title,15,host.WHITE),narrow?-1:128,-2,0);
        host.add(line,host.label(text,14,host.DIM),narrow?-1:0,-2,narrow?0:1);
        host.add(box,line,-1,-2,0);
    }

    private static class Level extends LinearLayout {
        final TextView value;
        final SeekBar slider;
        final LinearLayout foot;
        Level(Main host,String title){
            super(host);
            setOrientation(VERTICAL);
            setBackground(host.shape(host.PANEL,18));
            setPadding(host.dp(12),host.dp(10),host.dp(12),host.dp(6));
            LinearLayout line=host.row(false);
            value=host.label("",15,host.ACCENT);
            host.add(line,host.label(title,17,host.WHITE),0,-2,1);
            host.add(line,value,-2,-2,0);
            addView(line);
            slider=new SeekBar(host);
            slider.setContentDescription(title);
            slider.setProgressTintList(ColorStateList.valueOf(host.ACCENT));
            slider.setThumbTintList(ColorStateList.valueOf(host.ACCENT));
            addView(slider,-1,host.dp(48));
            foot=host.row(false);
            foot.setMinimumHeight(host.dp(44));
            addView(foot);
        }
        void onChange(IntConsumer change){
            slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
                public void onProgressChanged(SeekBar bar,int progress,boolean fromUser){
                    if(fromUser)change.accept(progress);
                }
                public void onStartTrackingTouch(SeekBar bar){}
                public void onStopTrackingTouch(SeekBar bar){}
            });
        }
    }

    private static Level volume(Main host){
        AudioManager audio=host.getSystemService(AudioManager.class);
        TextView hint=host.label("Affects media across apps.",13,host.DIM);
        Level card=new Level(host,"Media volume"){
            @Override public void onWindowFocusChanged(boolean focused){
                super.onWindowFocusChanged(focused);
                if(focused)readVolume(this,audio,hint);
            }
        };
        host.add(card.foot,hint,-1,-2,0);
        readVolume(card,audio,hint);
        card.onChange(level->{
            try{
                audio.setStreamVolume(MUSIC,level,0);
                readVolume(card,audio,hint);
                if(card.slider.isEnabled() && card.slider.getProgress()!=level)
                    hint.setText("Quest limited this volume change.");
            }catch(RuntimeException denied){
                readVolume(card,audio,hint);
                card.slider.setEnabled(false);
                hint.setText("Use the headset volume buttons.");
            }
        });
        return card;
    }

    private static void readVolume(Level card,AudioManager audio,TextView hint){
        try{
            if(audio!=null && !audio.isVolumeFixed()){
                int low=audio.getStreamMinVolume(MUSIC),high=audio.getStreamMaxVolume(MUSIC);
                if(high>low){
                    int current=audio.getStreamVolume(MUSIC);
                    card.slider.setMax(high);
                    card.slider.setMin(low);
                    card.slider.setProgress(current);
                    card.value.setText(Math.round((current-low)*100f/(high-low))+"%");
                    card.slider.setEnabled(true);
                    hint.setText("Affects media across apps.");
                    return;
                }
            }
        }catch(RuntimeException unavailable){
            // The audio service may not be exposed to an embedded display.
        }
        card.slider.setEnabled(false);
        card.value.setText("Quest");
        hint.setText("Use the headset volume buttons.");
    }

    private static Level brightness(Main host){
        Level card=new Level(host,"SIMPL3 brightness");
        card.slider.setMax(100);
        card.slider.setMin(10);
        readBrightness(host,card);
        card.onChange(level->applyBrightness(host,card,level/100f));
        host.add(card.foot,host.label("This window only.",13,host.DIM),0,-2,1);
        TextView reset=host.button("Reset",false,()->applyBrightness(host,card,WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE));
        reset.setTextColor(host.ACCENT);
        reset.setContentDescription("Reset brightness to headset default");
        host.add(card.foot,reset,-2,40,0);
        return card;
    }
    private static void readBrightness(Main host,Level card){
        float current=host.getWindow().getAttributes().screenBrightness;
        if(current<0){
            // A system reading only positions the thumb. It never overrides the headset.
            int level=128;
            try{level=Settings.System.getInt(host.getContentResolver(),Settings.System.SCREEN_BRIGHTNESS,128);}
            catch(SecurityException ignored){}
            card.slider.setProgress(Math.round(level*100f/255));
            card.value.setText("System");
        }else{
            int level=Math.round(current*100);
            card.slider.setProgress(level);
            card.value.setText(level+"%");
        }
    }
    private static void applyBrightness(Main host,Level card,float level){
        WindowManager.LayoutParams attributes=new WindowManager.LayoutParams();
        attributes.copyFrom(host.getWindow().getAttributes());
        attributes.screenBrightness=level;
        try{host.getWindow().setAttributes(attributes);}
        catch(RuntimeException denied){host.toast("Use Quick controls in Navigator to adjust headset brightness.");}
        readBrightness(host,card);
    }

    private static void camera(Main host){
        Intent camera=new Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA);
        try{
            int flags=PackageManager.MATCH_DEFAULT_ONLY|PackageManager.MATCH_SYSTEM_ONLY;
            for(ResolveInfo match:host.getPackageManager().queryIntentActivities(camera,flags)){
                ActivityInfo info=match.activityInfo;
                if(info==null||!info.exported||!info.enabled||info.applicationInfo==null)continue;
                if((info.applicationInfo.flags&(ApplicationInfo.FLAG_SYSTEM|ApplicationInfo.FLAG_UPDATED_SYSTEM_APP))==0)continue;
                if(host.external(new Intent(camera).setClassName(info.packageName,info.name)))return;
            }
        }catch(SecurityException denied){
            // Some Horizon OS releases do not expose a public camera activity.
        }
        new AlertDialog.Builder(host).setTitle("Quest camera")
            .setMessage("Open Camera from the Quest library, or use the right controller.\n\nScreenshot\n"+PHOTO+"\n\nRecord video\n"+VIDEO)
            .setPositiveButton("Done",null).show();
    }
}
