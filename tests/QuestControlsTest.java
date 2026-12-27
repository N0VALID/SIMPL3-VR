package io.github.n0valid.simpl3vr;

import android.app.AlertDialog;
import android.content.*;
import android.media.AudioManager;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowAlertDialog;
import static io.github.n0valid.simpl3vr.LauncherTest.find;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=34, qualifiers="w960dp-h600dp-land")
public class QuestControlsTest {
    public static class Fixture extends Main {
        Intent last;
        @Override void refresh(){}
        @Override boolean external(Intent request){last=request;return true;}
    }
    private ActivityController<Fixture> controller;
    private Fixture app;

    @Before public void setup(){
        RuntimeEnvironment.getApplication().getSharedPreferences("library",0).edit().clear()
            .putBoolean("updates",false).putBoolean("intro",false).putBoolean("still",true).commit();
        controller=Robolectric.buildActivity(Fixture.class).setup();
        app=controller.get();
    }
    @After public void teardown(){controller.pause().stop().destroy();}

    SeekBar slider(View v,String label){
        if(v instanceof SeekBar && label.contentEquals(v.getContentDescription()))return (SeekBar)v;
        if(v instanceof ViewGroup){
            ViewGroup group=(ViewGroup)v;
            for(int i=0;i<group.getChildCount();i++){
                SeekBar child=slider(group.getChildAt(i),label);
                if(child!=null)return child;
            }
        }
        return null;
    }
    void increase(SeekBar bar){
        int key=KeyEvent.KEYCODE_DPAD_RIGHT;
        assertTrue(bar.onKeyDown(key,new KeyEvent(KeyEvent.ACTION_DOWN,key)));
    }

    @Test public void bothShortcutsOpenTheSameControls(){
        ViewGroup brand=(ViewGroup)find(app.root,"SIMPL3 VR").getParent();
        View battery=((ViewGroup)brand.getChildAt(1)).getChildAt(1);
        assertTrue(battery.performClick());
        assertNotNull(slider(app.page,"Media volume"));
        app.onBackPressed();
        assertTrue(find(app.root,"Menu  ☰").performClick());
        AlertDialog menu=ShadowAlertDialog.getLatestAlertDialog();
        ListView options=menu.getListView();
        for(int i=0;i<options.getCount();i++){
            if("Meta settings".equals(options.getItemAtPosition(i))){
                Shadows.shadowOf(menu).clickOnItem(i);
                Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
                assertNotNull(slider(app.page,"SIMPL3 brightness"));
                assertNull(find(app.page,"Camera"));
                assertNotNull(find(app.page,"View captures"));
                return;
            }
        }
        fail("Missing Meta settings");
    }

    @Test public void settingsAndCapturesUseDocumentedSystemDestinations(){
        QuestControls.show(app);
        assertNull(app.last);
        ViewGroup box=(ViewGroup)app.page.getChildAt(0);
        ViewGroup nav=(ViewGroup)box.getChildAt(0);
        View gear=nav.getChildAt(nav.getChildCount()-1);
        assertEquals("Open Quest settings",gear.getContentDescription());
        gear.performClick();
        assertEquals("systemux://settings",app.last.getDataString());
        find(app.page,"View captures").performClick();
        assertEquals("systemux://file-manager",app.last.getDataString());
        assertEquals("/media/",app.last.getStringExtra("uri"));
        app.onBackPressed();
        assertNull(app.page);
        assertTrue(app.root.isShown());
    }
    @Test public void brightnessOnlyAffectsWindowAndCanBeReset(){
        String system=Settings.System.getString(app.getContentResolver(),Settings.System.SCREEN_BRIGHTNESS);
        QuestControls.show(app);
        SeekBar brightness=slider(app.page,"SIMPL3 brightness");
        brightness.setProgress(50);
        increase(brightness);
        assertTrue(app.panelLight>50&&app.panelLight<100);
        assertEquals(app.panelLight,brightness.getProgress());
        find(app.page,"Reset").performClick();
        assertEquals(100,app.panelLight);
        assertEquals(WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE,
                app.getWindow().getAttributes().screenBrightness,0f);
        assertEquals(system,Settings.System.getString(app.getContentResolver(),Settings.System.SCREEN_BRIGHTNESS));
    }
    @Test public void mediaVolumeChangesOnlyFromUserInput(){
        AudioManager audio=app.getSystemService(AudioManager.class);
        audio.setStreamVolume(AudioManager.STREAM_MUSIC,3,0);
        QuestControls.show(app);
        SeekBar bar=slider(app.page,"Media volume");
        assertEquals(3,bar.getProgress());
        assertEquals(3,audio.getStreamVolume(AudioManager.STREAM_MUSIC));
        increase(bar);
        assertTrue(audio.getStreamVolume(AudioManager.STREAM_MUSIC)>3);
        assertEquals(audio.getStreamVolume(AudioManager.STREAM_MUSIC),bar.getProgress());
    }
}
