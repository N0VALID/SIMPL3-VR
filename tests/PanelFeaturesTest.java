package io.github.n0valid.simpl3vr;

import android.content.*;
import android.content.pm.ActivityInfo;
import android.os.Looper;
import android.view.*;
import android.widget.*;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import static io.github.n0valid.simpl3vr.LauncherTest.find;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=34,qualifiers="w960dp-h600dp-land")
public class PanelFeaturesTest {
    ActivityController<LauncherTest.Fixture> control;
    Main app;
    @Before public void setup(){
        RuntimeEnvironment.getApplication().getSharedPreferences("library",0).edit().clear()
            .putBoolean("updates",false).putBoolean("still",true).putBoolean("intro",false).commit();
        control=Robolectric.buildActivity(LauncherTest.Fixture.class).setup();
        app=control.get();
    }
    @After public void stop(){control.pause().stop().destroy();}
    @Test public void newWindowUsesAPrivateSeparateTaskAndKeepsExistingPage() throws Exception{
        app.browse("https://example.org/start");
        Browser source=app.browser;
        find(source,"New window").performClick();
        Intent i=Shadows.shadowOf(app).getNextStartedActivity();
        assertEquals(new ComponentName(app,BrowserWindow.class),i.getComponent());
        int flags=Intent.FLAG_ACTIVITY_MULTIPLE_TASK|Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_NEW_DOCUMENT;
        assertEquals(flags,flags&i.getFlags());
        ActivityInfo activity=app.getPackageManager().getActivityInfo(i.getComponent(),0);
        assertFalse(activity.exported);
        assertEquals("https://example.org/start",source.web.getUrl());
        ActivityController<BrowserWindow> window=Robolectric.buildActivity(BrowserWindow.class,i).setup();
        BrowserWindow other=window.get();
        assertNotNull(other.browser);
        assertFalse(other.root.isShown());
        other.browser.open("https://example.com/");
        other.browser.star.performClick();
        Shadows.shadowOf(Looper.getMainLooper()).idle();
        assertTrue(source.saved.containsKey("https://example.com/"));
        other.closeBrowser();
        assertTrue(other.isFinishing());
        assertSame(source,app.browser);
        window.pause().stop().destroy();
    }
    @Test public void splitMaintainsSeparateTabsFavoritesAndClose(){
        app.browse("https://example.org/");
        Browser first=app.browser;
        first.newTab("https://example.org/2");
        assertTrue(find(first,"New window").performLongClick());
        Browser second=app.windows.second;
        assertNotNull(second);
        assertEquals(1,second.tabs.size());
        assertEquals(2,first.tabs.size());
        assertSame(second,app.browser);
        second.open("https://example.com/");
        second.star.performClick();
        Shadows.shadowOf(Looper.getMainLooper()).idle();
        assertTrue(first.saved.containsKey("https://example.com/"));
        assertEquals("https://example.org/2",first.web.getUrl());
        app.windows.resize(.55f);
        assertTrue(app.windows.ratio>=.5);
        app.windows.close(first);
        assertEquals("https://example.com/",app.browser.web.getUrl());
        assertNull(app.windows.second);
        assertTrue(first.tabs.isEmpty());
        assertFalse(app.root.isShown());
        find(second,"Close").performClick();
        assertNull(app.browser);assertNull(app.windows);
        assertTrue(app.root.isShown());
    }
    @Test public void browserReflowPreservesFocusedWindowOnBack(){
        app.browse(null);
        Browser first=app.browser;
        app.windows.open(null,true);
        Browser second=app.windows.second;
        app.windows.focus(first);
        app.onBackPressed();
        assertSame(second,app.windows.first);
        assertTrue(first.closed);
        assertFalse(second.closed);
        app.onBackPressed();
        assertTrue(app.root.isShown());
    }
    @Test public void notificationsRetainRecentMessagesEvenWhenQuiet(){
        app.notifyUser("Downloads","File saved");
        app.notifyUser("Downloads","File saved");
        assertEquals(1,app.notifications.unread());
        app.notice.performClick();
        app.notifications.performClick();
        assertNotNull(find(app.page,"File saved"));
        assertEquals(0,app.notifications.unread());
        find(app.page,"Mute banners").performClick();
        app.closePage();
        app.toast("Second message");
        assertNull(app.notice);
        assertEquals(1,app.notifications.unread());
        for(int i=0;i<33;i++)app.notifications.record("Browser","Event "+i);
        assertEquals(30,app.notifications.history().length());
        app.notifications.performClick();
        assertNotNull(find(app.page,"Event 32"));
        assertNull(find(app.page,"Event 0"));
        find(app.page,"Clear all").performClick();
        assertEquals(0,app.notifications.history().length());
        assertEquals(0,app.notifications.unread());
    }
    @Test public void quickControlsAndBellUseSameQuietSetting(){
        QuestControls.show(app);
        for(String label:new String[]{"Wi-Fi","Bluetooth","Microphone","VR","Window manager","Travel mode",
            "Cast","Do not disturb","Boundary","Battery saver","Virtual display","Link","Accessibility"})
            assertNotNull(label,find(app.page,label));
        assertNull(find(app.page,"Camera"));
        View tile=(View)find(app.page,"Do not disturb").getParent().getParent();
        tile.performClick();
        assertTrue(app.notifications.quiet());
        app.closePage();
        app.notifications.performClick();
        find(app.page,"Show banners").performClick();
        assertFalse(app.notifications.quiet());
    }
    @Test public void rustDeskDownloadRedirectStaysInUpstreamRepo(){
        String asset="https://release-assets.githubusercontent.com/github-production-release-asset/299354207/5eff5c9b-826c-4241-a5be-c459635d8732?temporary=1";
        assertTrue(Updates.assetHost(asset,true));
        assertFalse(Updates.assetHost(asset));
        assertFalse(Updates.assetHost(asset.replace("299354207","1513323440"),true));
        assertFalse(Updates.assetHost(asset.replace("https:","http:"),true));
    }
}
