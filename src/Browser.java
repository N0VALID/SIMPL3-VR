package io.github.n0valid.simpl3vr;

import android.app.*;
import android.content.Context;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Environment;
import android.text.*;
import android.view.*;
import android.view.inputmethod.*;
import android.webkit.*;
import android.widget.*;
import java.util.LinkedHashMap;
import org.json.JSONArray;
import org.json.JSONException;

final class Browser extends LinearLayout {
    static final String DISCORD="https://discord.gg/2Pt29fCeEE";
    static final String RELEASES="https://github.com/N0VALID/SIMPL3-VR/releases/latest";
    final Main host;
    final WebView web;
    final EditText address;
    final String agent;
    final ProgressBar progress;
    final FrameLayout start;
    final TextView star;
    final LinearLayout favorites;
    final HorizontalScrollView strip;
    final LinkedHashMap<String,String> saved=new LinkedHashMap<>();
    static final String FAVORITES="browserFavorites";
    boolean prompting,closed;
    Browser(Main a){
        super(a);host=a;setOrientation(VERTICAL);setBackgroundColor(a.BG);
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
        a.add(bar,a.button("›",false,this::forward),46,46,0);
        address=new EditText(a);address.setSingleLine();address.setHint("Search or enter website");
        address.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_URI);
        address.setImeOptions(EditorInfo.IME_ACTION_GO);address.setSelectAllOnFocus(true);
        address.setTextSize(15);address.setTextColor(a.WHITE);address.setHintTextColor(a.DIM);
        address.setBackground(a.shape(a.PANEL,12));address.setPadding(a.dp(12),0,a.dp(8),0);
        address.setOnEditorActionListener((v,id,e)->{go();return true;});
        address.setOnFocusChangeListener((v,focused)->{if(!focused)showUrl(web.getUrl());});
        a.add(bar,address,0,46,1);
        a.add(bar,a.button("Go",true,this::go),-2,46,0);
        a.add(bar,a.button("•••",false,this::menu),-2,46,0);
        addView(bar);
        progress=new ProgressBar(a,null,android.R.attr.progressBarStyleHorizontal);
        progress.setVisibility(INVISIBLE);addView(progress,-1,a.dp(3));
        LinearLayout pins=a.row(false);
        star=a.button("☆",false,this::toggleFavorite);
        star.setTextSize(24);star.setBackground(null);star.setPadding(0,0,0,0);
        a.add(pins,star,46,43,0);
        strip=new HorizontalScrollView(a);favorites=a.row(false);
        strip.addView(favorites);strip.setHorizontalScrollBarEnabled(false);
        pins.addView(strip,new LayoutParams(0,-2,1));
        addView(pins);
        start=new FrameLayout(a);
        start.addView(new SignalBackdrop(a));
        TextClock clock=new TextClock(a);
        clock.setTextSize(18);clock.setTextColor(a.DIM);clock.setLetterSpacing(.06f);
        clock.setFormat12Hour("h:mm a");clock.setFormat24Hour("HH:mm");
        start.addView(clock,new FrameLayout.LayoutParams(-2,-2,Gravity.CENTER));
        start.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->{
            float scale=Math.max((r-l)/720f,(b-t)/510f);
            float baseline=scale*13+a.dp(12);
            clock.setTranslationY(baseline+clock.getMeasuredHeight()/2f-a.dp(32));
            boolean fits=(b-t-a.dp(64))*.5f>baseline+clock.getMeasuredHeight()+a.dp(8);
            clock.setVisibility(fits?VISIBLE:INVISIBLE);
        });
        LinearLayout links=a.row(false);
        a.add(links,a.button("Join our Discord  ↗",false,host::discord),-2,48,0);
        a.add(links,a.button("Releases",false,()->open(RELEASES)),-2,48,0);
        FrameLayout.LayoutParams bottom=new FrameLayout.LayoutParams(-2,-2,Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL);
        bottom.bottomMargin=a.dp(12);start.addView(links,bottom);
        addView(start,new LayoutParams(-1,0,1));
        web.setVisibility(GONE);addView(web,new LayoutParams(-1,0,1));
        readFavorites();
        drawFavorites();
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
                progress.setVisibility(n==100||homeVisible()?INVISIBLE:VISIBLE);progress.setProgress(n);
            }
        });
        web.setDownloadListener(this::offer);
    }
    boolean homeVisible(){return start.getVisibility()==VISIBLE;}
    void showUrl(String value){
        if(closed)return;
        if(homeVisible())value=null;
        if(!address.hasFocus()){address.setText(value==null?"":value);address.setSelection(0);}
        boolean favorite=saved.containsKey(value);
        star.setText(favorite?"★":"☆");
        star.setTextColor(favorite?host.ACCENT:host.DIM);
        star.setContentDescription(favorite?"Remove current favorite":"Save current page to favorites");
    }
    void readFavorites(){
        try{
            JSONArray list=new JSONArray(host.prefs.getString(FAVORITES,"[]"));
            for(int i=0;i<list.length();i++){
                JSONArray item=list.optJSONArray(i);
                if(item==null)continue;
                String url=item.optString(0,""),name=item.optString(1,"");
                if(WebAddress.allowed(url)&&!name.isEmpty())saved.put(url,name);
            }
        }catch(JSONException ignored){saved.clear();}
    }
    void saveFavorites(){
        JSONArray list=new JSONArray();
        for(String url:saved.keySet())list.put(new JSONArray().put(url).put(saved.get(url)));
        host.prefs.edit().putString(FAVORITES,list.toString()).apply();
        drawFavorites();
    }
    void drawFavorites(){
        favorites.removeAllViews();
        if(saved.isEmpty()){
            host.add(favorites,host.label("Tap the star on a page to save it here",14,host.DIM),-2,42,0);
        }
        for(String url:saved.keySet()){
            String name=saved.get(url);
            TextView pin=host.button(name,false,()->open(url));
            pin.setSingleLine();pin.setMaxWidth(host.dp(188));pin.setEllipsize(TextUtils.TruncateAt.END);
            pin.setTextSize(14);
            pin.setContentDescription(name+", "+Uri.parse(url).getHost()+". Hold to edit favorite.");
            pin.setOnLongClickListener(v->{editFavorite(url);return true;});
            host.add(favorites,pin,-2,42,0);
        }
        showUrl(web.getUrl());
    }
    void toggleFavorite(){
        String url=web.getUrl();
        if(homeVisible()||!WebAddress.allowed(url)){host.toast("Open a page first to save it.");return;}
        if(saved.remove(url)!=null){saveFavorites();host.toast("Favorite removed");return;}
        String title=web.getTitle();
        if(title==null||title.trim().isEmpty()||title.startsWith("https://"))title=Uri.parse(url).getHost();
        title=title.replaceAll("\\s+"," ").trim();
        saved.put(url,title.substring(0,title.offsetByCodePoints(0,Math.min(title.codePointCount(0,title.length()),64))));
        saveFavorites();
        strip.post(()->strip.fullScroll(FOCUS_RIGHT));
        host.toast("Saved. Hold the favorite to edit it.");
    }
    void editFavorite(String url){
        EditText name=new EditText(host);
        name.setSingleLine();name.setText(saved.get(url));name.selectAll();
        name.setFilters(new InputFilter[]{new InputFilter.LengthFilter(64)});
        new AlertDialog.Builder(host).setTitle("Edit favorite").setMessage(Uri.parse(url).getHost()).setView(name)
            .setPositiveButton("Save",(d,i)->{
                String text=name.getText().toString().trim();
                if(!text.isEmpty()){saved.put(url,text);saveFavorites();}
            }).setNeutralButton("Remove",(d,i)->{saved.remove(url);saveFavorites();})
            .setNegativeButton("Cancel",null).show();
    }
    void go(){
        String target=WebAddress.resolve(address.getText().toString());
        if(target==null){host.toast("Enter a search or a valid HTTPS address.");return;}
        open(target);
    }
    void open(String url){
        if(!WebAddress.allowed(url))return;
        showPage();
        showUrl(url);web.loadUrl(url);
    }
    void showPage(){
        ((InputMethodManager)host.getSystemService(Context.INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(address.getWindowToken(),0);
        start.setVisibility(GONE);web.setVisibility(VISIBLE);web.onResume();
        web.requestFocus();address.clearFocus();
    }
    void home(){
        if(homeVisible())return;
        web.stopLoading();web.onPause();web.setVisibility(GONE);
        start.setVisibility(VISIBLE);host.appear(start,8);
        progress.setVisibility(INVISIBLE);address.clearFocus();address.setText("");showUrl(null);
    }
    void forward(){
        if(homeVisible()&&WebAddress.allowed(web.getUrl())){showPage();showUrl(web.getUrl());}
        else if(!homeVisible()&&web.canGoForward())web.goForward();
    }
    void back(){
        if(homeVisible())host.closeBrowser();
        else if(web.canGoBack())web.goBack();
        else home();
    }
    boolean desktop(){return host.prefs.getBoolean("desktop",true);}
    void applyMode(){web.getSettings().setUserAgentString(desktop()?WebAddress.desktop(agent):agent);}
    void menu(){
        boolean home=homeVisible();
        String[] items={"Browser home","Reload",desktop()?"Use mobile view":"Use desktop view",
            host.modeName(),"Join our Discord","SIMPL3 VR releases"};
        new AlertDialog.Builder(host).setTitle("Browser")
          .setItems(home?java.util.Arrays.copyOfRange(items,2,items.length):items,(d,index)->{
            int i=home?index+2:index;
            if(i==0)home();
            if(i==1)web.reload();
            if(i==2){host.prefs.edit().putBoolean("desktop",!desktop()).apply();applyMode();if(!homeVisible())web.reload();}
            if(i==3)host.toggleFull();
            if(i==4)host.discord();
            if(i==5)open(RELEASES);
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
