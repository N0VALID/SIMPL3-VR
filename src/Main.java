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
    int panelLight=100;
    void setPanelLight(int level){
        panelLight=Math.max(20,Math.min(100,level));
        prefs.edit().putInt("panelLight",panelLight).apply();
        stage.invalidate();
    }
    public void onCreate(Bundle state){
        prefs=getSharedPreferences("library",0);
        loadTheme();
        super.onCreate(state);
        sort=prefs.getInt("sort",0);
        getWindow().setStatusBarColor(BG); getWindow().setNavigationBarColor(BG);
        downloads=new Downloads(this);
        stage=new FrameLayout(this){
            @Override protected void dispatchDraw(Canvas canvas){
                super.dispatchDraw(canvas);
                // Quest can ignore a window brightness request. Dim the composited
                // launcher surface itself without intercepting any controller input.
                if(panelLight<100)canvas.drawColor(Color.argb((100-panelLight)*255/100,0,0,0));
            }
        };
        root=row(true); root.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{backdrop,BG,BG}));
        root.setPadding(dp(14),dp(10),dp(14),dp(8));
        workspace=new FrameLayout(this);
        workspace.addView(root);
        stage.addView(workspace);
        setContentView(stage);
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
        LinearLayout timeRow=row(false);
        timeRow.addView(clock);
        BatteryWidget battery=new BatteryWidget(this);
        battery.setOnClickListener(v->QuestControls.show(this));
        battery.setTooltipText("Meta settings");
        timeRow.addView(battery);
        brand.addView(timeRow);
        brand.addView(new WeatherWidget(this));
        brand.setOnClickListener(v->{search.setText("");select(0);});
        add(header,brand,-2,-2,0);
        search=new EditText(this);
        search.setHint("Search library"); search.setHintTextColor(DIM); search.setTextColor(WHITE);
        search.setSingleLine(); search.setTextSize(16); search.setBackground(shape(PANEL,16));
        search.setPaddingRelative(dp(14),0,dp(12),0);
        search.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH);
        search.setOnEditorActionListener((v,action,key)->{
            if(action!=android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH)return false;
            hideKeyboard();
            return true;
        });
        ControlIcon.attach(this,search,"Search");
        FrameLayout field=new FrameLayout(this);
        field.addView(search,-1,-1);
        TextView clear=label("×",22,DIM);
        clear.setGravity(Gravity.CENTER);
        clear.setContentDescription("Clear search");
        clear.setVisibility(View.GONE);
        clear.setOnClickListener(v->search.setText(""));
        react(clear);
        field.addView(clear,new FrameLayout.LayoutParams(dp(48),-1,Gravity.END));
        add(header,field,0,50,1);
        notifications=new NoticeCenter(this);
        add(header,notifications,50,50,0);
        TextView more=button("•••",false,this::menu);
        more.setPadding(0,0,0,0);
        more.setTextSize(20);
        more.setLetterSpacing(.08f);
        more.setContentDescription("Quick tools");
        more.setTooltipText("Quick tools");
        add(header,more,50,50,0);
        add(root,header,-1,-2,0);
        // Reflow the controls instead of squeezing the library tabs off a narrow panel.
        LinearLayout nav=new LinearLayout(this){
            @Override protected void onMeasure(int width,int height){
                boolean narrow=MeasureSpec.getSize(width)<dp(660);
                setOrientation(narrow?VERTICAL:HORIZONTAL);
                LinearLayout.LayoutParams tabs=(LinearLayout.LayoutParams)getChildAt(0).getLayoutParams();
                tabs.width=narrow?-1:0;
                tabs.weight=narrow?0:1;
                super.onMeasure(width,height);
            }
        };
        nav.setGravity(Gravity.CENTER_VERTICAL|Gravity.END);
        tabs=row(false);
        HorizontalScrollView strip=new HorizontalScrollView(this);strip.addView(tabs);
        strip.setHorizontalScrollBarEnabled(false);
        add(nav,strip,0,-2,1);
        LinearLayout utilitiesRow=row(false);
        status=label("",13,DIM);
        add(utilitiesRow,status,-2,44,0);
        order=button(sorts[sort]+" ↓",false,()->{
            sort=(sort+1)%3;prefs.edit().putInt("sort",sort).apply();
            order.setText(sorts[sort]+" ↓"); render();appear(body,7);
        });
        order.setBackground(null);order.setTextColor(DIM);
        add(utilitiesRow,order,-2,46,0);
        TextView webKey=button("Browser",false,()->browse(null));
        webKey.setTextColor(ACCENT);
        ControlIcon.attach(this,webKey,"Browser");
        webKey.setCompoundDrawablePadding(dp(5));
        webKey.setPadding(dp(6),0,dp(6),0);
        add(utilitiesRow,webKey,108,46,0);
        HorizontalScrollView utilities=new HorizontalScrollView(this);
        utilities.setHorizontalScrollBarEnabled(false);
        utilities.addView(utilitiesRow);
        nav.addView(utilities,-2,-2);
        add(root,nav,-1,-2,0);
        View divider=new View(this);divider.setBackgroundColor(PANEL);add(root,divider,-1,1,0);
        scroll=new ScrollView(this); body=row(true); scroll.addView(body);
        add(root,scroll,-1,0,1);
        search.addTextChangedListener(new TextWatcher(){
            public void afterTextChanged(Editable e){
                boolean show=e.length()>0;
                if(show!=(clear.getVisibility()==View.VISIBLE)){
                    clear.setVisibility(show?View.VISIBLE:View.GONE);
                    search.setPaddingRelative(dp(14),0,dp(show?48:12),0);
                    if(show)appear(clear,3);
                }
                render();
            }
            public void beforeTextChanged(CharSequence s,int a,int b,int c){}
            public void onTextChanged(CharSequence s,int a,int b,int c){}
        });
        root.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->{if(r-l!=or-ol)render();});
        select(state==null?0:state.getInt("section",0));
        if(state!=null){
            search.setText(state.getString("query",""));
            if(state.getBoolean("themeSwitch")){offeredTag=state.getString("offered");settings();}
        }
        if(this instanceof BrowserWindow)return;
        if(state==null && !full() && getIntent().getBooleanExtra("transition",false)
            && !"Library displayed".equals(VrStatus.store(this).getString("stage",""))){
            toast("VR startup interrupted. See VR startup report in SIMPL3 settings.");
        }
        if(state==null && full())toast("Left stick to move  •  Right stick to turn  •  Y to recenter");
        if(state==null && !getIntent().getBooleanExtra("transition",false) && prefs.getBoolean("intro",true)) Intro.show(stage);
    }
    protected void onResume(){
        super.onResume(); if(windows!=null)windows.resume(); refresh();
        panelLight=Math.max(20,Math.min(100,prefs.getInt("panelLight",100)));
        stage.invalidate();
        foreground=true;
        if(page instanceof RustDeskPanel)((RustDeskPanel)page).refreshClient();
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
        render();
        revealRows(body,0);
    }
    void revealRows(LinearLayout group,int start){
        if(!motion())return;
        // Animate only the first screenful. Searching and scrolling stay immediate.
        for(int i=start;i<Math.min(group.getChildCount(),start+6);i++){
            View row=group.getChildAt(i);
            row.setAlpha(.42f);
            row.setTranslationY(dp(9));
            row.animate().translationY(0).alpha(1).setStartDelay((i-start)*22L)
                .setDuration(185).setInterpolator(new android.view.animation.DecelerateInterpolator()).start();
        }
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
        status.setText(shown.size()+(shown.size()==1?" title":" titles"));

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
        if(browser!=null||updateDialog!=null||tools!=null)return;
        if(e.id.equals(ANDROID_SETTINGS)){
            // Quest may accept a launch request without ever displaying Settings.
            // Use the same App info entry point from both the card and Quick tools.
            systemSettings(e.intent);
            return;
        }
        boolean returnHome=prefs.getBoolean("returnHome",false);
        try{
            if(returnHome){
                // Let Android return to our activity when a compatible title finishes.
                // Some launch modes require their own task. Preserve the original intent.
                Intent stacked=new Intent(e.intent);
                stacked.removeFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
                try{startActivity(stacked);}
                catch(ActivityNotFoundException|SecurityException ex){startActivity(e.intent);}
                closePage();
                search.setText("");
                select(0);
            }else startActivity(e.intent);
            prefs.edit().putLong("last:"+e.id,System.currentTimeMillis()).putInt("count:"+e.id,prefs.getInt("count:"+e.id,0)+1).apply();
        }catch(RuntimeException ex){toast("Quest couldn't open "+e.name+". Try the system library.");}
    }
    FrameLayout stage,workspace;
    ScrollView page;
    Downloads downloads;
    boolean copying;
    int filesToken;
    void closePage(){
        if(page!=null){hideKeyboard();workspace.removeView(page);page=null;}
        root.setVisibility(View.VISIBLE);
    }
    public void onBackPressed(){
        if(updateDialog!=null)dismissUpdate();
        else if(tools!=null)closeTools();
        else if(browser!=null)browser.back();
        else if(page!=null)closePage();
        else if(section!=0)select(0);
        else super.onBackPressed();
    }
    LinearLayout panel(String title){
        closePage();
        hideKeyboard();
        root.setVisibility(View.INVISIBLE);
        page=new ScrollView(this);page.setBackgroundColor(BG);
        LinearLayout box=row(true);box.setPadding(dp(20),dp(16),dp(20),dp(20));
        page.addView(box);workspace.addView(page);
        LinearLayout nav=row(false);
        add(nav,button("‹  Back",false,()->{closePage();appear(root,6);}),-2,48,0);
        add(nav,label("    "+title,17,ACCENT),0,-2,1);
        add(box,nav,-1,-2,0);
        appear(page,12);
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
        if(browser!=null||updateDialog!=null||tools!=null)return;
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
        LinearLayout box=panel("SETTINGS    /    v"+Updates.VERSION);
        themePicker(box);
        add(box,button(modeName(),false,this::toggleFull),-1,50,0);
        if(full())add(box,label("Left stick to move • Right stick to turn or scroll • Y to recenter",14,DIM),-1,-2,0);
        String[] keys={"compact","intro","updates","quick","still","returnHome"};
        String[] labels={"Compact library cards","Play startup intro","Automatic update alerts",
            "Quick launch   •   Hold a card for details","Reduce motion","Return to SIMPL3 after closing a game"};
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
            toggle.setMinimumHeight(dp(57));
            add(box,toggle,-1,-2,0);
            if(key.equals("returnHome"))add(box,label("For games opened here. Quest may take you Home when a game runs separately.",14,DIM),-1,-2,0);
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
                if(!isDestroyed()){notifyUser("Downloads",message);if(section==5)render();}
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
    NoticeCenter notifications;
    TextView notice;
    private final Runnable clearNotice=()->{
        if(notice!=null){stage.removeView(notice);notice=null;}
    };
    void toast(String msg){notifyUser("SIMPL3 VR",msg);}
    void notifyUser(String type,String msg){
        if(isFinishing()||isDestroyed())return;
        notifications.record(type,msg);
        if(notifications.quiet())return;
        alerts.removeCallbacks(clearNotice);
        clearNotice.run();
        notice=label(msg,16,WHITE);
        notice.setGravity(Gravity.CENTER_VERTICAL);
        int size=dp(34);
        Bitmap stamp=Bitmap.createBitmap(size,size,Bitmap.Config.ARGB_8888);
        Canvas badge=new Canvas(stamp);
        Paint ink=new Paint(Paint.ANTI_ALIAS_FLAG);
        ink.setColor(ACCENT);badge.drawCircle(size/2f,size/2f,size/2f,ink);
        ink.setColor(BG);ink.setTextSize(dp(19));ink.setTextAlign(Paint.Align.CENTER);
        ink.setTypeface(Typeface.DEFAULT_BOLD);
        badge.drawText(NoticeCenter.badge(type),size/2f,(size-ink.ascent()-ink.descent())/2f,ink);
        BitmapDrawable mark=new BitmapDrawable(getResources(),stamp);mark.setBounds(0,0,size,size);
        notice.setCompoundDrawablesRelative(mark,null,null,null);notice.setCompoundDrawablePadding(dp(14));
        notice.setContentDescription(type+". "+msg);
        notice.setMaxWidth(dp(510));
        notice.setLineSpacing(dp(2),1f);
        notice.setPadding(dp(18),dp(13),dp(18),dp(13));
        GradientDrawable chip=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{PANEL,backdrop});
        chip.setCornerRadius(dp(21));
        chip.setStroke(dp(1),heroColor);
        notice.setBackground(chip);
        notice.setElevation(dp(6));
        notice.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        notice.setOnClickListener(v->clearNotice.run());
        FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(-2,-2,Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL);
        lp.setMargins(dp(16),dp(12),dp(16),dp(20));
        stage.addView(notice,lp);
        appear(notice,16);
        alerts.postDelayed(clearNotice,Math.max(4200,Math.min(11000,90L*msg.length())));
    }
    Browser browser;
    BrowserWindows windows;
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
    static final String ANDROID_SETTINGS="com.android.settings";
    void systemSettings(){
        systemSettings(null);
    }
    private void systemSettings(Intent launcher){
        LinearLayout box=panel("SYSTEM");
        boolean narrow=getResources().getConfiguration().screenWidthDp<580;
        LinearLayout hero=banner();
        if(narrow)hero.setOrientation(LinearLayout.VERTICAL);
        LinearLayout copy=row(true);
        TextView title=label("Android settings",23,WHITE);
        ControlIcon.attach(this,title,"Android");
        add(copy,title,-1,-2,0);
        TextView hint=label("In App info, choose Open if it’s available. You can also try opening Settings here.",15,DIM);
        hint.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        hint.setLineSpacing(dp(3),1);
        add(copy,hint,-1,-2,0);
        add(hero,copy,narrow?-1:0,-2,narrow?0:1);
        add(hero,button("Open",true,()->openAndroidDirect(hint,launcher)),narrow?-1:138,54,0);
        add(box,hero,-1,-2,0);
        LinearLayout actions=row(narrow);
        add(actions,button("App info",false,()->{
            if(!androidAppInfo()&&!systemLink("systemux://settings","/applications?package="+ANDROID_SETTINGS))
                hint.setText("This headset didn’t open App info. Try Open for Android settings.");
        }),narrow?-1:0,52,narrow?0:1);
        add(actions,button("Quest settings",false,this::questSettings),narrow?-1:0,52,narrow?0:1);
        add(box,actions,-1,-2,0);
        // Only launch during this tap. Returning to SIMPL3 must not reopen App info.
        if(!androidAppInfo())hint.setText("App info didn’t open. Select Open to try Android settings directly.");
    }
    private boolean androidAppInfo(){
        return external(new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package",ANDROID_SETTINGS,null)).setPackage(ANDROID_SETTINGS));
    }
    private void openAndroidDirect(TextView hint,Intent launcher){
        PackageManager pm=getPackageManager();
        // An unscoped ACTION_SETTINGS can silently send people to Quest Settings.
        // Use only launch activities the Android Settings package exposes.
        Intent settings=new Intent(android.provider.Settings.ACTION_SETTINGS).setPackage(ANDROID_SETTINGS);
        try{
            if(launcher!=null&&launcher.getComponent()!=null&&
                ANDROID_SETTINGS.equals(launcher.getComponent().getPackageName())&&external(new Intent(launcher)))return;
            Intent launch=pm.getLaunchIntentForPackage(ANDROID_SETTINGS);
            if(launch!=null&&external(launch))return;
            for(ResolveInfo match:pm.queryIntentActivities(settings,0)){
                if(openAndroidSettings(match.activityInfo,settings))return;
            }
            // Some builds have no launcher icon for the standard Settings activity.
            ComponentName stock=new ComponentName(ANDROID_SETTINGS,ANDROID_SETTINGS+".Settings");
            if(openAndroidSettings(pm.getActivityInfo(stock,0),settings))return;
        }catch(PackageManager.NameNotFoundException|SecurityException unavailable){
            // Package visibility can differ from intent availability.
        }
        if(external(settings))return;
        hint.setText("This headset didn’t allow a direct launch. Try App info and look for Open.");
    }
    private boolean openAndroidSettings(ActivityInfo a,Intent settings){
        return a!=null&&ANDROID_SETTINGS.equals(a.packageName)&&a.exported&&a.enabled&&
            (a.permission==null||checkSelfPermission(a.permission)==PackageManager.PERMISSION_GRANTED)&&
            external(new Intent(settings).setClassName(a.packageName,a.name));
    }
    void questSettings(){
        if(!systemLink("systemux://settings",null))toast("Open Quick Settings from the Quest menu.");
    }
    void rustDesk(){
        if(browser!=null||updateDialog!=null||tools!=null)return;
        closePage();
        hideKeyboard();
        root.setVisibility(View.INVISIBLE);
        page=new RustDeskPanel(this);
        workspace.addView(page);
        appear(page,10);
    }
    ToolSheet tools;
    void menu(){
        if(browser!=null||updateDialog!=null||tools!=null||page!=null)return;
        hideKeyboard();
        clearNotice.run();
        tools=new ToolSheet(this);
        tools.open();
    }
    void closeTools(){
        if(tools==null)return;
        tools.close();
        tools=null;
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
        v.setOnHoverListener((target,event)->{
            if(!motion())return false;
            float scale=event.getActionMasked()==MotionEvent.ACTION_HOVER_EXIT?1f:1.018f;
            target.animate().scaleX(scale).scaleY(scale).setDuration(125).start();return false;
        });
        v.setOnTouchListener((target,event)->{
            int action=event.getActionMasked();
            if(action==MotionEvent.ACTION_MOVE||!motion())return false;
            float scale=action==MotionEvent.ACTION_DOWN?.96f:1f;
            target.animate().scaleX(scale).scaleY(scale).setDuration(95).start();return false;
        });
    }
    private void hideKeyboard(){
        View focus=getCurrentFocus();
        if(focus!=null)focus.clearFocus();
        ((android.view.inputmethod.InputMethodManager)getSystemService(INPUT_METHOD_SERVICE))
            .hideSoftInputFromWindow(stage.getWindowToken(),0);
    }
    void browse(String url){
        if(updateDialog!=null||tools!=null)return;
        try{
            if(browser==null){
                hideKeyboard();
                windows=new BrowserWindows(this);
                browser=windows.first;
                workspace.cancelPendingInputEvents();
                workspace.setVisibility(View.INVISIBLE);
                stage.addView(windows);
                appear(browser,12);
            }
            if(url!=null)browser.open(url);
        }catch(RuntimeException|LinkageError ex){
            closeBrowser();toast("Android WebView is unavailable on this headset.");
        }
    }
    void closeBrowser(){
        if(browser!=null){
            hideKeyboard();
            stage.removeView(windows);
            windows.dispose();
            windows=null;
            browser=null;
            if(this instanceof BrowserWindow){
                if(!isFinishing()&&!isDestroyed()&&!isChangingConfigurations())finishAndRemoveTask();
                return;
            }
            workspace.setVisibility(View.VISIBLE);
            if(page instanceof RustDeskPanel)((RustDeskPanel)page).refreshClient();
        }
    }
    private final Handler alerts=new Handler(Looper.getMainLooper());
    private final Runnable poll=()->check(false);
    private boolean foreground,manualRequested;
    FrameLayout updateDialog;
    private int savedFocusMode;
    private String offeredTag;
    private boolean automatic(){return prefs.getBoolean("updates",true);}
    private void schedule(boolean retry){
        alerts.removeCallbacks(poll);
        if(foreground && automatic())alerts.postDelayed(poll,retry?120000L:900000L);
    }
    protected void onDestroy(){
        alerts.removeCallbacks(poll);
        alerts.removeCallbacks(clearNotice);
        dismissUpdate();
        closeTools();
        closeBrowser();super.onDestroy();
    }
    protected void onPause(){
        foreground=false;
        alerts.removeCallbacks(poll);
        if(windows!=null)windows.pause();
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
        fetchUpdate();
    }
    void fetchUpdate(){
        new Thread(()->{
            try{
                Updates result=Updates.latest();
                runOnUiThread(()->finishCheck(result,false));
            }catch(Exception error){runOnUiThread(()->finishCheck(null,true));}
        },"SIMPL3 release check").start();
    }
    void finishCheck(Updates release,boolean failed){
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
        notifications.record("Updates","SIMPL3 VR "+release.tag+" is available.");
        String detail="SIMPL3 VR "+release.tag;
        if(release.size>0)detail+=String.format(Locale.getDefault(),"    •    %.1f MB",release.size/1e6);
        showUpdate("New update available",detail,null,"Later","Download",()->receive(release));
    }
    void dismissUpdate(){
        if(updateDialog==null)return;
        stage.removeView(updateDialog);
        updateDialog=null;
        ViewGroup content=windows==null?workspace:windows;
        content.setDescendantFocusability(savedFocusMode);
        content.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_AUTO);
        content.setVisibility(View.VISIBLE);
    }
    // Render inside the panel so the notice also appears on Quest's embedded display.
    private TextView showUpdate(String title,String detail,View extra,String cancel,String action,Runnable accept){
        dismissUpdate();
        closeTools();
        clearNotice.run();
        hideKeyboard();
        ViewGroup content=windows==null?workspace:windows;
        savedFocusMode=content.getDescendantFocusability();
        content.setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS);
        content.cancelPendingInputEvents();
        content.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        updateDialog=new FrameLayout(this);
        updateDialog.setBackgroundColor(0xc9000000);
        updateDialog.setClickable(true);
        updateDialog.setFocusableInTouchMode(true);
        updateDialog.setAccessibilityPaneTitle(title);
        updateDialog.setOnGenericMotionListener((v,e)->true);
        ScrollView surface=new ScrollView(this){
            @Override protected void onMeasure(int width,int height){
                super.onMeasure(MeasureSpec.makeMeasureSpec(Math.min(dp(420),MeasureSpec.getSize(width)),MeasureSpec.EXACTLY),height);
            }
        };
        surface.setBackground(shape(PANEL,22));
        LinearLayout box=row(true);
        box.setPadding(dp(18),dp(18),dp(18),dp(16));
        TextView heading=label(title,22,WHITE);
        heading.setAccessibilityHeading(true);
        add(box,heading,-1,-2,0);
        if(detail!=null)add(box,label(detail,16,DIM),-1,-2,0);
        if(extra!=null)add(box,extra,-1,-2,0);
        LinearLayout buttons=row(false);
        buttons.setPadding(0,dp(10),0,0);
        if(cancel!=null)add(buttons,button(cancel,false,this::dismissUpdate),0,50,1);
        if(action!=null)add(buttons,button(action,true,()->{dismissUpdate();accept.run();}),0,50,1);
        box.addView(buttons);
        surface.addView(box);
        FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(-2,-2,Gravity.CENTER);
        lp.setMargins(dp(12),dp(12),dp(12),dp(12));
        updateDialog.addView(surface,lp);
        int at=stage.getChildCount();
        if(at>0 && stage.getChildAt(at-1) instanceof Intro)at--;
        stage.addView(updateDialog,at);
        updateDialog.requestFocus();
        appear(surface,6);
        return heading;
    }
    void downloadRustDesk(){receive(Updates.RUSTDESK);}
    void receive(Updates release){
        if(receiving){toast("An APK download is already in progress.");return;}
        boolean rust=release==Updates.RUSTDESK;
        receiving=true;
        ProgressBar meter=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);
        meter.setPadding(dp(22),dp(16),dp(22),dp(16));
        TextView heading=showUpdate("Downloading "+(rust?"RustDesk":release.tag),null,meter,"Background",null,null);
        new Thread(()->{
            boolean ok;
            try{
                release.download(getApplicationContext(),p->runOnUiThread(()->{
                    meter.setProgress(p);if(p==100)heading.setText("Verifying APK…");
                }));
                ok=true;
            }catch(Exception ex){ok=false;}
            boolean success=ok;
            runOnUiThread(()->{
                receiving=false;
                if(isDestroyed()||isFinishing())return;
                notifications.record(rust?"RustDesk":"Updates",success?release.name+" is ready in Downloads.":"Couldn’t download or verify "+release.name+".");
                showUpdate(success?(rust?"RustDesk downloaded":"Update downloaded"):"Download failed",
                    success?"Open "+release.name+" in Downloads with your APK installer.":"Couldn't download or verify the APK. Check your connection and available space, then try again.",
                    null,"OK",null,null);
            });
        }).start();
    }
}
