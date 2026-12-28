package io.github.n0valid.simpl3vr;

import android.content.*;
import android.content.pm.*;
import android.graphics.drawable.ColorDrawable;
import android.view.*;
import android.widget.*;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.Config;
import org.robolectric.android.controller.ActivityController;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=34, qualifiers="w960dp-h600dp-land")
public class LauncherTest {
    public static class Fixture extends Main {
        @Override void refresh(){} // Use only the entries created by each test.
    }
    ActivityController<Fixture> control;
    Main app;

    @Before public void setup(){
        RuntimeEnvironment.getApplication().getSharedPreferences("library",0)
            .edit().clear().putBoolean("updates",false).putBoolean("intro",false)
            .putBoolean("still",true).commit();
        control=Robolectric.buildActivity(Fixture.class).setup();
        app=control.get();
    }
    @After public void teardown(){if(control!=null)control.pause().stop().destroy();}

    static TextView find(View v,String text){
        if(v instanceof TextView&&text.contentEquals(((TextView)v).getText()))return (TextView)v;
        if(v instanceof ViewGroup){
            ViewGroup g=(ViewGroup)v;
            for(int i=0;i<g.getChildCount();i++){
                TextView result=find(g.getChildAt(i),text);
                if(result!=null)return result;
            }
        }
        return null;
    }
    void entry(String name,boolean hasIcon){
        Main.Entry e=app.new Entry();
        e.name=e.original=e.id=name;
        e.intent=new Intent(Intent.ACTION_MAIN);
        if(hasIcon)e.icon=new ColorDrawable(0xff468398);
        app.library.add(e);
    }
    @Test public void metadataWithNoIconAndSystemFallbackAreUnbranded(){
        ResolveInfo info=new ResolveInfo();
        info.activityInfo=new ActivityInfo();
        info.activityInfo.applicationInfo=new ApplicationInfo(app.getApplicationInfo());
        info.activityInfo.applicationInfo.icon=0;
        info.activityInfo.applicationInfo.logo=0;
        assertNull(app.readArtwork(app.getPackageManager(),info));
        info.activityInfo.icon=android.R.drawable.sym_def_app_icon;
        assertNull(app.readArtwork(app.getPackageManager(),info));
        info.activityInfo.icon=R.mipmap.signal;
        assertNotNull(app.readArtwork(app.getPackageManager(),info));
    }
    @Test public void groupsStaySeparateAfterSortAndSearch(){
        entry("Alpha",false);entry("Zoo",true);entry("Bird",true);
        app.select(0);
        assertNotNull(find(app.body.getChildAt(0),"Bird"));
        assertNotNull(find(app.body,"Apps without logos"));
        assertNotNull(find(app.body.getChildAt(app.body.getChildCount()-1),"Alpha"));
        app.order.performClick();
        assertNotNull(find(app.body.getChildAt(0),"Zoo"));
        app.search.setText("Bird");
        assertNull(find(app.body,"Apps without logos"));
        app.search.setText("Alpha");
        assertNotNull(find(app.body,"Apps without logos"));
        app.details(app.library.get(0));
        assertNotNull(find(app.page,"Alpha"));
    }
    @Test public void browserShortcutAndFavoritesSurviveReopening(){
        TextView menu=find(app.root,"•••"),shortcut=find(app.root,"Browser");
        assertNotNull(menu);assertNotNull(shortcut);
        assertTrue(menu.getLayoutParams().width<shortcut.getLayoutParams().width);
        assertEquals("Quick tools",menu.getContentDescription());
        assertNull(find(app.root,"RustDesk"));
        ViewGroup brand=(ViewGroup)find(app.root,"SIMPL3 VR").getParent();
        ViewGroup time=(ViewGroup)brand.getChildAt(1);
        assertTrue(time.getChildAt(0) instanceof TextClock);
        assertTrue(time.getChildAt(1) instanceof BatteryWidget);
        assertTrue(brand.getChildAt(2) instanceof WeatherWidget);
        shortcut.performClick();
        Browser b=app.browser;
        assertNotNull(b);
        assertTrue(b.homeVisible());
        assertTrue(b.start.getChildAt(0) instanceof SignalBackdrop);
        assertTrue(b.start.getChildAt(1) instanceof TextClock);
        b.open("https://example.org/");
        b.star.performClick();
        assertTrue(b.saved.containsKey("https://example.org/"));
        app.closeBrowser();
        app.browse(null);
        b=app.browser;
        assertEquals(1,b.saved.size());
        b.favorites.getChildAt(0).performClick();
        assertEquals("https://example.org/",b.web.getUrl());
        b.star.performClick();
        assertTrue(b.saved.isEmpty());
        b.home();
        assertEquals(View.GONE,b.web.getVisibility());
    }
    @Test public void longPressRenamesAndRemovesPins(){
        app.browse("https://example.org/");
        Browser b=app.browser;
        b.star.performClick();
        assertTrue(b.favorites.getChildAt(0).performLongClick());
        android.app.AlertDialog edit=org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog();
        ((EditText)org.robolectric.Shadows.shadowOf(edit).getView()).setText("Pinned");
        edit.getButton(DialogInterface.BUTTON_POSITIVE).performClick();
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        assertNotNull(find(b.favorites,"Pinned"));
        b.favorites.getChildAt(0).performLongClick();
        edit=org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog();
        edit.getButton(DialogInterface.BUTTON_NEUTRAL).performClick();
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        assertTrue(b.saved.isEmpty());
    }
    @Test public void badBookmarksIgnored(){
        app.prefs.edit().putString(Browser.FAVORITES,"[[\"file:///sdcard/test\",\"bad\"],[\"https://example.org/\",\"ok\"]]").apply();
        app.browse(null);
        assertEquals(1,app.browser.saved.size());
        assertEquals("ok",app.browser.saved.get("https://example.org/"));
    }
    @Test public void vrReportIsLocalAndResetPerAttempt(){
        VrStatus.begin(app);
        VrStatus.step(app,"Opening embedded library");
        VrStatus.failure(app,new IllegalStateException("private contents"));
        String msg=VrStatus.report(app);
        assertTrue(msg.contains("Opening embedded library"));
        assertTrue(msg.contains("IllegalStateException"));
        assertFalse(msg.contains("private contents"));
        VrStatus.begin(app);
        assertFalse(VrStatus.report(app).contains("IllegalStateException"));
    }
    @Test public void vrActivityIntentAndPanelDeclaration() throws Exception {
        PackageManager pm=app.getPackageManager();
        ActivityInfo info=pm.getActivityInfo(new ComponentName(app,SpatialPanel.class),0);
        assertTrue(info.exported);
        app.toggleFull();
        Intent launched=Shadows.shadowOf(app).getNextStartedActivity();
        assertNotNull(launched);
        assertTrue(launched.hasCategory(Main.VR));
        assertEquals("io.github.n0valid.simpl3vr.Immersive",launched.getComponent().getClassName());
    }
}
