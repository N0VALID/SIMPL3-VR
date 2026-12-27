package io.github.n0valid.simpl3vr;

import android.content.res.ColorStateList;
import android.media.AudioManager;
import android.widget.*;
import android.view.*;
import android.content.*;
import android.content.pm.*;
import android.provider.Settings;
import android.app.ActivityManager;
import android.app.AlertDialog;
import java.util.*;
import java.util.function.IntConsumer;

/** Controls the active SIMPL3 window and the public Android media stream. */
final class QuestControls {
    private static final int MUSIC=AudioManager.STREAM_MUSIC;
    static void show(Main host){
        LinearLayout box=host.panel("META SETTINGS");
        boolean narrow=host.getResources().getConfiguration().screenWidthDp<640;
        LinearLayout controls=host.row(narrow);
        host.add(controls,volume(host),narrow?-1:0,-2,narrow?0:1);
        host.add(controls,brightness(host),narrow?-1:0,-2,narrow?0:1);
        host.add(box,controls,-1,-2,0);
        LinearLayout heading=(LinearLayout)box.getChildAt(0);
        ControlIcon gear=new ControlIcon(host,"settings");
        gear.setPadding(host.dp(10),host.dp(10),host.dp(10),host.dp(10));
        gear.setBackground(host.shape(host.PANEL,14));
        gear.setContentDescription("Open Quest settings");
        gear.setTooltipText("Quest settings");
        gear.setOnClickListener(v->host.questSettings());
        host.react(gear);host.add(heading,gear,50,48,0);

        ArrayList<View> buttons=new ArrayList<>();
        buttons.add(settings(host,"Wi-Fi",Settings.ACTION_WIFI_SETTINGS));
        buttons.add(settings(host,"Bluetooth",Settings.ACTION_BLUETOOTH_SETTINGS));
        buttons.add(settings(host,"Microphone",Settings.ACTION_PRIVACY_SETTINGS));
        buttons.add(tile(host,"VR",host.full()?"Exit immersive":"Enter immersive",host::toggleFull));
        buttons.add(tile(host,"Window manager","SIMPL3 browser",()->windows(host)));
        buttons.add(nativeTool(host,"Travel mode","Travel Mode"));
        buttons.add(settings(host,"Cast",Settings.ACTION_CAST_SETTINGS));
        boolean quiet=host.notifications.quiet();
        LinearLayout dnd=tile(host,"Do not disturb",quiet?"SIMPL3 · On":"SIMPL3 · Off",()->{});
        dnd.setOnClickListener(v->{
            boolean mute=!host.notifications.quiet();
            host.prefs.edit().putBoolean(NoticeCenter.MUTE,mute).apply();
            LinearLayout labels=(LinearLayout)dnd.getChildAt(1);
            ((TextView)labels.getChildAt(1)).setText(mute?"SIMPL3 · On":"SIMPL3 · Off");
            dnd.setSelected(mute);
        });
        dnd.setSelected(quiet);
        buttons.add(dnd);
        buttons.add(nativeTool(host,"Boundary","Boundary","Boundary settings"));
        buttons.add(settings(host,"Battery saver",Settings.ACTION_BATTERY_SAVER_SETTINGS));
        buttons.add(nativeTool(host,"Virtual display","Virtual Display","Remote Desktop","Meta Quest Remote Desktop"));
        buttons.add(nativeTool(host,"Link","Quest Link","Meta Quest Link","Meta Horizon Link","Link"));

        int columns=narrow?2:4;
        for(int i=0;i<buttons.size();i+=columns){
            LinearLayout line=host.row(false);
            for(int j=0;j<columns;j++)host.add(line,buttons.get(i+j),0,68,1);
            host.add(box,line,-1,-2,0);
        }
        LinearLayout extra=host.row(false);
        host.add(extra,settings(host,"Accessibility",Settings.ACTION_ACCESSIBILITY_SETTINGS),0,62,1);
        host.add(extra,host.button("View captures",false,()->{
            if(!host.systemLink("systemux://file-manager","/media/"))
                host.toast("Open Files in the Quest library and select Media.");
        }),0,62,1);
        host.add(box,extra,-1,-2,0);
        host.add(box,host.label("For headset-wide controls, press Meta and select the time and battery in Navigator.",14,host.DIM),-1,-2,0);
    }

    static LinearLayout tile(Main host,String title,String detail,Runnable action){
        LinearLayout tile=host.row(false);
        tile.setBackground(host.shape(host.PANEL,15));
        tile.setPadding(host.dp(9),0,host.dp(4),0);
        host.add(tile,new ControlIcon(host,title),24,24,0);
        LinearLayout labels=host.row(true);
        TextView label=host.label(title,15,host.WHITE);
        label.setMaxLines(2);
        labels.addView(label);
        labels.addView(host.label(detail,12,host.DIM));
        host.add(tile,labels,0,-2,1);
        host.react(tile);
        tile.setOnClickListener(v->action.run());
        return tile;
    }

    // Direct routes must be exported system activities. The caption states the
    // destination before a tap, including the general Quest settings fallback.
    static boolean allowed(Main host,ActivityInfo a){
        return a!=null && a.applicationInfo!=null && a.enabled && a.exported &&
            (a.applicationInfo.flags&(ApplicationInfo.FLAG_SYSTEM|ApplicationInfo.FLAG_UPDATED_SYSTEM_APP))!=0 &&
            (a.permission==null||host.checkSelfPermission(a.permission)==PackageManager.PERMISSION_GRANTED);
    }
    static View settings(Main host,String name,String action){
        Intent query=new Intent(action);
        try{
            for(ResolveInfo item:host.getPackageManager().queryIntentActivities(query,
                    PackageManager.MATCH_DEFAULT_ONLY|PackageManager.MATCH_SYSTEM_ONLY)){
                ActivityInfo a=item.activityInfo;
                if(allowed(host,a)){
                    Intent direct=new Intent(query).setClassName(a.packageName,a.name);
                    String hint=name.equals("Microphone")?"Privacy settings ↗":"Open settings ↗";
                    return tile(host,name,hint,()->{if(!host.external(direct))host.questSettings();});
                }
            }
        }catch(SecurityException ignored){}
        return tile(host,name,"All Quest settings ↗",host::questSettings);
    }
    static View nativeTool(Main host,String name,String... names){
        for(Main.Entry entry:host.library){
            if(entry.intent==null||entry.intent.getComponent()==null)continue;
            if(!(entry.id.startsWith("com.oculus.")||entry.id.startsWith("com.meta.")))continue;
            for(String label:names){
                if(!label.equalsIgnoreCase(entry.original))continue;
                try{
                    if(allowed(host,host.getPackageManager().getActivityInfo(entry.intent.getComponent(),0))){
                        return tile(host,name,"Open app ↗",()->{
                            if(!host.external(new Intent(entry.intent)))host.questSettings();
                        });
                    }
                }catch(PackageManager.NameNotFoundException|SecurityException ignored){}
            }
        }
        return tile(host,name,"All Quest settings ↗",host::questSettings);
    }
    static void windows(Main host){
        LinkedHashMap<String,Runnable> choices=new LinkedHashMap<>();
        choices.put("Open browser",()->host.browse(null));
        choices.put("Browse side by side",()->{
            host.browse(null);
            if(host.windows!=null)host.windows.open(null,true);
        });
        if(!host.full()){
            choices.put("New browser window",()->{
                if(!BrowserWindows.launchTask(host,null)){
                    host.browse(null);
                    host.toast("Quest couldn’t create another window. Use Side by side in the browser.");
                }
            });
            try{
                int n=0;
                for(ActivityManager.AppTask task:host.getSystemService(ActivityManager.class).getAppTasks()){
                    ActivityManager.RecentTaskInfo info=task.getTaskInfo();
                    if(info==null||info.baseActivity==null||
                            !info.baseActivity.equals(new ComponentName(host,BrowserWindow.class)))continue;
                    choices.put("Switch to browser window "+(++n),()->{
                        try{task.moveToFront();}catch(RuntimeException e){host.toast("That window is no longer available.");}
                    });
                }
            }catch(RuntimeException ignored){}
        }
        String[] names=choices.keySet().toArray(new String[0]);
        new AlertDialog.Builder(host).setTitle("Window manager").setItems(names,(d,i)->choices.get(names[i]).run()).show();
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
        card.slider.setMin(20);
        IntConsumer set=level->{
            host.setPanelLight(level);
            card.slider.setProgress(host.panelLight);
            card.value.setText(host.panelLight+"%");
        };
        card.slider.setProgress(host.panelLight);
        card.value.setText(host.panelLight+"%");
        card.onChange(set);
        host.add(card.foot,host.label("Dims SIMPL3 only.",13,host.DIM),0,-2,1);
        TextView reset=host.button("Reset",false,()->set.accept(100));
        reset.setTextColor(host.ACCENT);
        reset.setContentDescription("Reset SIMPL3 brightness");
        host.add(card.foot,reset,-2,40,0);
        return card;
    }
}
