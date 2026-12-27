package io.github.n0valid.simpl3vr;

import android.view.View;
import android.view.ViewGroup;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.Config;
import org.robolectric.android.controller.ActivityController;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=34, qualifiers="w960dp-h600dp-land")
public class BrowserTabsTest {
    private ActivityController<LauncherTest.Fixture> control;
    private Browser browser;
    private static final String FIRST="https://example.org/one";
    private static final String SECOND="https://example.org/two";

    @Before public void open(){
        RuntimeEnvironment.getApplication().getSharedPreferences("library",0)
            .edit().clear().putBoolean("updates",false).putBoolean("intro",false)
            .putBoolean("still",true).commit();
        control=Robolectric.buildActivity(LauncherTest.Fixture.class).setup();
        control.get().browse(FIRST);
        browser=control.get().browser;
    }
    @After public void close(){control.pause().stop().destroy();}

    @Test public void switchingTabsKeepsPagesAndFavorites(){
        Browser.Tab first=browser.active;
        browser.star.performClick();
        LauncherTest.find(browser,"+").performClick();
        assertTrue(browser.homeVisible());
        assertEquals(View.GONE,first.view.getVisibility());
        browser.open(SECOND);
        Browser.Tab second=browser.active;
        assertNotSame(first.view,second.view);
        assertEquals(2,browser.tabs.size());
        assertEquals("☆",browser.star.getText().toString());
        first.caption.performClick();
        assertSame(first.view,browser.web);
        assertEquals(FIRST,browser.web.getUrl());
        assertEquals(View.GONE,second.view.getVisibility());
        assertEquals("★",browser.star.getText().toString());
        second.caption.performClick();
        assertEquals(SECOND,browser.web.getUrl());
    }

    @Test public void closeAndReopenThenReleaseAllViews(){
        Browser.Tab first=browser.active;
        browser.newTab(SECOND);
        ((ViewGroup)browser.tabRow.getChildAt(0)).getChildAt(1).performClick();
        assertNull(first.view.getParent());
        assertEquals(FIRST,browser.recentlyClosed);
        assertEquals(SECOND,browser.web.getUrl());
        browser.reopen();
        assertEquals(FIRST,browser.web.getUrl());
        assertNull(browser.recentlyClosed);
        assertEquals(2,browser.tabs.size());
        browser.closeTab(browser.active,false);
        assertEquals(SECOND,browser.web.getUrl());
        browser.closeTab(browser.active,false);
        assertNull(control.get().browser);
        assertTrue(browser.tabs.isEmpty());
        assertNull(browser.recentlyClosed);
    }

    @Test public void backgroundCallbacksCannotReplaceCurrentAddress(){
        assertTrue(browser.isClickable());
        Browser.Tab first=browser.active;
        browser.newTab(SECOND);
        String before=browser.address.getText().toString();
        first.view.getWebViewClient().onPageStarted(first.view,FIRST,null);
        assertEquals(before,browser.address.getText().toString());
        browser.home();
        first.caption.performClick();
        assertFalse(browser.homeVisible());
        browser.tabs.get(1).caption.performClick();
        assertTrue(browser.homeVisible());
        browser.forward();
        assertEquals(SECOND,browser.web.getUrl());
    }
}
