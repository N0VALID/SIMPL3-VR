package io.github.n0valid.simpl3vr;

import android.content.*;
import android.graphics.Rect;
import android.graphics.drawable.ColorDrawable;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.util.ArrayList;
import java.util.concurrent.TimeUnit;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.Config;
import org.robolectric.android.controller.ActivityController;
import static org.junit.Assert.*;
import static io.github.n0valid.simpl3vr.LauncherTest.find;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=34, qualifiers="w960dp-h600dp-land")
public class LauncherInteractionsTest {
    static final Updates NEXT=new Updates("v0.8.1","SIMPL3-VR-v0.8.1.apk","","",31000000);
    public static class Fixture extends Main {
        final ArrayList<Intent> requests=new ArrayList<>();
        int checks;
        Updates received;
        boolean available;
        @Override void refresh(){}
        @Override void fetchUpdate(){checks++;finishCheck(NEXT,false);}
        @Override void receive(Updates release){received=release;}
        @Override boolean external(Intent i){requests.add(i);return available;}
    }
    Fixture app;
    ActivityController<Fixture> control;

    void start(boolean updates){
        RuntimeEnvironment.getApplication().getSharedPreferences("library",0).edit().clear()
            .putBoolean("updates",updates).putBoolean("intro",false).putBoolean("still",true).commit();
        control=Robolectric.buildActivity(Fixture.class).setup();
        app=control.get();
        Main.Entry game=app.new Entry();
        game.name=game.original="Sample game";game.id="example.sample";game.game=true;
        game.icon=new ColorDrawable(0xffaabbcc);
        game.intent=new Intent(Intent.ACTION_MAIN).addCategory(Main.VR)
            .setClassName(game.id,"example.sample.Game")
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
        app.library.add(game);
        layout(960);
        app.select(0);
        layout(960);
    }
    void layout(int width){
        int w=app.dp(width),h=app.dp(600);
        app.stage.measure(View.MeasureSpec.makeMeasureSpec(w,View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h,View.MeasureSpec.EXACTLY));
        app.stage.layout(0,0,w,h);
    }
    @After public void stop(){if(control!=null)control.pause().stop().destroy();}
    Rect location(View v){
        Rect r=new Rect(0,0,v.getWidth(),v.getHeight());
        app.stage.offsetDescendantRectToMyCoords(v,r);
        return r;
    }
    void tap(Rect r){
        long now=SystemClock.uptimeMillis();
        for(int i=0;i<2;i++){
            MotionEvent e=MotionEvent.obtain(now,now+i,i,r.centerX(),r.centerY(),0);
            assertTrue(app.stage.dispatchTouchEvent(e));e.recycle();
        }
        Shadows.shadowOf(Looper.getMainLooper()).idle();
    }
    @Test public void browserBlocksTheSameTapThatOpensACardOnTheHomeScreen(){
        start(false);
        View card=((ViewGroup)app.body.getChildAt(0)).getChildAt(0);
        Rect target=location(card);
        assertTrue(target.width()>0);
        app.browse(null);
        layout(960);
        assertTrue(location(app.browser.start).contains(target.centerX(),target.centerY()));
        assertFalse(app.root.isShown());
        tap(target);
        assertNull(app.page);
        assertEquals(0,app.library.get(0).last());
        app.closeBrowser();layout(960);
        tap(target);
        assertNotNull(app.page);
        assertTrue(app.page.isShown());
        ScrollView details=app.page;
        app.browse("https://example.org/");
        layout(960);
        assertFalse(details.isShown());
        app.launch(app.library.get(0));
        assertEquals(0,app.library.get(0).last());
        app.closeBrowser();
        assertTrue(details.isShown());
        assertFalse(app.root.isShown());
    }
    @Test public void automaticPopupRequiresNoManualCheckAndOnlyDownloadsOnRequest(){
        start(true);
        assertEquals(1,app.checks);
        assertNotNull(find(app.stage,"New update available"));
        assertNull(app.received);
        tap(location(((ViewGroup)app.body.getChildAt(0)).getChildAt(0)));
        assertNull(app.page);
        find(app.updateDialog,"Later").performClick();
        assertNull(app.updateDialog);
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(15,TimeUnit.MINUTES);
        assertEquals(2,app.checks);
        assertNull(app.updateDialog);
        control.pause().stop().restart().start().resume();
        assertNotNull(app.updateDialog);
        find(app.updateDialog,"Download").performClick();
        assertSame(NEXT,app.received);
        assertNull(app.updateDialog);
    }
    @Test public void popupWaitsUnderIntroAndRemainsWhenIntroEnds(){
        start(false);
        Intro intro=new Intro(app.stage);
        app.stage.addView(intro);
        app.prefs.edit().putBoolean("updates",true).apply();
        app.check(false);
        assertTrue(app.stage.indexOfChild(intro)>app.stage.indexOfChild(app.updateDialog));
        app.stage.removeView(intro);
        assertTrue(app.updateDialog.isShown());
        assertNotNull(find(app.updateDialog,"Download"));
    }
    @Test public void popupStacksOverBrowserAndBackDismissesOnlyPopup(){
        start(false);
        assertEquals(0,app.checks);
        app.browse(null);
        Browser active=app.browser;
        app.prefs.edit().putBoolean("updates",true).apply();
        app.check(false);
        assertNotNull(app.updateDialog);
        assertTrue(app.stage.indexOfChild(app.updateDialog)>app.stage.indexOfChild(app.windows));
        app.onBackPressed();
        assertNull(app.updateDialog);assertSame(active,app.browser);
        assertFalse(app.root.isShown());
    }
    @org.robolectric.annotation.GraphicsMode(org.robolectric.annotation.GraphicsMode.Mode.NATIVE)
    @Test public void longNoticeFitsNarrowWindowAndCanBeDismissed(){
        start(false);
        String msg="The headset could not open this application. Check your connection and available storage before trying again.";
        app.toast(msg);layout(320);
        TextView note=app.notice;
        Rect r=location(note);
        assertEquals(msg,note.getText().toString());
        assertTrue(r.left>=app.dp(16)&&r.right<=app.dp(304)&&r.bottom<app.dp(600));
        assertTrue(note.getLineCount()>1);
        assertEquals(msg.length(),note.getLayout().getLineEnd(note.getLineCount()-1));
        assertEquals(0,note.getLayout().getEllipsisCount(note.getLineCount()-1));
        assertTrue(note.getHeight()>=note.getLayout().getHeight()+note.getPaddingTop()+note.getPaddingBottom());
        app.toast("Saved");
        assertNull(note.getParent());
        app.notice.performClick();
        assertNull(app.notice);
    }
    @Test public void returnSwitchStacksCompatibleGamesAndKeepsOriginalIntent(){
        start(false);
        Main.Entry game=app.library.get(0);
        app.settings();
        Switch toggle=(Switch)find(app.page,"Return to SIMPL3 after closing a game");
        assertFalse(toggle.isChecked());
        toggle.performClick();
        assertTrue(app.prefs.getBoolean("returnHome",false));
        app.select(1);app.details(game);app.launch(game);
        Intent stacked=Shadows.shadowOf(app).getNextStartedActivity();
        assertEquals(0,stacked.getFlags()&(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED));
        assertEquals(game.intent.getComponent(),stacked.getComponent());
        assertEquals(0,app.section);assertNull(app.page);
        app.settings();((Switch)find(app.page,"Return to SIMPL3 after closing a game")).performClick();
        app.details(game);app.launch(game);
        Intent normal=Shadows.shadowOf(app).getNextStartedActivity();
        assertTrue((normal.getFlags()&Intent.FLAG_ACTIVITY_NEW_TASK)!=0);
        assertNotNull(app.page);
    }
    @Test public void searchCanBeClearedWithoutChangingTheSelectedSection(){
        start(false);
        app.select(1);
        View clear=find(app.root,"×");
        assertFalse(clear.isShown());
        app.search.setText("Unmatched");
        layout(960);
        assertTrue(clear.isShown());
        assertEquals("Clear search",clear.getContentDescription());
        assertNull(find(app.body,"Sample game"));
        tap(location(clear));
        assertFalse(clear.isShown());
        assertEquals(1,app.section);
        assertNotNull(find(app.body,"Sample game"));
    }
    @Test public void toolsReflowAndScrollOnNarrowPanels(){
        start(false);
        layout(420);
        app.menu();
        layout(420);
        TextView first=find(app.tools,"RustDesk"),second=find(app.tools,"Download Storage");
        assertTrue(location(second).top>=location(first).bottom);
        assertTrue(location(second).right<app.dp(420));
        assertTrue(((ScrollView)app.tools.getChildAt(0)).canScrollVertically(1));
        app.onBackPressed();
        assertNull(app.tools);
    }
    @Test public void outsideTapAndBackOnlyDismissTools(){
        start(false);
        Rect card=location(((ViewGroup)app.body.getChildAt(0)).getChildAt(0));
        View dots=find(app.root,"•••");
        tap(location(dots));layout(960);
        assertNotNull(find(app.tools,"RustDesk"));
        assertNull(find(app.tools,"Browser"));
        assertEquals(ViewGroup.FOCUS_BLOCK_DESCENDANTS,app.workspace.getDescendantFocusability());
        tap(card);
        assertNull(app.tools);
        assertNull(app.page);
        assertEquals(0,app.library.get(0).last());
        dots.performClick();
        app.onBackPressed();
        assertNull(app.tools);
        assertTrue(app.root.isShown());
        assertNotEquals(ViewGroup.FOCUS_BLOCK_DESCENDANTS,app.workspace.getDescendantFocusability());
        tap(card);
        assertNotNull(app.page);
    }
    @Test public void updateReplacesToolsAndReturnsFocusToTheLibrary(){
        start(false);
        app.menu();
        app.check(true);
        assertNull(app.tools);
        assertNotNull(app.updateDialog);
        app.onBackPressed();
        assertNull(app.updateDialog);
        assertNotEquals(ViewGroup.FOCUS_BLOCK_DESCENDANTS,app.workspace.getDescendantFocusability());
        find(app.root,"Browser").performClick();
        assertNotNull(app.browser);
        app.menu();
        assertNull(app.tools);
    }
    @Test public void androidSettingsNeverSilentlyFallsThroughToQuest(){
        start(false);
        app.systemSettings();
        assertFalse(app.requests.isEmpty());
        for(Intent i:app.requests)assertEquals(Main.ANDROID_SETTINGS,i.getPackage());
        assertNotNull(find(app.page,"Open"));
        app.available=true;
        find(app.page,"Quest settings").performClick();
        Shadows.shadowOf(Looper.getMainLooper()).idle();
        assertEquals("systemux://settings",app.requests.get(app.requests.size()-1).getDataString());
    }
    @Test public void settingsCardOffersAppInfoAndPreservesItsRealLauncherComponent(){
        start(false);
        app.available=true;
        Main.Entry settings=app.library.get(0);
        settings.id=Main.ANDROID_SETTINGS;
        settings.intent=new Intent(Intent.ACTION_MAIN).setClassName(settings.id,"com.android.settings.Settings");
        app.launch(settings);
        assertEquals(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,app.requests.get(0).getAction());
        assertEquals("package:"+settings.id,app.requests.get(0).getDataString());
        assertTrue(find(app.page,"Open").performClick());
        assertEquals(settings.intent.getComponent(),app.requests.get(1).getComponent());
    }
}
