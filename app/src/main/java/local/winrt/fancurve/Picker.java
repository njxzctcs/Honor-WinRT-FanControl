package local.winrt.fancurve;

import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.*;
import android.view.*;
import android.widget.*;
import java.util.*;
import java.text.Collator;

public final class Picker extends Activity {
    static final int INK=0xff132e39,MUTED=0xff536c77,GREEN=0xff006d69;
    static final class Item {
        final String pkg,label,search;
        final boolean game;
        Item(String p,String n, boolean g){pkg=p;label=n;game=g;search=(n+" "+p).toLowerCase(Locale.ROOT);}
    }
    final Set<String> chosen=new HashSet<>();
    final ArrayList<Item> shown=new ArrayList<>();
    List<Item> apps=Collections.emptyList();
    EditText query;
    TextView empty,selected;
    Button save;
    boolean ready;
    final BaseAdapter adapter=new BaseAdapter(){
        public int getCount(){return shown.size();}
        public Object getItem(int n){return shown.get(n);}
        public long getItemId(int n){return n;}
        public View getView(int pos,View reuse,ViewGroup parent){
            LinearLayout row=(LinearLayout)reuse;
            if(row==null){
                row=layout(true);row.setPadding(dp(14),dp(11),dp(14),dp(11));
                LinearLayout desc=layout(false);
                row.addView(desc,new LinearLayout.LayoutParams(0,-2,1));
                TextView name=text(desc,"",16,INK);
                name.setMaxLines(2);name.setEllipsize(TextUtils.TruncateAt.END);
                TextView id=text(desc,"",12,MUTED);
                id.setSingleLine();id.setEllipsize(TextUtils.TruncateAt.MIDDLE);
                CheckBox cb=new CheckBox(Picker.this);
                cb.setClickable(false);cb.setFocusable(false);row.addView(cb);
                row.setTag(new View[]{name,id,cb});
            }
            Item item=shown.get(pos);
            View[] views=(View[])row.getTag();
            ((TextView)views[0]).setText(item.label);
            ((TextView)views[1]).setText(item.pkg);
            boolean on=chosen.contains(item.pkg);
            ((CheckBox)views[2]).setChecked(on);
            row.setBackgroundColor(on?0xffdef6ee:0xffffffff);
            return row;
        }
    };
    int dp(int x){return Math.round(x*getResources().getDisplayMetrics().density);}
    LinearLayout layout(boolean horiz){
        LinearLayout l=new LinearLayout(this);l.setOrientation(horiz?0:1);
        if(horiz)l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }
    TextView text(LinearLayout l,String s,int size,int color){
        TextView t=new TextView(this);t.setText(s);t.setTextColor(color);t.setTextSize(size);l.addView(t);return t;
    }
    public void onCreate(Bundle b){
        super.onCreate(b);
        chosen.addAll(Games.list(this));
        if(b!=null){chosen.clear();chosen.addAll(b.getStringArrayList("draft"));}
        LinearLayout page=layout(false);
        page.setPadding(dp(16),dp(12),dp(16),dp(14));
        LinearLayout top=layout(true);page.addView(top);
        TextView heading=text(top,"游戏白名单",23,INK);heading.setTypeface(Typeface.DEFAULT_BOLD);
        heading.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));
        TextView cancel=text(top,"取消",15,GREEN);
        cancel.setPadding(dp(10),dp(12),0,dp(12));cancel.setOnClickListener(v->finish());
        text(page,"勾选需要切换到游戏模式的应用。已选应用排在前面。",13,MUTED);
        query=new EditText(this);query.setSingleLine();query.setHint("搜索应用名称或包名");query.setTextSize(16);
        query.setPadding(dp(10),dp(14),dp(10),dp(14));page.addView(query,new LinearLayout.LayoutParams(-1,-2));
        if(b!=null)query.setText(b.getString("query",""));
        LinearLayout tools=layout(true);page.addView(tools);
        selected=text(tools,"正在读取应用…",13,MUTED);
        selected.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));
        TextView clear=text(tools,"清空选择",14,GREEN);
        clear.setPadding(dp(8),dp(12),0,dp(12));clear.setOnClickListener(v->{chosen.clear();refresh();});
        ListView list=new ListView(this);list.setAdapter(adapter);
        list.setDividerHeight(dp(1));list.setItemsCanFocus(false);
        empty=text(page,"正在加载…",15,MUTED);
        empty.setGravity(Gravity.CENTER);empty.setLayoutParams(new LinearLayout.LayoutParams(-1,0,1));
        list.setEmptyView(empty);
        page.addView(list,new LinearLayout.LayoutParams(-1,0,1));
        list.setOnItemClickListener((p,v,i,id)->{
            String k=shown.get(i).pkg;
            if(!chosen.add(k))chosen.remove(k);
            updateCount();adapter.notifyDataSetChanged();
        });
        query.addTextChangedListener(new TextWatcher(){
            public void beforeTextChanged(CharSequence s,int st,int c,int a){}
            public void onTextChanged(CharSequence s,int st,int bef,int c){}
            public void afterTextChanged(Editable e){refresh();}
        });
        save=new Button(this);save.setTextColor(0xffffffff);save.setTextSize(17);
        GradientDrawable shape=new GradientDrawable();shape.setCornerRadius(dp(15));shape.setColor(GREEN);save.setBackground(shape);
        save.setOnClickListener(v->{
            Device.prefs(this).edit().putStringSet("games",new HashSet<>(chosen)).apply();
            if(Control.active!=null)Control.active.apply(false);
            finish();
        });
        LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(-1,dp(52));bp.topMargin=dp(10);page.addView(save,bp);
        setContentView(page);updateCount();
        Set<String> original=new HashSet<>(chosen);
        new Thread(()->load(original),"launcher-list").start();
    }
    void load(Set<String> original){
        Map<String,Item> found=new HashMap<>();
        PackageManager pm=getPackageManager();
        try{
            Intent launch=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
            for(ResolveInfo ri:pm.queryIntentActivities(launch,0)){
                if(ri.activityInfo==null)continue;
                String p=ri.activityInfo.packageName;
                if(getPackageName().equals(p)||found.containsKey(p))continue;
                try{
                    found.put(p,new Item(p,ri.loadLabel(pm).toString(),ri.activityInfo.applicationInfo.category==ApplicationInfo.CATEGORY_GAME));
                }catch(RuntimeException ignored){}
            }
        }catch(RuntimeException ignored){}
        for(String p:original)if(!found.containsKey(p))found.put(p,new Item(p,"应用不可见或已卸载",false));
        ArrayList<Item> sorted=new ArrayList<>(found.values());
        Collator cmp=Collator.getInstance(Locale.CHINA);
        sorted.sort((a,b)->{
            int order=Boolean.compare(original.contains(b.pkg),original.contains(a.pkg));
            if(order==0)order=Boolean.compare(b.game,a.game);
            return order!=0?order:cmp.compare(a.label,b.label);
        });
        runOnUiThread(()->{if(!isDestroyed()&&!isFinishing()){apps=sorted;ready=true;refresh();}});
    }
    void updateCount(){
        save.setText("保存白名单 · "+chosen.size()+" 个");
        if(ready)selected.setText("已选 "+chosen.size()+" 个    当前显示 "+shown.size()+" 个");
    }
    void refresh(){
        shown.clear();String q=query.getText().toString().trim().toLowerCase(Locale.ROOT);
        for(Item item:apps)if(item.search.contains(q))shown.add(item);
        if(ready)empty.setText(apps.isEmpty()?"未读取到可启动应用":"没有匹配的应用");
        updateCount();adapter.notifyDataSetChanged();
    }
    protected void onSaveInstanceState(Bundle b){
        super.onSaveInstanceState(b);b.putStringArrayList("draft",new ArrayList<>(chosen));b.putString("query",query.getText().toString());
    }
}
