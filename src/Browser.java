package io.github.n0valid.simpl3vr;

import android.app.*;
import android.content.Context;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Environment;
import android.text.InputType;
import android.view.*;
import android.view.inputmethod.*;
import android.webkit.*;
import android.widget.*;

final class Browser extends LinearLayout {
    static final String DISCORD="https://discord.gg/2Pt29fCeEE";
    static final String RELEASES="https://github.com/N0VALID/SIMPL3-VR/releases/latest";
    final Main host;
    final WebView web;
    final EditText address;
    final String agent;
    final ProgressBar progress;
    final LinearLayout start;
    boolean prompting,closed;
    Browser(Main a){
        super(a);host=a;setOrientation(VERTICAL);setBackgroundColor(Main.BG);
        setPadding(a.dp(6),a.dp(4),a.dp(6),0);
        web=new WebView(a);
        WebSettings s=web.getSettings();agent=s.getUserAgentString();
        s.setAllowContentAccess(false);s.setAllowFileAccess(false);
        s.setAllowFileAccessFromFileURLs(false);s.setAllowUniversalAccessFromFileURLs(false);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        s.setJavaScriptEnabled(true);s.setDomStorageEnabled(true);
        s.setJavaScriptCanOpenWindowsAutomatically(false);s.setSupportMultipleWindows(false);
        s.setUseWideViewPort(true);s.setLoadWithOverviewMode(true);
        s.setBuiltInZoomControls(true);s.setDisplayZoomControls(false);
        s.setSafeBrowsingEnabled(true);
        CookieManager.getInstance().setAcceptThirdPartyCookies(web,false);
        applyMode();
        LinearLayout bar=a.row(false);
        a.add(bar,a.button("Close",false,a::closeBrowser),-2,46,0);
        a.add(bar,a.button("‹",false,this::back),46,46,0);
        a.add(bar,a.button("›",false,()->{if(web.canGoForward())web.goForward();}),46,46,0);
        address=new EditText(a);address.setSingleLine();address.setHint("Search or enter website");
        address.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_URI);
        address.setImeOptions(EditorInfo.IME_ACTION_GO);address.setSelectAllOnFocus(true);
        address.setTextSize(15);address.setTextColor(Main.WHITE);address.setHintTextColor(Main.DIM);
        address.setBackground(a.shape(Main.PANEL,12));address.setPadding(a.dp(12),0,a.dp(8),0);
        address.setOnEditorActionListener((v,id,e)->{go();return true;});
        address.setOnFocusChangeListener((v,focused)->{if(!focused)showUrl(web.getUrl());});
        a.add(bar,address,0,46,1);
        a.add(bar,a.button("Go",true,this::go),-2,46,0);
        a.add(bar,a.button("•••",false,this::menu),-2,46,0);
        addView(bar);
        progress=new ProgressBar(a,null,android.R.attr.progressBarStyleHorizontal);
        progress.setVisibility(INVISIBLE);addView(progress,-1,a.dp(3));
        start=a.row(true);
        a.add(start,a.label("SIMPL3   /   WEB",24,Main.MINT),-1,54,0);
        a.add(start,a.label("Search with DuckDuckGo or enter an HTTPS address above.",15,Main.DIM),-1,-2,0);
        a.add(start,a.button("Join our Discord",true,()->open(DISCORD)),-1,52,0);
        a.add(start,a.button("SIMPL3 VR releases",false,()->open(RELEASES)),-1,52,0);
        ScrollView landing=new ScrollView(a);landing.addView(start);
        landing.setPadding(a.dp(20),a.dp(12),a.dp(20),0);
        addView(landing,new LayoutParams(-1,0,1));
        web.setVisibility(GONE);addView(web,new LayoutParams(-1,0,1));
        web.setWebViewClient(new WebViewClient(){
            public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest request){
                boolean blocked=!WebAddress.allowed(request.getUrl().toString());
                if(blocked&&request.isForMainFrame())a.toast("Only HTTPS pages open here.");
                return blocked;
            }
            public void onPageStarted(WebView v,String url,Bitmap icon){showUrl(url);}
            public void onPageFinished(WebView v,String url){showUrl(v.getUrl());}
            public void doUpdateVisitedHistory(WebView v,String url,boolean reload){showUrl(url);}
            public boolean onRenderProcessGone(WebView v,RenderProcessGoneDetail detail){
                if(!closed){a.closeBrowser();a.toast("Browser stopped. Reopen Browser to try again.");}
                return true;
            }
        });
        web.setWebChromeClient(new WebChromeClient(){
            public void onProgressChanged(WebView view,int n){
                progress.setVisibility(n==100?INVISIBLE:VISIBLE);progress.setProgress(n);
            }
        });
        web.setDownloadListener(this::offer);
    }
    void showUrl(String value){
        if(!closed&&!address.hasFocus()){address.setText(value==null?"":value);address.setSelection(0);}
    }
    void go(){
        String target=WebAddress.resolve(address.getText().toString());
        if(target==null){host.toast("Enter a search or a valid HTTPS address.");return;}
        open(target);
    }
    void open(String url){
        if(!WebAddress.allowed(url))return;
        ((InputMethodManager)host.getSystemService(Context.INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(address.getWindowToken(),0);
        ((View)start.getParent()).setVisibility(GONE);web.setVisibility(VISIBLE);
        web.requestFocus();address.clearFocus();showUrl(url);web.loadUrl(url);
    }
    void back(){if(web.canGoBack())web.goBack();else host.closeBrowser();}
    boolean desktop(){return host.prefs.getBoolean("desktop",true);}
    void applyMode(){web.getSettings().setUserAgentString(desktop()?WebAddress.desktop(agent):agent);}
    void menu(){
        new AlertDialog.Builder(host).setTitle("Browser")
          .setItems(new String[]{"Reload",desktop()?"Use mobile view":"Use desktop view",
              host.full()?"Exit fullscreen":"Fullscreen","Join our Discord","SIMPL3 VR releases"},(d,i)->{
            if(i==0)web.reload();
            if(i==1){host.prefs.edit().putBoolean("desktop",!desktop()).apply();applyMode();web.reload();}
            if(i==2)host.toggleFull();
            if(i==3)open(DISCORD);
            if(i==4)open(RELEASES);
          }).show();
    }
    void offer(String url,String ua,String disposition,String type,long length){
        if(closed||prompting)return;
        if(!WebAddress.allowed(url)){host.toast("This download needs a direct HTTPS link.");return;}
        String filename=URLUtil.guessFileName(url,disposition,type).replaceAll("[^a-zA-Z0-9_. -]","_");
        if(filename.isEmpty()||filename.startsWith(".")||filename.length()>160){host.toast("Unsupported file name");return;}
        prompting=true;
        new AlertDialog.Builder(host).setTitle("Download file?")
           .setMessage(filename+"\nFrom "+Uri.parse(url).getHost()+"\nSave to Downloads")
           .setNegativeButton("Cancel",null).setPositiveButton("Download",(d,i)->{
               try{
                   DownloadManager.Request request=new DownloadManager.Request(Uri.parse(url))
                     .setTitle(filename).setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS,filename)
                     .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
                   ((DownloadManager)host.getSystemService(Context.DOWNLOAD_SERVICE)).enqueue(request);
                   host.toast("Download queued");
               }catch(RuntimeException e){host.toast("The headset couldn't queue this download.");}
           }).setOnDismissListener(d->prompting=false).show();
    }
    void dispose(){closed=true;web.stopLoading();removeView(web);web.destroy();}
}
