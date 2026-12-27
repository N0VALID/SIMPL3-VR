package io.github.n0valid.simpl3vr;

import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.net.Uri;
import android.os.*;
import android.text.*;
import android.view.*;
import android.widget.*;
import java.util.*;

public class Main extends Activity {
    static final int BG=0xff090e1b, PANEL=0xff151e31, MINT=0xff68f4cf, WHITE=0xffeef5ff, DIM=0xffa7b7d3;
    static final String VR="com.oculus.intent.category.VR";
    SharedPreferences prefs;
    LinearLayout root,tabs,body;
    EditText search;
    TextView order,status;
    ScrollView scroll;
    int section,sort,scan;
    boolean checking,checked;
    String[] sections={"Library","Games","Apps","Favorites","Recent","Download Storage"};
    String[] sorts={"A – Z","Z – A","Last opened"};
    List<Entry> library=new ArrayList<>();
    class Entry {
        String name,id,original;
        Intent intent;
        Drawable icon;
        boolean game;
        long last(){return prefs.getLong("last:"+id,0);}
        boolean star(){return prefs.getBoolean("fav:"+id,false);}
        boolean game(){return prefs.getBoolean("game:"+id,game);}
    }
    int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    LinearLayout row(boolean vertical){
        LinearLayout l=new LinearLayout(this);
        l.setOrientation(vertical?1:0);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }
    GradientDrawable shape(int color,int r){
        GradientDrawable g=new GradientDrawable();
        g.setColor(color); g.setCornerRadius(dp(r)); return g;
    }
    TextView label(String s,int size,int color){
        TextView v=new TextView(this);
        v.setText(s); v.setTextColor(color); v.setTextSize(size);
        v.setTypeface(Typeface.create("sans-serif-medium",0));
        v.setGravity(Gravity.CENTER_VERTICAL);
        return v;
    }
    void add(LinearLayout l,View v,int w,int h,float weight){
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(w>0?dp(w):w,h>0?dp(h):h,weight);
        p.setMargins(dp(4),dp(4),dp(4),dp(4)); l.addView(v,p);
    }
    TextView button(String s,boolean active,Runnable action){
        TextView b=label(s,15,active?BG:WHITE);
        b.setGravity(Gravity.CENTER); b.setPadding(dp(13),0,dp(13),0);
        b.setBackground(new RippleDrawable(android.content.res.ColorStateList.valueOf(0x5535ebcd),
                shape(active?MINT:PANEL,14),null));
        b.setOnClickListener(v->action.run()); return b;
    }
    public void onCreate(Bundle state){
        super.onCreate(state);
        prefs=getSharedPreferences("library",0);
        sort=prefs.getInt("sort",0);
        getWindow().setStatusBarColor(BG); getWindow().setNavigationBarColor(BG);
        downloads=new Downloads(this);stage=new FrameLayout(this);
        root=row(true); root.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0xff132641,BG,0xff10172a}));
        root.setPadding(dp(14),dp(10),dp(14),dp(8));
        stage.addView(root); setContentView(stage);
        LinearLayout header=row(false);
        TextView home=label("SIMPL3 VR",21,MINT);
        home.setOnClickListener(v->{search.setText("");select(0);});
        add(header,home,-2,50,0);
        search=new EditText(this);
        search.setHint("Search library"); search.setHintTextColor(DIM); search.setTextColor(WHITE);
        search.setSingleLine(); search.setTextSize(16); search.setBackground(shape(PANEL,16));
        search.setPadding(dp(16),0,dp(12),0);
        add(header,search,0,50,1);
        add(header,button("Browser",false,()->browse(null)),-2,50,0);
        add(header,button("Settings",false,this::settings),-2,50,0);
        add(root,header,-1,-2,0);
        tabs=row(false);
        HorizontalScrollView strip=new HorizontalScrollView(this); strip.addView(tabs);
        strip.setHorizontalScrollBarEnabled(false); add(root,strip,-1,-2,0);
        LinearLayout sub=row(false);
        status=label("Finding apps…",14,DIM); add(sub,status,0,46,1);
        order=button(sorts[sort]+"  ↓",false,()->{
            sort=(sort+1)%3; prefs.edit().putInt("sort",sort).apply();
            order.setText(sorts[sort]+"  ↓"); render();
        });
        add(sub,order,-2,46,0);
        fullscreen=button("Fullscreen",false,this::toggleFull);
        add(sub,fullscreen,-2,46,0);
        stage.post(this::applyFull);
        add(sub,button("Files",false,()->select(5)),-2,46,0);
        add(sub,button("Refresh",false,this::refresh),-2,46,0);
        add(root,sub,-1,-2,0);
        scroll=new ScrollView(this); body=row(true); scroll.addView(body);
        add(root,scroll,-1,0,1);
        search.addTextChangedListener(new TextWatcher(){
            public void afterTextChanged(Editable e){render();}
            public void beforeTextChanged(CharSequence s,int a,int b,int c){}
            public void onTextChanged(CharSequence s,int a,int b,int c){}
        });
        root.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->{if(r-l!=or-ol)render();});
        select(0);
        if(state==null && prefs.getBoolean("intro",true)) Intro.show(stage);
    }
    protected void onResume(){
        super.onResume(); if(browser!=null)browser.web.onResume(); refresh();
        if(!checked && prefs.getBoolean("updates",true) &&
          System.currentTimeMillis()-prefs.getLong("check",0)>21600000L){
            checked=true; check(false);
        }
    }
    void refresh(){
        int token=++scan;
        PackageManager pm=getPackageManager();
        new Thread(()->{
            Map<String,Entry> found=new LinkedHashMap<>();
            for(String cat:new String[]{VR,Intent.CATEGORY_LAUNCHER,Intent.CATEGORY_LEANBACK_LAUNCHER}){
                Intent q=new Intent(Intent.ACTION_MAIN).addCategory(cat);
                for(ResolveInfo info:pm.queryIntentActivities(q,0)){
                    ActivityInfo a=info.activityInfo;
                    if(!a.exported || getPackageName().equals(a.packageName) || found.containsKey(a.packageName))continue;
                    try{
                        Entry e=new Entry(); e.id=a.packageName; e.original=Titles.clean(info.loadLabel(pm).toString(),a.applicationInfo.loadLabel(pm).toString(),e.id);
                        e.name=prefs.getString("title:"+e.id,e.original);
                        e.game=a.applicationInfo.category==ApplicationInfo.CATEGORY_GAME;
                        e.icon=info.loadIcon(pm);
                        e.intent=new Intent(q).setClassName(e.id,a.name).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
                        found.put(e.id,e);
                    }catch(RuntimeException ignored){}
                }
            }
            runOnUiThread(()->{
                if(token==scan && !isDestroyed()){library=new ArrayList<>(found.values()); render();}
            });
        }).start();
    }
    void select(int index){
        boolean changed=(section==5)!=(index==5);
        section=index;
        search.setHint(index==5?"Search saved files":"Search library");
        if(changed)search.setText("");
        tabs.removeAllViews();
        for(int i=0;i<sections.length;i++){
            final int n=i;
            add(tabs,button(sections[i],section==i,()->select(n)),-2,48,0);
        }
        add(tabs,button("Join our Discord",false,()->browse(Browser.DISCORD)),-2,48,0);
        render();
    }
    void render(){
        body.removeAllViews(); scroll.scrollTo(0,0);
        String q=search.getText().toString().trim().toLowerCase(Locale.ROOT);
        order.setVisibility(section==4||section==5?View.GONE:View.VISIBLE);
        if(section==5){files(q);return;}
        List<Entry> shown=new ArrayList<>();
        for(Entry e:library){
            if(section==1&&!e.game() || section==2&&e.game() || section==3&&!e.star() || section==4&&e.last()==0)continue;
            if((e.name+" "+e.id).toLowerCase(Locale.ROOT).contains(q))shown.add(e);
        }
        shown.sort((a,b)->{
            if(section==4 || sort==2){
                int result=Long.compare(b.last(),a.last());
                if(result!=0)return result;
            }
            return (sort==1?-1:1)*a.name.compareToIgnoreCase(b.name);
        });
        status.setText(sections[section]+"   /   "+shown.size());
        order.setVisibility(section==4?View.GONE:View.VISIBLE);
        if(shown.isEmpty()){
            String hint=!q.isEmpty()?"No matches. Try another title.":section==3?"Tap ☆ on a title to save it here.":section==4?"Apps you open here will appear in Recent.":"No titles here. Open a title to change its category.";
            add(body,label(hint,16,DIM),-1,-2,0); return;
        }
        boolean compact=prefs.getBoolean("compact",false);
        int cols=Math.max(1,Math.min(6,(root.getWidth()-dp(36))/dp(compact?191:235)));
        for(int i=0;i<shown.size();i+=cols){
            LinearLayout line=row(false); body.addView(line);
            for(int j=i;j<i+cols;j++){
                if(j>=shown.size()){add(line,new Space(this),0,1,1);continue;}
                Entry e=shown.get(j);
                LinearLayout tile=row(false); tile.setBackground(new RippleDrawable(android.content.res.ColorStateList.valueOf(0x4468f4cf),shape(PANEL,18),null));
                tile.setPadding(dp(8),0,0,0);
                ImageView icon=new ImageView(this); icon.setImageDrawable(e.icon);
                int size=compact?36:54; add(tile,icon,size,size,0);
                LinearLayout copy=row(true);
                TextView name=label(e.name,compact?14:16,WHITE); name.setMaxLines(2); name.setEllipsize(TextUtils.TruncateAt.END);
                copy.addView(name);
                if(!compact)copy.addView(label(e.game()?"Game":"App",12,DIM));
                add(tile,copy,0,-2,1);
                TextView star=label(e.star()?"★":"☆",25,e.star()?MINT:DIM); star.setGravity(Gravity.CENTER);
                star.setContentDescription((e.star()?"Unfavorite ":"Favorite ")+e.name);
                star.setOnClickListener(v->{prefs.edit().putBoolean("fav:"+e.id,!e.star()).apply(); render();});
                add(tile,star,48,52,0);
                tile.setOnClickListener(v->{if(prefs.getBoolean("quick",false))launch(e);else details(e);});
                tile.setOnLongClickListener(v->{details(e);return true;});
                add(line,tile,0,compact?72:100,1);
            }
        }
    }
    void launch(Entry e){
        try{
            startActivity(e.intent);
            prefs.edit().putLong("last:"+e.id,System.currentTimeMillis()).putInt("count:"+e.id,prefs.getInt("count:"+e.id,0)+1).apply();
        }catch(RuntimeException ex){toast("Quest couldn't open "+e.name+". Try the system library.");}
    }
    FrameLayout stage;
    ScrollView page;
    Downloads downloads;
    boolean copying;
    int filesToken;
    void closePage(){
        if(page!=null){stage.removeView(page);page=null;}
        root.setVisibility(View.VISIBLE);
    }
    public void onBackPressed(){
        if(browser!=null)browser.back();
        else if(page!=null)closePage();
        else if(section!=0)select(0);
        else super.onBackPressed();
    }
    LinearLayout panel(String title){
        closePage();
        search.clearFocus();
        ((android.view.inputmethod.InputMethodManager)getSystemService(INPUT_METHOD_SERVICE))
            .hideSoftInputFromWindow(search.getWindowToken(),0);
        root.setVisibility(View.INVISIBLE);
        page=new ScrollView(this);page.setBackgroundColor(BG);
        LinearLayout box=row(true);box.setPadding(dp(20),dp(16),dp(20),dp(20));
        page.addView(box);stage.addView(page);
        LinearLayout nav=row(false);
        add(nav,button("‹  Back",false,this::closePage),-2,48,0);
        add(nav,label("    "+title,17,MINT),0,-2,1);
        add(box,nav,-1,-2,0);
        if(!prefs.getBoolean("still",false)){
            page.setTranslationY(dp(16));page.setAlpha(0);
            page.animate().translationY(0).alpha(1).setDuration(190).start();
        }
        return box;
    }
    LinearLayout banner(){
        LinearLayout hero=row(false);
        GradientDrawable bg=new GradientDrawable(GradientDrawable.Orientation.TL_BR,
            new int[]{0xff253964,0xff163948,0xff112336});
        bg.setCornerRadius(dp(23));bg.setStroke(dp(1),0xff365673);
        hero.setBackground(bg);hero.setPadding(dp(14),dp(18),dp(14),dp(18));
        return hero;
    }
    void details(Entry e){
        LinearLayout box=panel("SIMPL3 VR    /    "+(e.game()?"GAMES":"APPS"));
        LinearLayout hero=banner();
        ImageView art=new ImageView(this);
        Drawable.ConstantState cs=e.icon.getConstantState();
        art.setImageDrawable(cs==null?e.icon:cs.newDrawable(getResources()));
        add(hero,art,86,86,0);
        LinearLayout copy=row(true);
        add(copy,label(e.name,27,WHITE),-1,-2,0);
        String version="",bio="";
        try{
            PackageInfo pkg=getPackageManager().getPackageInfo(e.id,0);
            if(pkg.versionName!=null)version="   •   v"+pkg.versionName;
            CharSequence desc=pkg.applicationInfo.loadDescription(getPackageManager());
            if(desc!=null)bio=desc.toString().trim();
        }catch(Exception ignored){}
        add(copy,label((e.intent.hasCategory(VR)?"VR":"Installed")+version,14,MINT),-1,-2,0);
        add(hero,copy,0,-2,1);add(box,hero,-1,-2,0);
        LinearLayout actions=row(false);
        add(actions,button("▶  Launch",true,()->launch(e)),0,55,1);
        add(actions,button(e.star()?"★  Saved":"☆  Favorite",false,()->{
            prefs.edit().putBoolean("fav:"+e.id,!e.star()).apply();render();details(e);
        }),0,55,1);
        add(box,actions,-1,-2,0);
        add(box,label("ABOUT",13,MINT),-1,28,0);
        add(box,label(bio.isEmpty()?"This app didn't include a description. Search the Meta Store for its listing.":bio,16,WHITE),-1,-2,0);
        add(box,button("Search Meta Store  ↗",false,()->{
            Uri uri=Uri.parse("https://www.meta.com/experiences/search/").buildUpon().appendQueryParameter("q",e.original).build();
            browse(uri.toString());
        }),-1,48,0);
        long last=e.last();
        add(box,label(last==0?"No launches yet":"Last opened   "+java.text.DateFormat.getDateTimeInstance(2,3).format(new Date(last))
                +"   •   "+prefs.getInt("count:"+e.id,0)+" launches since v0.2",14,DIM),-1,-2,0);
        LinearLayout edit=row(false);
        add(edit,button("Rename",false,()->rename(e)),0,50,1);
        add(edit,button(e.game()?"Move to Apps":"Move to Games",false,()->{
            prefs.edit().putBoolean("game:"+e.id,!e.game()).apply();render();details(e);
        }),0,50,1);
        add(box,edit,-1,-2,0);
    }
    void rename(Entry e){
        EditText name=new EditText(this);name.setSingleLine();name.setText(e.name);name.selectAll();
        name.setFilters(new InputFilter[]{new InputFilter.LengthFilter(64)});
        new AlertDialog.Builder(this).setTitle("Library name").setView(name)
          .setPositiveButton("Save",(d,i)->{
              String text=name.getText().toString().trim();
              e.name=text.isEmpty()?e.original:text;
              prefs.edit().putString("title:"+e.id,e.name).apply();render();details(e);
          }).setNeutralButton("Reset",(d,i)->{
              prefs.edit().remove("title:"+e.id).apply();e.name=e.original;render();details(e);
          }).setNegativeButton("Cancel",null).show();
    }
    void settings(){
        LinearLayout box=panel("SETTINGS    /    v0.3.0");
        add(box,button("Join our Discord",true,()->browse(Browser.DISCORD)),-1,52,0);
        TextView mode=button(full()?"Exit fullscreen":"Fullscreen",false,()->{toggleFull();settings();});
        add(box,mode,-1,52,0);
        String[] keys={"compact","intro","updates","quick","still"};
        String[] labels={"Compact library cards","Play startup intro","Check GitHub on opening",
            "Quick launch   •   Hold a card for details","Reduce panel motion"};
        for(int i=0;i<keys.length;i++){
            String key=keys[i]; Switch toggle=new Switch(this);
            toggle.setText(labels[i]);toggle.setTextSize(16);toggle.setTextColor(WHITE);
            toggle.setPadding(dp(16),0,dp(16),0);toggle.setBackground(shape(PANEL,14));
            toggle.setChecked(prefs.getBoolean(key,i==1||i==2));
            toggle.setOnCheckedChangeListener((v,b)->{prefs.edit().putBoolean(key,b).apply();render();});
            add(box,toggle,-1,57,0);
        }
        add(box,button("Check for updates",true,()->check(true)),-1,52,0);
        add(box,button("Replay intro",false,()->Intro.show(stage)),-1,52,0);
        add(box,button("Clear recent activity",false,()->new AlertDialog.Builder(this)
            .setTitle("Clear recent activity?").setMessage("This removes launch dates and counts. Favorites stay saved.")
            .setPositiveButton("Clear",(d,i)->{
                SharedPreferences.Editor edit=prefs.edit();
                for(String k:prefs.getAll().keySet())if(k.startsWith("last:")||k.startsWith("count:"))edit.remove(k);
                edit.apply();render();toast("Recent activity cleared");
            }).setNegativeButton("Cancel",null).show()),-1,52,0);
    }
    void pick(){
        if(copying){toast("A copy is in progress.");return;}
        for(String action:new String[]{Intent.ACTION_OPEN_DOCUMENT,Intent.ACTION_GET_CONTENT}){
            try{
                startActivityForResult(new Intent(action).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"),44);
                return;
            }catch(ActivityNotFoundException ignored){}
        }
        toast("No compatible file picker found on this headset.");
    }
    protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(request==44 && result==RESULT_OK && data!=null && data.getData()!=null){
            select(5); transfer(data.getData(),false);
        }
    }
    void transfer(Uri source,boolean restore){
        if(copying){toast("A copy is in progress.");return;}
        copying=true;render();
        new Thread(()->{
            boolean ok;
            try{downloads.copy(source,restore);ok=true;}catch(Exception ex){ok=false;}
            String message=ok?(restore?"Copy saved to Downloads":"Saved in Downloads/SIMPL3 VR"):"Copy failed. Check free space and file access.";
            runOnUiThread(()->{
                copying=false;
                if(!isDestroyed()){toast(message);if(section==5)render();}
            });
        }).start();
    }
    void files(String q){
        int token=++filesToken;
        status.setText(copying?"Copying…":"Download Storage");
        LinearLayout hero=banner();
        add(hero,label("Keep a local copy in Downloads/SIMPL3 VR. Restore creates another copy in Downloads.",15,WHITE),0,-2,1);
        add(hero,button("+  Save file",true,this::pick),-2,52,0);
        add(body,hero,-1,-2,0);
        new Thread(()->{
            try{
                List<Downloads.Item> saved=downloads.list();
                runOnUiThread(()->{
                    if(token!=filesToken||section!=5||isDestroyed())return;
                    long total=0;int count=0;
                    for(Downloads.Item item:saved){
                        total+=item.bytes;
                        if(!item.name.toLowerCase(Locale.ROOT).contains(q))continue;
                        count++;
                        LinearLayout line=row(false);line.setBackground(shape(PANEL,15));
                        line.setPadding(dp(12),dp(6),dp(6),dp(6));
                        LinearLayout text=row(true);
                        text.addView(label(item.name,16,WHITE));
                        text.addView(label(android.text.format.Formatter.formatFileSize(this,item.bytes),13,DIM));
                        add(line,text,0,-2,1);
                        add(line,button("Restore",true,()->transfer(item.uri,true)),-2,48,0);
                        add(body,line,-1,-2,0);
                    }
                    if(!copying)status.setText(saved.size()+" saved   •   "+android.text.format.Formatter.formatFileSize(this,total));
                    if(count==0)add(body,label(q.isEmpty()?"Choose Save file to add your first download.":"No matching files.",16,DIM),-1,-2,0);
                });
            }catch(Exception ex){runOnUiThread(()->{if(section==5&&token==filesToken)status.setText("Downloads unavailable");});}
        }).start();
    }
    void toast(String msg){Toast.makeText(this,msg,Toast.LENGTH_LONG).show();}
    Browser browser;
    TextView fullscreen;
    boolean receiving;
    boolean full(){return prefs.getBoolean("fullscreen",false);}
    void toggleFull(){prefs.edit().putBoolean("fullscreen",!full()).apply();applyFull();}
    void applyFull(){
        fullscreen.setText(full()?"Exit fullscreen":"Fullscreen");
        if(Build.VERSION.SDK_INT>=30){
            WindowInsetsController controller=getWindow().getInsetsController();
            if(controller!=null){
                controller.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
                if(full())controller.hide(WindowInsets.Type.systemBars());
                else controller.show(WindowInsets.Type.systemBars());
            }
        }else{
            getWindow().getDecorView().setSystemUiVisibility(full()?
                View.SYSTEM_UI_FLAG_FULLSCREEN|View.SYSTEM_UI_FLAG_HIDE_NAVIGATION|View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY:0);
        }
    }
    public void onWindowFocusChanged(boolean focused){
        super.onWindowFocusChanged(focused);
        if(focused&&fullscreen!=null)applyFull();
    }
    void browse(String url){
        try{
            if(browser==null){browser=new Browser(this);stage.addView(browser);}
            if(url!=null)browser.open(url);
        }catch(RuntimeException|LinkageError ex){
            closeBrowser();toast("Android WebView is unavailable on this headset.");
        }
    }
    void closeBrowser(){
        if(browser!=null){stage.removeView(browser);browser.dispose();browser=null;}
    }
    protected void onDestroy(){closeBrowser();super.onDestroy();}
    protected void onPause(){if(browser!=null)browser.web.onPause();super.onPause();}
    void check(boolean manual){
        if(checking||receiving){if(manual)toast("Update in progress…");return;}
        checking=true;
        new Thread(()->{
            try{
                Updates result=Updates.latest();
                runOnUiThread(()->{
                    checking=false;
                    if(isFinishing()||isDestroyed())return;
                    prefs.edit().putLong("check",System.currentTimeMillis()).apply();
                    if(result==null){if(manual)toast("You're up to date.");return;}
                    if(!manual&&!prefs.getBoolean("updates",true))return;
                    new AlertDialog.Builder(this).setTitle("New update available")
                      .setMessage("SIMPL3 VR "+result.tag)
                      .setNegativeButton("Later",null)
                      .setPositiveButton("Download",(d,i)->receive(result)).show();
                });
            }catch(Exception error){runOnUiThread(()->{checking=false;if(manual)toast("Couldn't check GitHub. Try again later.");});}
        }).start();
    }
    void receive(Updates release){
        if(receiving)return;
        receiving=true;
        ProgressBar meter=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);
        meter.setPadding(dp(22),dp(16),dp(22),dp(16));
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Downloading "+release.tag)
            .setView(meter).setNegativeButton("Background",null).show();
        new Thread(()->{
            boolean ok;
            try{
                release.download(getApplicationContext(),p->runOnUiThread(()->{
                    meter.setProgress(p);if(p==100)dialog.setTitle("Verifying APK…");
                }));
                ok=true;
            }catch(Exception ex){ok=false;}
            boolean success=ok;
            runOnUiThread(()->{
                receiving=false;
                if(isDestroyed()||isFinishing())return;
                dialog.dismiss();
                new AlertDialog.Builder(this).setTitle(success?"Update downloaded":"Download failed")
                    .setMessage(success?"Open "+release.name+" in Downloads with your APK installer.":"Couldn't download or verify the APK. Check your connection and available space, then try again.")
                    .setPositiveButton("OK",null).show();
            });
        }).start();
    }
}
