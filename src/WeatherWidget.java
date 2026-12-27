package io.github.n0valid.simpl3vr;

import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.text.InputFilter;
import android.text.InputType;
import android.view.Gravity;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.Locale;
import org.json.JSONArray;
import org.json.JSONObject;

/** City weather only. Never requests or reads the headset's location. */
final class WeatherWidget extends LinearLayout {
    static final long CACHE_MS=30*60*1000L;
    private static final String PROVIDER="https://open-meteo.com/";
    private static final String GEOCODER="https://geocoding-api.open-meteo.com/v1/search?count=5&language=en&format=json&name=";
    private static final String FORECAST="https://api.open-meteo.com/v1/forecast?current=temperature_2m,weather_code,is_day";
    private final Main host;
    private final SharedPreferences prefs;
    private final TextView value,source;
    private final Runnable autoRefresh=this::refreshIfNeeded;
    private boolean loading,failed,visible;
    private int request;

    WeatherWidget(Main host){
        super(host);
        this.host=host;
        prefs=host.getSharedPreferences("weather",0);
        setOrientation(HORIZONTAL);
        setGravity(Gravity.CENTER_VERTICAL);
        value=host.label("",14,host.ACCENT);
        value.setSingleLine();
        value.setMinWidth(host.dp(63));
        value.setPadding(0,0,host.dp(5),0);
        value.setOnClickListener(v->{if(city().isEmpty())chooseCity();else details();});
        addView(value,-2,host.dp(30));
        source=host.label("Open-Meteo ↗",11,host.DIM);
        source.setSingleLine();
        source.setOnClickListener(v->host.browse(PROVIDER));
        addView(source,-2,host.dp(30));
        showReading();
    }
    private String city(){return prefs.getString("city","");}
    private boolean useF(){return prefs.getBoolean("fahrenheit","US".equals(Locale.getDefault().getCountry()));}
    private long age(){return System.currentTimeMillis()-prefs.getLong("fetched",0);}
    private boolean hasReading(){return prefs.contains("c") && age()>=0 && age()<8*CACHE_MS;}
    static String temperature(float c,boolean f){
        return Math.round(f?c*1.8f+32f:c)+(f?"°F":"°C");
    }
    static String condition(int code,boolean day){
        if(code==0)return day?"☀ Clear":"☾ Clear";
        if(code==1||code==2)return "☁ Partly cloudy";
        if(code==3)return "☁ Overcast";
        if(code==45||code==48)return "≋ Fog";
        if(code>=51&&code<=57)return "☂ Drizzle";
        if(code>=61&&code<=67||code>=80&&code<=82)return "☂ Rain";
        if(code>=71&&code<=77||code==85||code==86)return "❄ Snow";
        if(code>=95&&code<=99)return "ϟ Thunderstorms";
        return "• Weather";
    }
    private String conditions(){return condition(prefs.getInt("code",-1),prefs.getBoolean("day",true));}
    private String degrees(){return temperature(prefs.getFloat("c",0),useF());}
    private void showReading(){
        source.setVisibility(hasReading()?VISIBLE:GONE);
        String label;
        if(city().isEmpty())label="☁  Set weather";
        else if(hasReading())label=conditions().substring(0,1)+"  "+degrees()+(age()>=CACHE_MS?" *":"");
        else label=loading?"☁  Updating…":"☁  Weather";
        value.setText(label);
        value.setContentDescription(hasReading()?city()+", "+conditions()+", "+degrees()+". Weather options":label);
    }
    @Override public void onVisibilityAggregated(boolean shown){
        super.onVisibilityAggregated(shown);
        visible=shown;
        removeCallbacks(autoRefresh);
        if(shown)refreshIfNeeded();
    }
    @Override protected void onDetachedFromWindow(){
        visible=false;
        removeCallbacks(autoRefresh);
        request++;
        loading=false;
        super.onDetachedFromWindow();
    }
    void refreshIfNeeded(){
        removeCallbacks(autoRefresh);
        if(!visible||loading||city().isEmpty())return;
        if(!hasReading()||age()>=CACHE_MS)refresh();
        else postDelayed(autoRefresh,Math.max(1000L,CACHE_MS-age()));
    }
    private static JSONObject fetch(String url) throws Exception {
        HttpURLConnection conn=(HttpURLConnection)new URL(url).openConnection();
        try{
            conn.setConnectTimeout(7000);conn.setReadTimeout(8000);
            conn.setInstanceFollowRedirects(false);
            conn.setRequestProperty("User-Agent","SIMPL3-VR");
            if(conn.getResponseCode()!=200)throw new IOException("Weather unavailable");
            try(BufferedReader reader=new BufferedReader(new InputStreamReader(conn.getInputStream(),"UTF-8"))){
                StringBuilder out=new StringBuilder();
                char[] buf=new char[2048];
                int n;
                while((n=reader.read(buf))!=-1){
                    if(out.length()+n>65536)throw new IOException("Response too long");
                    out.append(buf,0,n);
                }
                return new JSONObject(out.toString());
            }
        }finally{conn.disconnect();}
    }
    private boolean active(){return isAttachedToWindow()&&!host.isFinishing()&&!host.isDestroyed();}
    private void refresh(){
        if(loading||city().isEmpty())return;
        removeCallbacks(autoRefresh);
        loading=true;
        int token=++request;
        showReading();
        String url=FORECAST+"&latitude="+prefs.getFloat("lat",0)+"&longitude="+prefs.getFloat("lon",0);
        new Thread(()->{
            try{
                JSONObject now=fetch(url).getJSONObject("current");
                float c=(float)now.getDouble("temperature_2m");
                int code=now.getInt("weather_code");
                boolean day=now.getInt("is_day")==1;
                if(!Float.isFinite(c))throw new IOException();
                host.runOnUiThread(()->{
                    if(token!=request||!active())return;
                    prefs.edit().putFloat("c",c).putInt("code",code).putBoolean("day",day)
                        .putLong("fetched",System.currentTimeMillis()).apply();
                    finishRefresh(false);
                });
            }catch(Exception ex){
                host.runOnUiThread(()->{if(token==request&&active())finishRefresh(true);});
            }
        },"Weather current").start();
    }
    private void finishRefresh(boolean error){
        failed=error;loading=false;
        showReading();
        if(visible)postDelayed(autoRefresh,error?300000L:CACHE_MS);
    }
    private void chooseCity(){
        EditText name=new EditText(host);
        name.setHint("City name");
        name.setSingleLine();name.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        name.setFilters(new InputFilter[]{new InputFilter.LengthFilter(80)});
        name.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        AlertDialog dialog=new AlertDialog.Builder(host).setTitle("Choose weather city")
            .setMessage("Open-Meteo looks up your city and its weather using GeoNames. No GPS required.")
            .setView(name).setNegativeButton("Cancel",null).setPositiveButton("Search",null).show();
        TextView search=dialog.getButton(AlertDialog.BUTTON_POSITIVE);
        name.setOnEditorActionListener((v,i,e)->{if(search.isEnabled())search.performClick();return true;});
        search.setOnClickListener(v->{
            String query=name.getText().toString().trim();
            if(query.length()<2){name.setError("Enter at least two letters");return;}
            search.setEnabled(false);search.setText("Searching…");name.setEnabled(false);
            new Thread(()->{
                try{
                    JSONArray places=fetch(GEOCODER+URLEncoder.encode(query,"UTF-8")).optJSONArray("results");
                    host.runOnUiThread(()->{
                        if(!dialog.isShowing()||!active())return;
                        if(places==null||places.length()==0){
                            name.setEnabled(true);name.setError("No cities found. Try another spelling.");
                            search.setEnabled(true);search.setText("Search");return;
                        }
                        dialog.dismiss();showPlaces(places);
                    });
                }catch(Exception ex){
                    host.runOnUiThread(()->{
                        if(!dialog.isShowing()||!active())return;
                        search.setEnabled(true);search.setText("Retry");name.setEnabled(true);
                        name.setError("Can't reach Open-Meteo. Try again.");
                    });
                }
            },"Weather cities").start();
        });
    }
    private void showPlaces(JSONArray places){
        String[] labels=new String[places.length()];
        for(int i=0;i<labels.length;i++){
            JSONObject p=places.optJSONObject(i);
            if(p==null){host.toast("City lookup failed.");return;}
            String region=p.optString("admin1","");
            labels[i]=p.optString("name")+(region.isEmpty()?"":", "+region)+", "+p.optString("country");
        }
        new AlertDialog.Builder(host).setTitle("Select city").setItems(labels,(d,i)->{
            JSONObject p=places.optJSONObject(i);
            float lat=(float)p.optDouble("latitude"),lon=(float)p.optDouble("longitude");
            if(!(Math.abs(lat)<=90&&Math.abs(lon)<=180)){host.toast("No city coordinates available.");return;}
            request++;loading=false;failed=false;
            prefs.edit().clear().putBoolean("fahrenheit",useF()).putString("city",labels[i])
                .putFloat("lat",lat).putFloat("lon",lon).apply();
            refresh();
        }).setNegativeButton("Cancel",null).show();
    }
    private void details(){
        String summary=hasReading()?degrees()+"  "+conditions()+"\nUpdated "+android.text.format.DateUtils
            .getRelativeTimeSpanString(prefs.getLong("fetched",0),System.currentTimeMillis(),60000L):"";
        if(loading)summary+="\nUpdating…";
        else if(failed)summary+="\nWeather unavailable. Tap Refresh to retry.";
        else if(hasReading()&&age()>=CACHE_MS)summary+="\n* Last saved reading";
        LinearLayout box=host.row(true);
        box.setPadding(host.dp(16),host.dp(6),host.dp(16),host.dp(4));
        host.add(box,host.label(summary.trim(),16,host.WHITE),-1,-2,0);
        android.widget.ScrollView scroller=new android.widget.ScrollView(host);
        scroller.addView(box);
        AlertDialog dialog=new AlertDialog.Builder(host).setTitle(city()).setView(scroller)
            .setNegativeButton("Done",null).setPositiveButton("Refresh",(d,i)->refresh()).create();
        host.add(box,host.button(useF()?"Switch to °C":"Switch to °F",false,()->{
            prefs.edit().putBoolean("fahrenheit",!useF()).apply();showReading();dialog.dismiss();
        }),-1,46,0);
        host.add(box,host.button("Change city",false,()->{dialog.dismiss();chooseCity();}),-1,46,0);
        host.add(box,host.button("Remove city",false,()->{
            request++;loading=false;failed=false;removeCallbacks(autoRefresh);
            prefs.edit().clear().apply();showReading();dialog.dismiss();
        }),-1,46,0);
        TextView credit=host.label("Open-Meteo · GeoNames · CC BY 4.0 ↗",13,host.DIM);
        credit.setOnClickListener(v->{dialog.dismiss();host.browse("https://creativecommons.org/licenses/by/4.0/");});
        host.add(box,credit,-1,42,0);
        dialog.show();
    }
}
