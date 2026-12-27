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
    static final String[] THEMES={"Mono","Mint","Violet","Ember"};
    // Background, card, accent, primary text, secondary text, backdrop, hero.
    static final int[][] COLORS={
        {0xff000000,0xff202020,0xffeeeeee,0xfffafafa,0xffbcbcbc,0xff0b0b0b,0xff383838},
        {0xff090e1b,0xff151e31,0xff68f4cf,0xffeef5ff,0xffa7b7d3,0xff132641,0xff163948},
        {0xff0e0917,0xff221932,0xffd1adff,0xfffaf6ff,0xffc7b7d9,0xff241539,0xff442960},
        {0xff110a08,0xff2a1b18,0xffffac78,0xfffff6ef,0xffdbbcb0,0xff27130d,0xff52271d}
    };
    int theme, BG, PANEL, ACCENT, WHITE, DIM, backdrop,heroColor;
    boolean switching;
    void loadTheme(){
        theme=prefs.getInt("theme",0);
        if(theme<0||theme>=COLORS.length)theme=0;
        int[] p=COLORS[theme];
        BG=p[0];PANEL=p[1];ACCENT=p[2];WHITE=p[3];DIM=p[4];backdrop=p[5];heroColor=p[6];
        int[] styles={R.style.Mono,R.style.Mint,R.style.Violet,R.style.Ember};
        setTheme(styles[theme]);
    }
    void themePicker(LinearLayout box){
        add(box,label("COLOR THEME",13,ACCENT),-1,26,0);
        for(int j=0;j<4;j+=2){
            LinearLayout line=row(false);
            for(int i=j;i<j+2;i++){
                final int index=i;
                int[] colors=COLORS[i];
                boolean selected=index==theme;
                TextView swatch=label((selected?"✓  ":"●  ")+THEMES[i],16,colors[2]);
                swatch.setGravity(Gravity.CENTER);
                swatch.setSelected(selected);
                GradientDrawable card=new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                    new int[]{colors[1],colors[6]});
                card.setCornerRadius(dp(14));
                if(selected)card.setStroke(dp(2),colors[2]);
                swatch.setBackground(card);
                swatch.setOnClickListener(v->{
                    if(selected||switching)return;
                    if(copying||receiving){toast("Finish the transfer before switching themes.");return;}
                    prefs.edit().putInt("theme",index).apply();
                    switching=true;
                    recreate();
                });
                add(line,swatch,0,52,1);
            }
            box.addView(line);
        }
    }
    protected void onSaveInstanceState(Bundle out){
        super.onSaveInstanceState(out);
        out.putBoolean("themeSwitch",switching);
        if(switching)out.putString("offered",offeredTag);
        out.putInt("section",section);
        out.putString("query",search.getText().toString());
    }
    static final String VR="com.oculus.intent.category.VR";
    SharedPreferences prefs;
    LinearLayout root,tabs,body;
    EditText search;
    TextView order,status;
    ScrollView scroll;
    int section,sort,scan;
    boolean checking;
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
        b.setBackground(new RippleDrawable(android.content.res.ColorStateList.valueOf((ACCENT&0xffffff)|0x55000000),
                shape(active?ACCENT:PANEL,14),null));
        react(b);b.setOnClickListener(v->action.run()); return b;
    }
    public void onCreate(Bundle state){
        prefs=getSharedPreferences("library",0);
        loadTheme();
        super.onCreate(state);
        sort=prefs.getInt("sort",0);
        getWindow().setStatusBarColor(BG); getWindow().setNavigationBarColor(BG);
        downloads=new Downloads(this);stage=new FrameLayout(this);
        root=row(true); root.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{backdrop,BG,BG}));
        root.setPadding(dp(14),dp(10),dp(14),dp(8));
        stage.addView(root); setContentView(stage);
        LinearLayout header=row(false);
        LinearLayout brand=row(true);
        TextView home=label("SIMPL3 VR",20,ACCENT);
        home.setLetterSpacing(.05f);
        brand.addView(home);
        TextClock clock=new TextClock(this);
        clock.setFormat12Hour("h:mm a");
        clock.setFormat24Hour("HH:mm");
        clock.setTextSize(14);clock.setTextColor(DIM);
        clock.setTypeface(Typeface.create("sans-serif-medium",0));
        brand.addView(clock);
        brand.setOnClickListener(v->{search.setText("");select(0);});
        add(header,brand,-2,54,0);
        search=new EditText(this);
        search.setHint("Search library"); search.setHintTextColor(DIM); search.setTextColor(WHITE);
        search.setSingleLine(); search.setTextSize(16); search.setBackground(shape(PANEL,16));
        search.setPadding(dp(16),0,dp(12),0);
        add(header,search,0,50,1);
        TextView more=button("Menu  ☰",false,this::menu);
        add(header,more,106,50,0);
        add(root,header,-1,-2,0);
        LinearLayout nav=row(false);
        tabs=row(false);
        HorizontalScrollView strip=new HorizontalScrollView(this);strip.addView(tabs);
        strip.setHorizontalScrollBarEnabled(false);
        add(nav,strip,0,-2,1);
        status=label("",13,DIM);
        add(nav,status,-2,44,0);
        order=button(sorts[sort]+" ↓",false,()->{
            sort=(sort+1)%3;prefs.edit().putInt("sort",sort).apply();
            order.setText(sorts[sort]+" ↓"); render();appear(body,7);
        });
        order.setBackground(null);order.setTextColor(DIM);
        add(nav,order,-2,46,0);
        TextView webKey=button("Browser",false,()->browse(null));
        webKey.setTextColor(ACCENT);
        add(nav,webKey,106,46,0);
        add(root,nav,-1,-2,0);
        View divider=new View(this);divider.setBackgroundColor(PANEL);add(root,divider,-1,1,0);
        scroll=new ScrollView(this); body=row(true); scroll.addView(body);
        add(root,scroll,-1,0,1);
        search.addTextChangedListener(new TextWatcher(){
            public void afterTextChanged(Editable e){render();}
            public void beforeTextChanged(CharSequence s,int a,int b,int c){}
            public void onTextChanged(CharSequence s,int a,int b,int c){}
        });
        root.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->{if(r-l!=or-ol)render();});
        select(state==null?0:state.getInt("section",0));
        if(state!=null){
            search.setText(state.getString("query",""));
            if(state.getBoolean("themeSwitch")){offeredTag=state.getString("offered");settings();}
        }
        if(state==null && !full() && getIntent().getBooleanExtra("transition",false)
            && !"Library displayed".equals(VrStatus.store(this).getString("stage",""))){
            toast("VR startup interrupted. See VR startup report in SIMPL3 settings.");
        }
        if(state==null && !getIntent().getBooleanExtra("transition",false) && prefs.getBoolean("intro",true)) Intro.show(stage);
    }
    protected void onResume(){
        super.onResume(); if(browser!=null&&browser.web.getVisibility()==View.VISIBLE)browser.web.onResume(); refresh();
        foreground=true;
        check(false);
    }
    // Resolve actual artwork, since loadIcon() silently substitutes the
    // Android robot when there is no icon resource in the package.
    Drawable readArtwork(PackageManager pm,ResolveInfo info){
        ActivityInfo activity=info.activityInfo;
        ApplicationInfo app=activity.applicationInfo;
        int[] resources={info.getIconResource(),activity.icon,app.icon,activity.logo,app.logo};
        for(int resource:resources){
            if(resource==0||resource==android.R.drawable.sym_def_app_icon)continue;
            try{
                Drawable icon=pm.getDrawable(app.packageName,resource,app);
                if(icon!=null)return icon;
            }catch(RuntimeException ignored){
                // An unavailable icon should never remove a launchable title.
            }
        }
        return null;
    }
    View artwork(Entry e,int size){
        if(e.icon!=null){
            ImageView view=new ImageView(this);
            Drawable.ConstantState cs=e.icon.getConstantState();
            // Keep the source package's resources for adaptive icons and vectors.
            view.setImageDrawable(cs==null?e.icon:cs.newDrawable());
            return view;
        }
        String initial=e.name.isEmpty()?"?":e.name.substring(0,e.name.offsetByCodePoints(0,1));
        TextView monogram=label(initial.toUpperCase(Locale.ROOT),size/2,DIM);
        monogram.setGravity(Gravity.CENTER);
        monogram.setBackground(shape(heroColor,size/3));
        monogram.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return monogram;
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
                        e.icon=readArtwork(pm,info);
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
        for(int i=0;i<5;i++){
            final int n=i;
            TextView tab=button(sections[i],false,()->select(n));
            tab.setTextColor(section==i?ACCENT:DIM);
            tab.setSelected(section==i);
            tab.setBackground(section==i?shape(PANEL,14):null);
            add(tabs,tab,-2,46,0);
        }
        if(section==5){
            tabs.removeAllViews();
            add(tabs,button("‹  Library",false,()->select(0)),-2,46,0);
            add(tabs,label("Download Storage",16,WHITE),-2,46,0);
        }
        render();appear(body,10);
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
        status.setText(String.valueOf(shown.size()));

        if(shown.isEmpty()){
            String hint=!q.isEmpty()?"No matches. Try another title.":section==3?"Tap ☆ on a title to save it here.":section==4?"Apps you open here will appear in Recent.":"No titles here. Open a title to change its category.";
            add(body,label(hint,16,DIM),-1,-2,0); return;
        }
        List<Entry> withIcons=new ArrayList<>(),withoutIcons=new ArrayList<>();
        for(Entry e:shown){
            if(e.icon==null)withoutIcons.add(e);
            else withIcons.add(e);
        }
        drawCards(withIcons);
        if(!withoutIcons.isEmpty()){
            LinearLayout separator=row(false);
            View dash=new View(this);dash.setBackground(shape(DIM,1));
            add(separator,dash,20,2,0);
            TextView heading=label("Apps without logos",14,DIM);
            heading.setAccessibilityHeading(true);
            add(separator,heading,-2,36,0);
            View rule=new View(this);rule.setBackgroundColor(PANEL);
            add(separator,rule,0,1,1);
            add(separator,label(String.valueOf(withoutIcons.size()),13,DIM),-2,36,0);
            add(body,separator,-1,-2,0);
            drawCards(withoutIcons);
        }
    }
    void drawCards(List<Entry> shown){
        boolean compact=prefs.getBoolean("compact",false);
        int cols=Math.max(1,Math.min(6,(root.getWidth()-dp(36))/dp(compact?191:235)));
        for(int i=0;i<shown.size();i+=cols){
            LinearLayout line=row(false); body.addView(line);
            for(int j=i;j<i+cols;j++){
                if(j>=shown.size()){add(line,new Space(this),0,1,1);continue;}
                Entry e=shown.get(j);
                LinearLayout tile=row(false); tile.setBackground(new RippleDrawable(android.content.res.ColorStateList.valueOf((ACCENT&0xffffff)|0x44000000),shape(PANEL,18),null));
                tile.setPadding(dp(8),0,0,0);
                int size=compact?36:54;add(tile,artwork(e,size),size,size,0);
                LinearLayout copy=row(true);
                TextView name=label(e.name,compact?14:16,WHITE); name.setMaxLines(2); name.setEllipsize(TextUtils.TruncateAt.END);
                copy.addView(name);
                if(!compact)copy.addView(label(e.game()?"Game":"App",12,DIM));
                add(tile,copy,0,-2,1);
                TextView star=label(e.star()?"★":"☆",25,e.star()?ACCENT:DIM); star.setGravity(Gravity.CENTER);
                star.setContentDescription((e.star()?"Unfavorite ":"Favorite ")+e.name);
                star.setOnClickListener(v->{
                    prefs.edit().putBoolean("fav:"+e.id,!e.star()).apply();
                    if(section==3){render();appear(body,5);return;}
                    star.setText(e.star()?"★":"☆");star.setTextColor(e.star()?ACCENT:DIM);
                    star.setContentDescription((e.star()?"Unfavorite ":"Favorite ")+e.name);
                    if(motion()){
                        star.setScaleX(.65f);star.setScaleY(.65f);
                        star.animate().scaleX(1).scaleY(1).setDuration(235)
                            .setInterpolator(new android.view.animation.OvershootInterpolator()).start();
                    }
                });
                add(tile,star,48,52,0);
                react(tile);tile.setOnClickListener(v->{if(prefs.getBoolean("quick",false))launch(e);else details(e);});
                tile.setOnLongClickListener(v->{details(e);return true;});
                add(line,tile,0,compact?72:100,1);
            }
        }
    }
    void launch(Entry e){
        if(e.id.equals("com.android.settings")){systemSettings();return;}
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
        add(nav,button("‹  Back",false,()->{closePage();appear(root,6);}),-2,48,0);
        add(nav,label("    "+title,17,ACCENT),0,-2,1);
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
            new int[]{heroColor,PANEL,backdrop});
        bg.setCornerRadius(dp(23));bg.setStroke(dp(1),(ACCENT&0xffffff)|0x44000000);
        hero.setBackground(bg);hero.setPadding(dp(14),dp(18),dp(14),dp(18));
        return hero;
    }
    void details(Entry e){
        LinearLayout box=panel("SIMPL3 VR    /    "+(e.game()?"GAMES":"APPS"));
        LinearLayout hero=banner();
        add(hero,artwork(e,86),86,86,0);
        LinearLayout copy=row(true);
        add(copy,label(e.name,27,WHITE),-1,-2,0);
        String version="",bio="";
        try{
            PackageInfo pkg=getPackageManager().getPackageInfo(e.id,0);
            if(pkg.versionName!=null)version="   •   v"+pkg.versionName;
            CharSequence desc=pkg.applicationInfo.loadDescription(getPackageManager());
            if(desc!=null)bio=desc.toString().trim();
        }catch(Exception ignored){}
        add(copy,label((e.intent.hasCategory(VR)?"VR":"Installed")+version,14,ACCENT),-1,-2,0);
        add(hero,copy,0,-2,1);add(box,hero,-1,-2,0);
        LinearLayout actions=row(false);
        add(actions,button("▶  Launch",true,()->launch(e)),0,55,1);
        add(actions,button(e.star()?"★  Saved":"☆  Favorite",false,()->{
            prefs.edit().putBoolean("fav:"+e.id,!e.star()).apply();render();details(e);
        }),0,55,1);
        add(box,actions,-1,-2,0);
        add(box,label("ABOUT",13,ACCENT),-1,28,0);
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
        LinearLayout box=panel("SETTINGS    /    v0.5.0");
        themePicker(box);
        add(box,button(modeName(),false,this::toggleFull),-1,50,0);
        String[] keys={"compact","intro","updates","quick","still"};
        String[] labels={"Compact library cards","Play startup intro","Automatic update alerts",
            "Quick launch   •   Hold a card for details","Reduce motion"};
        for(int i=0;i<keys.length;i++){
            String key=keys[i]; Switch toggle=new Switch(this);
            toggle.setText(labels[i]);toggle.setTextSize(16);toggle.setTextColor(WHITE);
            toggle.setPadding(dp(16),0,dp(16),0);toggle.setBackground(shape(PANEL,14));
            toggle.setChecked(prefs.getBoolean(key,i==1||i==2));
            toggle.setOnCheckedChangeListener((v,b)->{
                prefs.edit().putBoolean(key,b).apply();
                if(key.equals("updates")){
                    alerts.removeCallbacks(poll);
                    if(b){offeredTag=null;check(false);}
                }
                render();
            });
            add(box,toggle,-1,57,0);
        }
        add(box,button("Check for updates",true,()->check(true)),-1,52,0);
        if(VrStatus.store(this).contains("stage")){
            add(box,button("VR startup report",false,()->new AlertDialog.Builder(this)
                .setTitle("Last VR launch").setMessage(VrStatus.report(this))
                .setPositiveButton("Done",null).show()),-1,52,0);
        }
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
        status.setText(copying?"Copying…":"");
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
    boolean receiving;
    boolean full(){return this instanceof SpatialPanel;}
    String modeName(){return full()?"Return to Home panel":"Enter immersive VR";}
    void toggleFull(){
        if(receiving||copying){toast("Finish the transfer before changing modes.");return;}
        try{
            if(full()){
                if(!Immersive.leave())toast("Reopen SIMPL3 VR from Home.");
            }else{
                VrStatus.begin(this);
                Intent vr=new Intent(this,Immersive.class).setAction(Intent.ACTION_MAIN)
                    .addCategory(VR).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(vr);
                finishAndRemoveTask();
            }
        }catch(RuntimeException|LinkageError e){
            VrStatus.failure(this,e);
            toast("Quest couldn't switch modes. See VR startup report in SIMPL3 settings.");
        }
    }
    boolean external(Intent intent){
        if(intent==null)return false;
        try{
            startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            return true;
        }catch(ActivityNotFoundException|SecurityException e){return false;}
    }
    boolean systemLink(String link,String uri){
        Intent intent=new Intent(Intent.ACTION_VIEW,Uri.parse(link))
            .setClassName("com.oculus.vrshell","com.oculus.vrshell.MainActivity");
        if(uri!=null)intent.putExtra("uri",uri);
        return external(intent);
    }
    void discord(){
        if(systemLink("systemux://browser",Browser.DISCORD))return;
        Intent web=new Intent(Intent.ACTION_VIEW,Uri.parse(Browser.DISCORD)).addCategory(Intent.CATEGORY_BROWSABLE);
        if(!external(web.setPackage("com.oculus.browser"))&&!external(web.setPackage(null)))
            toast("No external browser available.");
    }
    void systemSettings(){
        String action=android.provider.Settings.ACTION_SETTINGS;
        if(external(new Intent(action).setPackage("com.android.settings")))return;
        if(external(new Intent(action)))return;
        if(!systemLink("systemux://settings",null))
            toast("System settings unavailable. Open Quick Settings from the Quest menu.");
    }
    void menu(){
        new AlertDialog.Builder(this).setItems(new String[]{
            modeName(),"Download Storage","Android settings","SIMPL3 settings","Join our Discord","Refresh library"
        },(d,i)->{
            switch(i){
                case 0:toggleFull();break;
                case 1:select(5);break;
                case 2:systemSettings();break;
                case 3:settings();break;
                case 4:discord();break;
                case 5:refresh();break;
            }
        }).show();
    }
    boolean motion(){return !prefs.getBoolean("still",false)&&android.animation.ValueAnimator.areAnimatorsEnabled();}
    void appear(View v,int offset){
        if(!motion())return;
        v.animate().cancel();
        v.setAlpha(.35f);v.setTranslationY(dp(offset));
        v.animate().translationY(0).alpha(1).setDuration(190)
            .setInterpolator(new android.view.animation.DecelerateInterpolator()).start();
    }
    void react(View v){
        if(!motion())return;
        v.setOnHoverListener((target,event)->{
            float scale=event.getActionMasked()==MotionEvent.ACTION_HOVER_EXIT?1f:1.018f;
            target.animate().scaleX(scale).scaleY(scale).setDuration(125).start();return false;
        });
        v.setOnTouchListener((target,event)->{
            int action=event.getActionMasked();
            if(action==MotionEvent.ACTION_MOVE)return false;
            float scale=action==MotionEvent.ACTION_DOWN?.96f:1f;
            target.animate().scaleX(scale).scaleY(scale).setDuration(95).start();return false;
        });
    }
    void browse(String url){
        try{
            if(browser==null){browser=new Browser(this);stage.addView(browser);appear(browser,12);}
            if(url!=null)browser.open(url);
        }catch(RuntimeException|LinkageError ex){
            closeBrowser();toast("Android WebView is unavailable on this headset.");
        }
    }
    void closeBrowser(){
        if(browser!=null){stage.removeView(browser);browser.dispose();browser=null;}
    }
    private final Handler alerts=new Handler(Looper.getMainLooper());
    private final Runnable poll=()->check(false);
    private boolean foreground,manualRequested;
    private AlertDialog updateDialog;
    private String offeredTag;
    private boolean automatic(){return prefs.getBoolean("updates",true);}
    private void schedule(boolean retry){
        alerts.removeCallbacks(poll);
        if(foreground && automatic())alerts.postDelayed(poll,retry?120000L:900000L);
    }
    protected void onDestroy(){
        alerts.removeCallbacks(poll);
        if(updateDialog!=null)updateDialog.dismiss();
        closeBrowser();super.onDestroy();
    }
    protected void onPause(){
        foreground=false;
        alerts.removeCallbacks(poll);
        if(browser!=null)browser.web.onPause();
        super.onPause();
    }
    protected void onStop(){
        super.onStop();
        if(!isChangingConfigurations() && updateDialog==null)offeredTag=null;
    }
    void check(boolean manual){
        if(!foreground || (!manual&&!automatic()))return;
        if(receiving||updateDialog!=null){
            if(manual)toast("Update in progress…");
            schedule(false);return;
        }
        manualRequested|=manual;
        if(checking)return;
        checking=true;
        alerts.removeCallbacks(poll);
        new Thread(()->{
            try{
                Updates result=Updates.latest();
                runOnUiThread(()->finishCheck(result,false));
            }catch(Exception error){runOnUiThread(()->finishCheck(null,true));}
        },"SIMPL3 release check").start();
    }
    private void finishCheck(Updates release,boolean failed){
        checking=false;
        boolean manual=manualRequested;
        manualRequested=false;
        if(!foreground||isFinishing()||isDestroyed())return;
        schedule(failed);
        if(!manual&&!automatic())return;
        if(failed){if(manual)toast("Couldn't check GitHub. Try again later.");return;}
        if(release==null){if(manual)toast("You're up to date.");return;}
        if(updateDialog!=null||receiving||(!manual&&release.tag.equals(offeredTag)))return;
        offeredTag=release.tag;
        updateDialog=new AlertDialog.Builder(this).setTitle("New update available")
            .setMessage("SIMPL3 VR "+release.tag)
            .setNegativeButton("Later",null)
            .setPositiveButton("Download",(d,i)->receive(release))
            .setOnDismissListener(d->updateDialog=null).create();
        updateDialog.show();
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
