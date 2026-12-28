package io.github.n0valid.simpl3vr;

import android.content.*;
import android.os.Looper;
import android.view.*;
import android.widget.TextView;
import java.util.ArrayList;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowPackageManager;
import static org.junit.Assert.*;
import static io.github.n0valid.simpl3vr.LauncherTest.find;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=34, qualifiers="w960dp-h600dp-land")
public class RustDeskTest {
    static final String PACKAGE="com.carriez.flutter_hbb";

    public static class Fixture extends Main {
        final ArrayList<Intent> attempts=new ArrayList<>();
        final ArrayList<String> pages=new ArrayList<>();
        boolean blocked,unsupportedLink;
        Updates download;
        @Override void receive(Updates release){download=release;}
        @Override void refresh(){}
        @Override void browse(String url){pages.add(url);}
        @Override public void startActivity(Intent intent){
            attempts.add(new Intent(intent));
            if(blocked)throw new SecurityException("Activity blocked by device");
            if(unsupportedLink&&Intent.ACTION_VIEW.equals(intent.getAction()))
                throw new ActivityNotFoundException("No deep link handler");
        }
    }
    ActivityController<Fixture> control;
    Fixture app;

    @Before public void setup(){
        RuntimeEnvironment.getApplication().getSharedPreferences("library",0).edit().clear()
            .putBoolean("updates",false).putBoolean("intro",false).putBoolean("still",true).commit();
        control=Robolectric.buildActivity(Fixture.class).setup();
        app=control.get();
    }
    @After public void teardown(){control.pause().stop().destroy();}

    ComponentName install(String pkg){
        ComponentName component=new ComponentName(pkg,pkg+".TestLauncher");
        ShadowPackageManager pm=Shadows.shadowOf(app.getPackageManager());
        pm.addActivityIfNotPresent(component).exported=true;
        IntentFilter filter=new IntentFilter(Intent.ACTION_MAIN);
        filter.addCategory(Intent.CATEGORY_LAUNCHER);
        pm.addIntentFilterForActivity(component,filter);
        return component;
    }
    void click(View root,String caption){
        TextView button=find(root,caption);
        assertNotNull(caption,button);
        assertTrue(caption,button.isShown());
        assertTrue(caption,button.performClick());
        Shadows.shadowOf(Looper.getMainLooper()).idle();
    }
    RustDeskPanel openPanel(){
        assertNotNull(find(app.root,"Browser"));
        click(app.root,"•••");
        click(app.tools,"RustDesk");
        assertNull(app.tools);
        assertTrue(app.page instanceof RustDeskPanel);
        assertTrue(app.page.isShown());
        assertFalse(app.root.isShown());
        return (RustDeskPanel)app.page;
    }
    boolean hasBackdrop(View v){
        if(v instanceof SignalBackdrop)return true;
        if(v instanceof ViewGroup){
            ViewGroup group=(ViewGroup)v;
            for(int i=0;i<group.getChildCount();i++)
                if(hasBackdrop(group.getChildAt(i)))return true;
        }
        return false;
    }
    @Test public void homeShortcutShowsBackdropAndBothBackControlsRestoreLibrary(){
        RustDeskPanel panel=openPanel();
        assertTrue(hasBackdrop(panel));
        click(panel,"‹  Back");
        assertNull(app.page);
        assertTrue(app.root.isShown());
        openPanel();
        app.onBackPressed();
        assertNull(app.page);
        assertTrue(app.root.isShown());
        assertTrue(app.pages.isEmpty());
        assertTrue(app.attempts.isEmpty());
    }
    @Test public void installedAppOpensItsOwnLauncherWithoutConnectionData(){
        install("org.example.other");
        ComponentName target=install(PACKAGE);
        RustDeskPanel panel=openPanel();
        assertTrue(app.attempts.isEmpty());
        click(panel,"Open RustDesk");
        assertEquals(1,app.attempts.size());
        Intent request=app.attempts.get(0);
        assertEquals(target,request.getComponent());
        assertEquals(Intent.ACTION_MAIN,request.getAction());
        assertTrue(request.hasCategory(Intent.CATEGORY_LAUNCHER));
        assertTrue((request.getFlags()&Intent.FLAG_ACTIVITY_NEW_TASK)!=0);
        assertNull(request.getData());
        assertNull(request.getExtras());
        assertTrue(app.pages.isEmpty());
    }
    @Test public void missingAppDownloadsVerifiedArm64DirectlyOnOneTap(){
        install("org.example.other");
        RustDeskPanel panel=openPanel();
        assertTrue(app.attempts.isEmpty());
        assertTrue(app.pages.isEmpty());
        assertNull(app.download);
        click(panel,"Download RustDesk");
        assertSame(Updates.RUSTDESK,app.download);
        assertTrue(app.download.url.equals("https://github.com/rustdesk/rustdesk/releases/download/"+app.download.tag+"/"+app.download.name));
        assertTrue(app.download.name.endsWith("-aarch64-signed.apk"));
        assertTrue(app.download.digest.matches("[0-9a-f]{64}"));
        assertTrue(app.pages.isEmpty());
        assertTrue(app.attempts.isEmpty());
        app.onBackPressed();
        ComponentName installed=install(PACKAGE);
        click(openPanel(),"Open RustDesk");
        assertEquals(1,app.attempts.size());
        assertEquals(installed,app.attempts.get(0).getComponent());
        assertTrue(app.pages.isEmpty());
    }
    @Test public void connectRemembersOnlyIdUntilForgotten(){
        install(PACKAGE);
        RustDeskPanel panel=openPanel();
        panel.computerId.setText(" 123 456 789 ");
        assertTrue(app.attempts.isEmpty());
        click(panel,"Connect");
        assertEquals(1,app.attempts.size());
        Intent request=app.attempts.get(0);
        assertEquals(Intent.ACTION_VIEW,request.getAction());
        assertEquals(PACKAGE,request.getPackage());
        assertEquals("rustdesk://connection/new/123456789?request-approval=true",request.getDataString());
        assertNull(request.getExtras());
        assertNull(request.getClipData());
        assertTrue(app.pages.isEmpty());
        assertEquals(0,request.getFlags()&Intent.FLAG_ACTIVITY_NEW_TASK);
        app.onBackPressed();
        RustDeskPanel reopened=openPanel();
        assertEquals("123456789",reopened.computerId.getText().toString());
        click(reopened,"Connect");
        assertEquals(request.getData(),app.attempts.get(1).getData());
        click(reopened,"Forget ID");
        app.onBackPressed();
        assertEquals("",openPanel().computerId.getText().toString());
    }
    @Test public void invalidOrEmptyTargetStaysLocal(){
        install(PACKAGE);
        RustDeskPanel panel=openPanel();
        for(String entry:new String[]{"","   ","123a456789","123-456789","123456789?test=1","123456789/other"}){
            panel.computerId.setText(entry);
            TextView connect=find(panel,"Connect");
            assertNotNull(connect);
            if(connect.isEnabled())click(panel,"Connect");
            assertTrue(entry,app.attempts.isEmpty());
            assertSame(panel,app.page);
        }
        assertTrue(app.pages.isEmpty());
    }
    @Test public void unsupportedLinkNeverSilentlyOpensAnEmptyClient(){
        install(PACKAGE);
        app.unsupportedLink=true;
        RustDeskPanel panel=openPanel();
        panel.computerId.setText("123456789");
        click(panel,"Connect");
        assertEquals(1,app.attempts.size());
        assertEquals(Intent.ACTION_VIEW,app.attempts.get(0).getAction());
        assertFalse(app.prefs.contains(RustDeskPanel.SAVED));
        assertNotNull(app.notice);
        assertTrue(app.pages.isEmpty());
    }
    @Test public void blockedAppShowsNoticeWithoutRedirectingToDownload(){
        ComponentName target=install(PACKAGE);
        app.blocked=true;
        click(openPanel(),"Open RustDesk");
        assertEquals(1,app.attempts.size());
        assertEquals(target,app.attempts.get(0).getComponent());
        assertNotNull(app.notice);
        assertTrue(app.notice.isShown());
        assertTrue(app.pages.isEmpty());
    }
}
