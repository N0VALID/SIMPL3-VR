package io.github.n0valid.simpl3vr;

import android.content.Intent;
import android.os.BatteryManager;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.Config;
import org.robolectric.android.controller.ActivityController;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=34, qualifiers="w960dp-h600dp-land")
public class BatteryWidgetTest {
    @Test public void levelUsesSystemScale(){
        assertEquals(67,BatteryWidget.percent(2,3));
        assertEquals(100,BatteryWidget.percent(110,100));
        assertEquals(0,BatteryWidget.percent(0,100));
        assertEquals(-1,BatteryWidget.percent(-1,100));
        assertEquals(-1,BatteryWidget.percent(30,0));
    }
    @Test public void chargingAndUnknownReadings(){
        RuntimeEnvironment.getApplication().getSharedPreferences("library",0).edit().clear()
            .putBoolean("updates",false).putBoolean("intro",false).putBoolean("still",true).commit();
        ActivityController<LauncherTest.Fixture> controller=Robolectric.buildActivity(LauncherTest.Fixture.class).setup();
        try{
            BatteryWidget meter=new BatteryWidget(controller.get());
            Intent event=new Intent(Intent.ACTION_BATTERY_CHANGED)
                .putExtra(BatteryManager.EXTRA_LEVEL,75).putExtra(BatteryManager.EXTRA_SCALE,100)
                .putExtra(BatteryManager.EXTRA_STATUS,BatteryManager.BATTERY_STATUS_CHARGING);
            meter.update(event);
            assertEquals("75%",meter.getText().toString());
            assertTrue(meter.getContentDescription().toString().contains("charging"));
            assertNotNull(meter.getCompoundDrawablesRelative()[0]);
            meter.update(event.putExtra(BatteryManager.EXTRA_STATUS,BatteryManager.BATTERY_STATUS_DISCHARGING));
            assertFalse(meter.getContentDescription().toString().contains("charging"));
            meter.update(null);
            assertEquals("—",meter.getText().toString());
        }finally{controller.pause().stop().destroy();}
    }
}
