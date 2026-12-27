package io.github.n0valid.simpl3vr;

import android.os.Bundle;

/** A private, independently resizable Home task with no launcher or update prompts. */
public final class BrowserWindow extends Main {
    @Override void refresh(){}
    @Override void check(boolean manual){}
    @Override protected void onSaveInstanceState(Bundle out){
        super.onSaveInstanceState(out);
        if(browser!=null&&!browser.homeVisible())out.putString("page",browser.web.getUrl());
    }
    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        String url=state==null?getIntent().getStringExtra("page"):state.getString("page");
        browse(WebAddress.allowed(url)?url:null);
        if(browser==null)finishAndRemoveTask();
    }
}
