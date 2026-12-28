package io.github.n0valid.simpl3vr;

import android.content.ComponentName;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Looper;
import android.provider.Settings;
import android.widget.TextView;
import java.util.ArrayList;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowPackageManager;
import static io.github.n0valid.simpl3vr.LauncherTest.find;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=34,qualifiers="w960dp-h600dp-land")
public class AndroidSettingsTest {
    private static final String PACKAGE="com.android.settings";
    public static class Fixture extends Main {
        final ArrayList<Intent> requests=new ArrayList<>();
        boolean appInfoAvailable, directAvailable;
        @Override void refresh(){}
        @Override boolean external(Intent i){
            if(i==null)return false;
            requests.add(new Intent(i));
            if(Settings.ACTION_APPLICATION_DETAILS_SETTINGS.equals(i.getAction()))return appInfoAvailable;
            if(Intent.ACTION_VIEW.equals(i.getAction()))return true;
            return directAvailable;
        }
    }
    private ActivityController<Fixture> controller;
    private Fixture app;

    @Before public void start(){
        RuntimeEnvironment.getApplication().getSharedPreferences("library",0).edit().clear()
            .putBoolean("updates",false).putBoolean("intro",false).putBoolean("still",true).commit();
        controller=Robolectric.buildActivity(Fixture.class).setup();
        app=controller.get();
    }
    @After public void stop(){controller.pause().stop().destroy();}
    private void idle(){Shadows.shadowOf(Looper.getMainLooper()).idle();}
    private void click(String caption){
        TextView button=find(app.page,caption);
        assertNotNull(caption,button);
        assertTrue(button.isShown());
        assertTrue(button.performClick());
        idle();
    }
    private void assertAppInfo(Intent i){
        assertEquals(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,i.getAction());
        assertEquals(PACKAGE,i.getPackage());
        assertEquals("package:"+PACKAGE,i.getDataString());
    }
    private void assertQuest(Intent i,String path){
        assertEquals(Intent.ACTION_VIEW,i.getAction());
        assertEquals("systemux://settings",i.getDataString());
        assertEquals("com.oculus.vrshell",i.getComponent().getPackageName());
        assertEquals(path,i.getStringExtra("uri"));
    }

    @Test public void enteringRequestsScopedAppInfoOnceAndReturningDoesNotLoop(){
        app.appInfoAvailable=true;
        app.systemSettings();
        idle();
        assertEquals(1,app.requests.size());
        assertAppInfo(app.requests.get(0));
        controller.pause().resume();
        idle();
        assertEquals(1,app.requests.size());
        assertTrue(app.page.isShown());
        assertNotNull(find(app.page,"Open"));
        click("App info");
        assertEquals(2,app.requests.size());
        assertAppInfo(app.requests.get(1));
        app.onBackPressed();
        assertNull(app.page);
        assertTrue(app.root.isShown());
    }

    @Test public void openUsesInstalledAndroidLauncherOnlyOnUserTap(){
        ComponentName component=new ComponentName(PACKAGE,PACKAGE+".MyLauncher");
        ShadowPackageManager pm=Shadows.shadowOf(app.getPackageManager());
        pm.addActivityIfNotPresent(component).exported=true;
        IntentFilter filter=new IntentFilter(Intent.ACTION_MAIN);
        filter.addCategory(Intent.CATEGORY_LAUNCHER);
        pm.addIntentFilterForActivity(component,filter);
        app.directAvailable=true;
        app.systemSettings();
        idle();
        assertEquals(1,app.requests.size());
        assertAppInfo(app.requests.get(0));
        click("Open");
        assertEquals(2,app.requests.size());
        Intent opened=app.requests.get(1);
        assertEquals(component,opened.getComponent());
        assertEquals(Intent.ACTION_MAIN,opened.getAction());
        assertTrue(opened.hasCategory(Intent.CATEGORY_LAUNCHER));
    }

    @Test public void blockedAppInfoOnlyUsesQuestPerAppPageAfterExplicitRetry(){
        app.systemSettings();
        idle();
        assertEquals(1,app.requests.size());
        assertAppInfo(app.requests.get(0));
        click("App info");
        assertEquals(3,app.requests.size());
        assertAppInfo(app.requests.get(1));
        assertQuest(app.requests.get(2),"/applications?package="+PACKAGE);
    }

    @Test public void blockedOpenNeverSilentlySwitchesToGeneralQuestSettings(){
        app.systemSettings();
        idle();
        click("Open");
        assertTrue(app.requests.size()>1);
        for(Intent request:app.requests){
            assertFalse(Intent.ACTION_VIEW.equals(request.getAction()));
            assertEquals(PACKAGE,request.getComponent()==null?
                request.getPackage():request.getComponent().getPackageName());
        }
        int before=app.requests.size();
        click("Quest settings");
        assertEquals(before+1,app.requests.size());
        assertQuest(app.requests.get(before),null);
    }
}
