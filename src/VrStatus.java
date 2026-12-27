package io.github.n0valid.simpl3vr;

import android.app.ActivityManager;
import android.app.ApplicationExitInfo;
import android.content.Context;
import android.content.SharedPreferences;
import java.text.DateFormat;
import java.util.Date;

/** One local startup checkpoint. No URLs, package list or account data. */
final class VrStatus {
    static SharedPreferences store(Context c){
        return c.getSharedPreferences("vr_start",Context.MODE_PRIVATE);
    }
    static void begin(Context c){
        store(c).edit().putLong("started",System.currentTimeMillis())
            .putString("stage","Opening VR").remove("error").commit();
    }
    static void step(Context c,String stage){
        store(c).edit().putString("stage",stage).commit();
    }
    static void failure(Context c,Throwable cause){
        Throwable error=cause;
        for(int i=0;i<5 && error.getCause()!=null;i++)error=error.getCause();
        StackTraceElement[] trace=error.getStackTrace();
        String detail=error.getClass().getSimpleName();
        if(trace.length>0)detail+=" at "+trace[0].getClassName()+"."+trace[0].getMethodName();
        store(c).edit().putString("error",detail).commit();
    }
    static String report(Context c){
        SharedPreferences p=store(c);
        long start=p.getLong("started",0);
        if(start==0)return "No VR launch recorded yet.";
        String text=DateFormat.getDateTimeInstance(2,3).format(new Date(start))
            +"\nLast step: "+p.getString("stage","Unknown");
        if(p.contains("error"))text+="\n"+p.getString("error","");
        try{
            ActivityManager am=c.getSystemService(ActivityManager.class);
            for(ApplicationExitInfo e:am.getHistoricalProcessExitReasons(c.getPackageName(),0,5)){
                long elapsed=e.getTimestamp()-start;
                if(elapsed<0||elapsed>60000L)continue;
                switch(e.getReason()){
                    case ApplicationExitInfo.REASON_CRASH: return text+"\nAndroid reported an app crash.";
                    case ApplicationExitInfo.REASON_CRASH_NATIVE: return text+"\nAndroid reported a native crash.";
                    case ApplicationExitInfo.REASON_ANR: return text+"\nThe app stopped responding.";
                    case ApplicationExitInfo.REASON_LOW_MEMORY: return text+"\nThe headset ran low on memory.";
                }
            }
        }catch(RuntimeException ignored){}
        return text;
    }
}
