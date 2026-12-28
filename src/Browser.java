package io.github.n0valid.simpl3vr;

import android.app.*;
import android.animation.ValueAnimator;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.net.Uri;
import android.os.Environment;
import android.text.*;
import android.view.*;
import android.view.inputmethod.*;
import android.webkit.*;
import android.widget.*;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import org.json.JSONArray;
import org.json.JSONException;

final class Browser extends LinearLayout {
    static final String DISCORD="https://discord.gg/2Pt29fCeEE";
    static final String RELEASES="https://github.com/N0VALID/SIMPL3-VR/releases/latest";
    final Main host;
    // Keep each page's history and scroll position in its own WebView.
    static final int TAB_LIMIT=6;
    final ArrayList<Tab> tabs=new ArrayList<>();
    final HorizontalScrollView tabStrip;
    final LinearLayout tabRow;
    Tab active;
    String recentlyClosed;
    WebView web;
    final EditText address;
    final ProgressBar progress;
    final FrameLayout start;
    final TextView star;
    final LinearLayout favorites;
    final HorizontalScrollView strip;
    final LinkedHashMap<String,String> saved=new LinkedHashMap<>();
    static final String FAVORITES="browserFavorites";
    boolean prompting,closed;
    private final SharedPreferences.OnSharedPreferenceChangeListener changed=(prefs,key)->{
        if(!closed&&FAVORITES.equals(key)){readFavorites();drawFavorites();}
    };
    @Override protected void onAttachedToWindow(){
        super.onAttachedToWindow();
        host.prefs.registerOnSharedPreferenceChangeListener(changed);
    }
    @Override protected void onDetachedFromWindow(){
        host.prefs.unregisterOnSharedPreferenceChangeListener(changed);
        super.onDetachedFromWindow();
    }
    @Override public boolean dispatchTouchEvent(MotionEvent event){
        if(event.getActionMasked()==MotionEvent.ACTION_DOWN&&host.windows!=null)host.windows.focus(this);
        return super.dispatchTouchEvent(event);
    }
    private void newWindow(String url,boolean split){
        if(!closed&&host.windows!=null)host.windows.open(url,split);
    }
    private void closeWindow(){
        if(!closed&&host.windows!=null)host.windows.close(this);
    }
    static final class Tab {
        final WebView view;
        final String agent;
        TextView caption;
        boolean home=true;
        boolean desktop;
        int load=100;
        String title="New tab";
        Tab(Main a){
            view=new WebView(a);
            agent=view.getSettings().getUserAgentString();
            desktop=a.prefs.getBoolean("desktop",true);
        }
    }
    // Move only the selection mark. Captions, close buttons and live pages keep
    // their actual positions, even when the user rapidly changes direction.
    private final class TabRail extends LinearLayout {
        private final Paint ink=new Paint(Paint.ANTI_ALIAS_FLAG);
        private final ValueAnimator slide=new ValueAnimator();
        private float center=Float.NaN,target=Float.NaN;
        TabRail(Main a){
            super(a);
            setOrientation(HORIZONTAL);
            setGravity(Gravity.CENTER_VERTICAL);
            ink.setColor(a.ACCENT);
            ink.setStrokeWidth(a.dp(2));
            ink.setStrokeCap(Paint.Cap.ROUND);
            slide.setDuration(165);
            slide.setInterpolator(new android.view.animation.DecelerateInterpolator());
            slide.addUpdateListener(v->{center=(float)v.getAnimatedValue();invalidate();});
        }
        @Override protected void onLayout(boolean changed,int l,int t,int r,int b){
            super.onLayout(changed,l,t,r,b);
            View chip=getChildAt(tabs.indexOf(active));
            if(chip==null)return;
            float next=(chip.getLeft()+chip.getRight())*.5f;
            if(next==target)return;
            slide.cancel();
            target=next;
            if(Float.isNaN(center)||!host.motion()){
                center=target;
                invalidate();
                return;
            }
            slide.setFloatValues(center,target);
            slide.start();
        }
        @Override protected void dispatchDraw(Canvas canvas){
            super.dispatchDraw(canvas);
            if(Float.isNaN(center))return;
            float y=getHeight()-host.dp(6);
            canvas.drawLine(center-host.dp(13),y,center+host.dp(13),y,ink);
        }
        @Override protected void onDetachedFromWindow(){
            slide.cancel();
            center=target=Float.NaN;
            super.onDetachedFromWindow();
        }
    }
    Browser(Main a){
        super(a);host=a;setOrientation(VERTICAL);setBackgroundColor(a.BG);
        // Consume taps on gutters and empty areas instead of falling through to the launcher.
        setClickable(true);
        setPadding(a.dp(6),a.dp(4),a.dp(6),0);
        LinearLayout pages=a.row(false);
        tabStrip=new HorizontalScrollView(a);
        tabRow=new TabRail(a);
        tabStrip.addView(tabRow);
        tabStrip.setHorizontalScrollBarEnabled(false);
        pages.addView(tabStrip,new LayoutParams(0,-2,1));
        TextView plus=a.button("+",false,()->newTab(null));
        plus.setPadding(0,0,0,0);plus.setTextSize(23);plus.setContentDescription("New tab");
        a.add(pages,plus,46,42,0);
        TextView window=a.button("New window",false,()->newWindow(null,false));
        window.setOnLongClickListener(v->{newWindow(null,true);return true;});
        window.setTooltipText("Hold for side by side");
        a.add(pages,window,-2,42,0);
        addView(pages);
        LinearLayout bar=a.row(false);
        TextView close=a.button("Close",false,this::exit);
        close.setContentDescription("Close this window");
        TextView previous=a.button("‹",false,this::back);
        TextView next=a.button("›",false,this::forward);
        previous.setPadding(0,0,0,0);next.setPadding(0,0,0,0);
        a.add(bar,close,-2,46,0);
        a.add(bar,previous,38,46,0);
        a.add(bar,next,38,46,0);
        address=new EditText(a);address.setSingleLine();address.setHint("Search or enter website");
        address.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_URI);
        address.setImeOptions(EditorInfo.IME_ACTION_GO);address.setSelectAllOnFocus(true);
        address.setTextSize(15);address.setTextColor(a.WHITE);address.setHintTextColor(a.DIM);
        address.setBackground(a.shape(a.PANEL,12));address.setPadding(a.dp(12),0,a.dp(8),0);
        address.setOnEditorActionListener((v,id,e)->{go();return true;});
        address.setOnFocusChangeListener((v,focused)->{if(!focused&&!closed&&web!=null)showUrl(web.getUrl());});
        a.add(bar,address,0,46,1);
        TextView go=a.button("Go",true,this::go);
        a.add(bar,go,-2,46,0);
        bar.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->{
            if(r-l==or-ol)return;
            boolean small=r-l<a.dp(440);
            close.setText(small?"×":"Close");
            next.setVisibility(small?GONE:VISIBLE);
            go.setVisibility(r-l<a.dp(325)?GONE:VISIBLE);
        });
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
        newTab(null);
        readFavorites();
        drawFavorites();
    }
    void configure(Tab tab){
        WebView page=tab.view;
        WebSettings s=page.getSettings();
        s.setAllowContentAccess(false);s.setAllowFileAccess(false);
        s.setAllowFileAccessFromFileURLs(false);s.setAllowUniversalAccessFromFileURLs(false);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        s.setJavaScriptEnabled(true);s.setDomStorageEnabled(true);
        s.setJavaScriptCanOpenWindowsAutomatically(false);s.setSupportMultipleWindows(false);
        s.setUseWideViewPort(true);s.setLoadWithOverviewMode(true);
        s.setBuiltInZoomControls(true);s.setDisplayZoomControls(false);
        s.setSafeBrowsingEnabled(true);
        CookieManager.getInstance().setAcceptThirdPartyCookies(page,false);
        applyMode(tab);
        page.setWebViewClient(new WebViewClient(){
            public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest request){
                boolean blocked=!WebAddress.allowed(request.getUrl().toString());
                if(blocked&&request.isForMainFrame()&&tab==active)host.notifyUser("Browser","Only HTTPS pages open here.");
                return blocked;
            }
            public void onPageStarted(WebView v,String url,Bitmap icon){
                if(closed||!tabs.contains(tab))return;
                setTitle(tab,null,url);
                if(tab==active)showUrl(url);
            }
            public void onPageFinished(WebView v,String url){
                if(closed||!tabs.contains(tab))return;
                setTitle(tab,v.getTitle(),v.getUrl());
                if(tab==active)showUrl(v.getUrl());
            }
            public void doUpdateVisitedHistory(WebView v,String url,boolean reload){if(tab==active)showUrl(url);}
            public boolean onRenderProcessGone(WebView v,RenderProcessGoneDetail detail){
                if(!closed&&tabs.contains(tab)){
                    closeTab(tab,true);
                    host.notifyUser("Browser","A page stopped responding. Its tab was closed.");
                }
                return true;
            }
        });
        page.setWebChromeClient(new WebChromeClient(){
            public void onReceivedTitle(WebView v,String title){
                if(!closed&&tabs.contains(tab))setTitle(tab,title,v.getUrl());
            }
            public void onProgressChanged(WebView view,int n){
                tab.load=n;
                if(tab==active)showProgress();
            }
        });
        page.setDownloadListener((url,ua,disposition,type,length)->{
            if(tab==active&&!tab.home)offer(url,ua,disposition,type,length);
        });
        page.setOnLongClickListener(v->{
            WebView.HitTestResult hit=page.getHitTestResult();
            if(hit==null||tab!=active)return false;
            int kind=hit.getType();
            if(kind!=WebView.HitTestResult.SRC_ANCHOR_TYPE&&kind!=WebView.HitTestResult.SRC_IMAGE_ANCHOR_TYPE)return false;
            final String url=hit.getExtra();
            if(!WebAddress.allowed(url))return false;
            new AlertDialog.Builder(host).setTitle(Uri.parse(url).getHost())
                .setPositiveButton("Open in new tab",(d,i)->newTab(url))
                .setNeutralButton("New window",(d,i)->newWindow(url,false))
                .setNegativeButton("Cancel",null).show();
            return true;
        });
    }
    void setTitle(Tab tab,String title,String url){
        if(title==null||title.trim().isEmpty()||title.startsWith("https://"))
            title=WebAddress.allowed(url)?Uri.parse(url).getHost():"New tab";
        title=title.replaceAll("\\s+"," ").trim();
        tab.title=title.substring(0,title.offsetByCodePoints(0,Math.min(title.codePointCount(0,title.length()),80)));
        if(tab.caption!=null&&!tab.home)tab.caption.setText(tab.title);
    }
    void showProgress(){
        progress.setVisibility(active.home||active.load>=100?INVISIBLE:VISIBLE);
        progress.setProgress(active.load);
    }
    void drawTabs(){
        tabRow.removeAllViews();
        for(Tab tab:tabs){
            boolean current=tab==active;
            LinearLayout chip=host.row(false);
            chip.setBackground(host.shape(current?host.PANEL:host.BG,12));
            TextView caption=host.label(tab.home?"New tab":tab.title,14,current?host.ACCENT:host.DIM);
            tab.caption=caption;
            caption.setSingleLine();caption.setEllipsize(TextUtils.TruncateAt.END);
            caption.setPadding(host.dp(12),0,0,0);
            caption.setSelected(current);
            caption.setOnClickListener(v->select(tab));
            chip.addView(caption,new LayoutParams(host.dp(121),-1));
            TextView close=host.label("×",20,host.DIM);
            close.setGravity(Gravity.CENTER);
            close.setContentDescription("Close tab "+(tabs.indexOf(tab)+1));
            close.setOnClickListener(v->closeTab(tab,false));
            chip.addView(close,new LayoutParams(host.dp(42),-1));
            host.add(tabRow,chip,-2,42,0);
            if(current)tabStrip.post(()->{
                if(closed||tab!=active||chip.getParent()!=tabRow)return;
                int left=chip.getLeft(),right=chip.getRight()-tabStrip.getWidth();
                int x=Math.min(left,Math.max(right,tabStrip.getScrollX()));
                if(host.motion())tabStrip.smoothScrollTo(x,0);else tabStrip.scrollTo(x,0);
            });
        }
    }
    void newTab(String url){
        if(closed)return;
        if(tabs.size()>=TAB_LIMIT){host.notifyUser("Browser","Close a tab first. Up to "+TAB_LIMIT+" tabs can stay open.");return;}
        Tab tab=new Tab(host);
        configure(tab);
        tab.view.setVisibility(GONE);
        addView(tab.view,new LayoutParams(-1,0,1));
        tabs.add(tab);
        select(tab);
        if(url!=null)open(url);
    }
    private void showStart(){
        start.animate().cancel();
        start.setVisibility(VISIBLE);
        boolean reveal=host.motion()&&isAttachedToWindow();
        start.setAlpha(reveal?.65f:1f);
        if(reveal)start.animate().alpha(1f).setDuration(150).start();
    }
    void select(Tab tab){
        if(closed||!tabs.contains(tab)||active==tab)return;
        if(active!=null){
            web.onPause();
            web.setVisibility(GONE);
        }
        active=tab;web=tab.view;
        if(tab.home){
            web.onPause();
            showStart();
            address.clearFocus();address.setText("");
        }else showPage();
        showUrl(web.getUrl());showProgress();drawTabs();
    }
    void closeTab(Tab tab,boolean crashed){
        int pos=tabs.indexOf(tab);
        if(pos<0||closed)return;
        if(!crashed&&WebAddress.allowed(tab.view.getUrl()))recentlyClosed=tab.view.getUrl();
        tabs.remove(pos);
        boolean current=active==tab;
        if(current){active=null;web=null;}
        destroy(tab,crashed);
        if(tabs.isEmpty()){closeWindow();return;}
        if(current)select(tabs.get(Math.min(pos,tabs.size()-1)));
        else drawTabs();
    }
    void reopen(){
        if(recentlyClosed==null||closed)return;
        int count=tabs.size();
        newTab(recentlyClosed);
        if(tabs.size()>count)recentlyClosed=null;
    }
    void destroy(Tab tab,boolean crashed){
        if(!crashed){
            tab.view.stopLoading();tab.view.onPause();
            tab.view.setDownloadListener(null);
            tab.view.setWebChromeClient(null);
            tab.view.setWebViewClient(null);
        }
        removeView(tab.view);
        tab.view.destroy();
    }
    void exit(){
        if(tabs.size()==1){closeWindow();return;}
        new AlertDialog.Builder(host).setTitle("Close all "+tabs.size()+" tabs in this window?")
            .setNegativeButton("Cancel",null)
            .setPositiveButton("Close all",(d,i)->closeWindow()).show();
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
        saved.clear();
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
        if(homeVisible()||!WebAddress.allowed(url)){host.notifyUser("Browser","Open a page first to save it.");return;}
        if(saved.remove(url)!=null){saveFavorites();host.notifyUser("Browser","Favorite removed");return;}
        String title=web.getTitle();
        if(title==null||title.trim().isEmpty()||title.startsWith("https://"))title=Uri.parse(url).getHost();
        title=title.replaceAll("\\s+"," ").trim();
        saved.put(url,title.substring(0,title.offsetByCodePoints(0,Math.min(title.codePointCount(0,title.length()),64))));
        saveFavorites();
        strip.post(()->strip.fullScroll(FOCUS_RIGHT));
        host.notifyUser("Browser","Saved. Hold the favorite to edit it.");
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
        if(target==null){host.notifyUser("Browser","Enter a search or a valid HTTPS address.");return;}
        open(target);
    }
    void open(String url){
        if(closed||!WebAddress.allowed(url))return;
        showPage();
        setTitle(active,null,url);
        showUrl(url);web.loadUrl(url);
    }
    void showPage(){
        active.home=false;
        if(active.caption!=null)active.caption.setText(active.title);
        ((InputMethodManager)host.getSystemService(Context.INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(address.getWindowToken(),0);
        start.animate().cancel();
        start.setAlpha(1f);
        start.setVisibility(GONE);web.setVisibility(VISIBLE);web.onResume();
        web.requestFocus();address.clearFocus();
    }
    void home(){
        if(homeVisible())return;
        active.home=true;
        active.caption.setText("New tab");
        web.stopLoading();web.onPause();web.setVisibility(GONE);
        showStart();
        progress.setVisibility(INVISIBLE);address.clearFocus();address.setText("");showUrl(null);
    }
    void forward(){
        if(homeVisible()&&WebAddress.allowed(web.getUrl())){showPage();showUrl(web.getUrl());}
        else if(!homeVisible()&&web.canGoForward())web.goForward();
    }
    void back(){
        if(homeVisible())closeTab(active,false);
        else if(web.canGoBack())web.goBack();
        else home();
    }
    boolean desktop(){return active.desktop;}
    void applyMode(Tab tab){tab.view.getSettings().setUserAgentString(tab.desktop?WebAddress.desktop(tab.agent):tab.agent);}
    void menu(){
        LinkedHashMap<String,Runnable> items=new LinkedHashMap<>();
        if(!host.full())items.put("New window",()->newWindow(null,false));
        if(host.windows.second==null)items.put("Side by side",()->newWindow(null,true));
        if(!homeVisible()){
            items.put("Browser home",this::home);
            items.put("Reload",()->web.reload());
        }
        if(recentlyClosed!=null)items.put("Reopen closed tab",this::reopen);
        items.put(desktop()?"Use mobile view":"Use desktop view",()->{
            active.desktop=!desktop();
            host.prefs.edit().putBoolean("desktop",active.desktop).apply();
            applyMode(active);
            if(!homeVisible())web.reload();
        });
        if(!(host instanceof BrowserWindow))items.put(host.modeName(),host::toggleFull);
        items.put("Join our Discord",host::discord);
        items.put("SIMPL3 VR releases",()->open(RELEASES));
        String[] labels=items.keySet().toArray(new String[0]);
        new AlertDialog.Builder(host).setTitle("Browser")
            .setItems(labels,(d,i)->{if(!closed)items.get(labels[i]).run();}).show();
    }
    void offer(String url,String ua,String disposition,String type,long length){
        if(closed||prompting)return;
        if(!WebAddress.allowed(url)){host.notifyUser("Browser","This download needs a direct HTTPS link.");return;}
        String filename=URLUtil.guessFileName(url,disposition,type).replaceAll("[^a-zA-Z0-9_. -]","_");
        if(filename.isEmpty()||filename.startsWith(".")||filename.length()>160){host.notifyUser("Browser","Unsupported file name");return;}
        prompting=true;
        new AlertDialog.Builder(host).setTitle("Download file?")
           .setMessage(filename+"\nFrom "+Uri.parse(url).getHost()+"\nSave to Downloads")
           .setNegativeButton("Cancel",null).setPositiveButton("Download",(d,i)->{
               try{
                   DownloadManager.Request request=new DownloadManager.Request(Uri.parse(url))
                     .setTitle(filename).setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS,filename)
                     .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
                   ((DownloadManager)host.getSystemService(Context.DOWNLOAD_SERVICE)).enqueue(request);
                   host.notifyUser("Downloads","Browser download queued.");
               }catch(RuntimeException e){host.notifyUser("Browser","The headset couldn't queue this download.");}
           }).setOnDismissListener(d->prompting=false).show();
    }
    void dispose(){
        if(closed)return;
        closed=true;
        start.animate().cancel();
        active=null;
        recentlyClosed=null;
        for(Tab tab:tabs)destroy(tab,false);
        tabs.clear();
    }
}
