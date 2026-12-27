package io.github.n0valid.simpl3vr;

import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.view.View;
import android.widget.TextView;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.Config;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.shadows.ShadowAlertDialog;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=34, qualifiers="w960dp-h600dp-land")
public class WeatherWidgetTest {
    @Test public void temperaturesAndConditions(){
        assertEquals("32°F",WeatherWidget.temperature(0,true));
        assertEquals("25°C",WeatherWidget.temperature(25.2f,false));
        assertEquals("-40°F",WeatherWidget.temperature(-40,true));
        assertEquals("☾ Clear",WeatherWidget.condition(0,false));
        assertEquals("☂ Rain",WeatherWidget.condition(61,true));
        assertEquals("❄ Snow",WeatherWidget.condition(71,true));
    }
    @Test public void cachedCityCanSwitchUnitsAndBeRemoved(){
        RuntimeEnvironment.getApplication().getSharedPreferences("library",0).edit().clear()
            .putBoolean("updates",false).putBoolean("intro",false).putBoolean("still",true).commit();
        SharedPreferences storage=RuntimeEnvironment.getApplication().getSharedPreferences("weather",0);
        storage.edit().clear().putString("city","Test city").putBoolean("fahrenheit",false)
            .putFloat("c",10).putInt("code",61).putLong("fetched",System.currentTimeMillis()).commit();
        ActivityController<LauncherTest.Fixture> controller=Robolectric.buildActivity(LauncherTest.Fixture.class).setup();
        try{
            WeatherWidget widget=new WeatherWidget(controller.get());
            TextView value=(TextView)widget.getChildAt(0);
            assertTrue(value.getText().toString().contains("10°C"));
            value.performClick();
            AlertDialog dialog=ShadowAlertDialog.getLatestAlertDialog();
            LauncherTest.find(Shadows.shadowOf(dialog).getView(),"Switch to °F").performClick();
            assertTrue(value.getText().toString().contains("50°F"));
            value.performClick();
            dialog=ShadowAlertDialog.getLatestAlertDialog();
            LauncherTest.find(Shadows.shadowOf(dialog).getView(),"Remove city").performClick();
            assertFalse(storage.contains("city"));
            assertTrue(value.getText().toString().contains("Set weather"));
            assertEquals(View.GONE,widget.getChildAt(1).getVisibility());
        }finally{
            controller.pause().stop().destroy();
            storage.edit().clear().commit();
        }
    }
}
