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
    String[] sections={"Library","Games","Apps","Favorites","Recent"};
    String[] sorts={"A – Z","Z – A","Last opened"};
    List<Entry> library=new ArrayList<>();
    class Entry {
        String name,id;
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
        FrameLayout stage=new FrameLayout(this);
        root=row(true); root.setBackgroundColor(BG);
        root.setPadding(dp(14),dp(10),dp(14),dp(8));
        stage.addView(root); setContentView(stage);
        LinearLayout header=row(false);
        add(header,label("SIMPL3 VR",21,MINT),-2,50,0);
        search=new EditText(this);
        search.setHint("Search library"); search.setHintTextColor(DIM); search.setTextColor(WHITE);
        search.setSingleLine(); search.setTextSize(16); search.setBackground(shape(PANEL,16));
        search.setPadding(dp(16),0,dp(12),0);
        add(header,search,0,50,1);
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
        super.onResume(); refresh();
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
                        Entry e=new Entry(); e.id=a.packageName; e.name=info.loadLabel(pm).toString();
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
        section=index; tabs.removeAllViews();
        for(int i=0;i<sections.length;i++){
            final int n=i;
            add(tabs,button(sections[i],section==i,()->select(n)),-2,48,0);
        }
        render();
    }
    void render(){
        body.removeAllViews(); scroll.scrollTo(0,0);
        String q=search.getText().toString().trim().toLowerCase(Locale.ROOT);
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
            String hint=!q.isEmpty()?"No matches. Try another title.":section==3?"Tap ☆ on a title to save it here.":section==4?"Apps you open here will appear in Recent.":"No titles here. Hold a library card to change its category.";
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
                tile.setOnClickListener(v->launch(e));
                tile.setOnLongClickListener(v->{
                    new AlertDialog.Builder(this).setTitle(e.name).setMessage(e.id)
                      .setPositiveButton(e.game()?"Move to Apps":"Move to Games",(d,k)->{
                          prefs.edit().putBoolean("game:"+e.id,!e.game()).apply(); render();
                      }).setNegativeButton("Cancel",null).show(); return true;
                });
                add(line,tile,0,compact?72:100,1);
            }
        }
    }
    void launch(Entry e){
        try{
            startActivity(e.intent);
            prefs.edit().putLong("last:"+e.id,System.currentTimeMillis()).apply();
        }catch(RuntimeException ex){toast("Quest couldn't open "+e.name+". Try the system library.");}
    }
    void settings(){
        String[] keys={"compact","intro","updates"};
        new AlertDialog.Builder(this).setTitle("SIMPL3 VR   /   v0.1.0")
          .setMultiChoiceItems(new String[]{"Compact cards","Play startup intro","Check GitHub on opening"},
            new boolean[]{prefs.getBoolean(keys[0],false),prefs.getBoolean(keys[1],true),prefs.getBoolean(keys[2],true)},
            (d,i,b)->{prefs.edit().putBoolean(keys[i],b).apply();render();})
          .setNeutralButton("Check updates",(d,i)->check(true))
          .setPositiveButton("Done",null).show();
    }
    void toast(String msg){Toast.makeText(this,msg,Toast.LENGTH_LONG).show();}
    void check(boolean manual){
        if(checking){if(manual)toast("Checking GitHub…");return;}
        checking=true;
        new Thread(()->{
            String result=Updates.latest();
            runOnUiThread(()->{
                checking=false;
                if(isFinishing()||isDestroyed())return;
                if(result==null){if(manual)toast("Couldn't check GitHub. Try again later.");return;}
                prefs.edit().putLong("check",System.currentTimeMillis()).apply();
                if(result.isEmpty()){if(manual)toast("No newer stable release found.");return;}
                if(!manual&&!prefs.getBoolean("updates",true))return;
                new AlertDialog.Builder(this).setTitle("SIMPL3 VR "+result+" is available")
                  .setMessage("Open the GitHub release for the new APK and install instructions.")
                  .setNegativeButton("Later",null).setPositiveButton("View release",(d,i)->{
                      try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://github.com/N0VALID/SIMPL3-VR/releases/tag/"+result)));}
                      catch(ActivityNotFoundException ex){toast("Open N0VALID/SIMPL3-VR releases on your PC.");}
                  }).show();
            });
        }).start();
    }
}
