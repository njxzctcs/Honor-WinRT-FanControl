package local.winrt.fancurve;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.view.*;
import android.widget.*;
import android.os.*;
import static local.winrt.fancurve.Device.*;

public final class Main extends Activity {
    final int ink=0xff132e39, muted=0xff526772, green=0xff006d69, white=Color.WHITE;
    final Handler timer=new Handler(Looper.getMainLooper());
    int[] a;
    TextView info,tempView,gear,summary,status,note,notify;
    TextView[] labels=new TextView[Curve.DEFAULT.length];
    SeekBar[] bars=new SeekBar[Curve.DEFAULT.length];
    Button start;
    TextView gameSummary,gameAccess,gameLevel,gameHint,recognition;
    boolean gameTab,changing;
    TextView normalTab,playTab,panelTitle,gearTitle;
    LinearLayout fixedBox,gearBox,panel,smooth;
    Switch enableGame,keep,fixedToggle,auto;
    void styleTab(TextView v,boolean on){
        if(v.getBackground()!=null&&v.isSelected()==on)return;
        v.setTextColor(on?white:muted);
        v.setBackground(box(on?green:0x00000000,13));
        v.setGravity(Gravity.CENTER);
        v.setMinHeight(dp(42));
        v.setSelected(on);
    }
    void loadTab(boolean game,boolean reset){
        changing=true;
        gameTab=game;
        a=reset?Curve.defaults(game):read(this,game);
        for(int i=0;i<a.length;i++)bars[i].setProgress((a[i]-Curve.MIN[i])/Curve.STEP[i]);
        keep.setChecked(!reset&&prefs(this).getBoolean(Curve.holdKey(game),false));
        if(reset&&game){
            fixedToggle.setChecked(false);gameBar.setProgress(79);
            prefs(this).edit().putBoolean("gameFixed",false).putInt("gameGear",80).apply();
        }
        changing=false;
        if(reset)saveAndApply();else render();
    }
    protected void onSaveInstanceState(Bundle b){
        super.onSaveInstanceState(b);b.putBoolean("gameTab",gameTab);
    }
    SeekBar gameBar;
    void updateService(){
        if(Control.active!=null)Control.active.apply(false);
    }
    void openUsage(){
        Intent i=new Intent(android.provider.Settings.ACTION_USAGE_ACCESS_SETTINGS,
                android.net.Uri.parse("package:"+getPackageName()));
        try{startActivity(i);}
        catch(ActivityNotFoundException e){
            try{startActivity(new Intent(android.provider.Settings.ACTION_USAGE_ACCESS_SETTINGS));}
            catch(ActivityNotFoundException missing){
                Toast.makeText(this,"请在系统设置中搜索“使用情况访问权限”",Toast.LENGTH_LONG).show();
            }
        }
    }
    void gamePanel(LinearLayout root){
        LinearLayout card=group(root,false,white,16);
        LinearLayout header=group(card,true,0,0);
        flex(text(header,"游戏模式",18,ink,true));
        enableGame=new Switch(this);
        enableGame.setText("自动切换  ");enableGame.setTextSize(14);enableGame.setTextColor(green);
        enableGame.setChecked(Games.enabled(this));enableGame.setMinHeight(dp(40));
        header.addView(enableGame);
        enableGame.setOnCheckedChangeListener((v,b)->{
            prefs(this).edit().putBoolean("autoGame",b).apply();
            updateService();render();
        });
        LinearLayout choose=group(card,true,0xffe4f5f0,13);
        flex(text(choose,"游戏白名单",16,green,true));
        gameSummary=text(choose,"",14,green,true);
        choose.setOnClickListener(v->{inPicker=true;startActivity(new Intent(this,Picker.class));});
        fixedBox=group(card,false,0,0);
        fixedToggle=new Switch(this);fixedToggle.setText("使用固定档位代替游戏曲线");
        fixedToggle.setTextSize(15);fixedToggle.setTextColor(ink);
        fixedToggle.setChecked(Games.fixed(this));fixedBox.addView(fixedToggle,new LinearLayout.LayoutParams(-1,dp(48)));
        fixedToggle.setOnCheckedChangeListener((btn,on)->{
            if(changing)return;
            prefs(this).edit().putBoolean("gameFixed",on).apply();
            updateService();render();
        });
        gearBox=group(fixedBox,false,0,0);
        LinearLayout speed=group(gearBox,true,0,0);
        flex(text(speed,"游戏固定档位",15,ink,false));
        gameLevel=text(speed,"",16,green,true);
        gameBar=new SeekBar(this);gameBar.setContentDescription("游戏固定档位");
        gameBar.setMax(99);gameBar.setProgress(Games.gear(this)-1);
        gearBox.addView(gameBar,new LinearLayout.LayoutParams(-1,dp(42)));
        gameBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onStartTrackingTouch(SeekBar bar){}
            public void onStopTrackingTouch(SeekBar bar){updateService();}
            public void onProgressChanged(SeekBar bar,int p,boolean user){
                if(user)prefs(Main.this).edit().putInt("gameGear",p+1).apply();
                gameLevel.setText((p+1)+" 档");
            }
        });
        gap(card,8);gameHint=text(card,"",13,muted,false);
        recognition=text(card,"",13,green,true);
        recognition.setPadding(0,dp(7),0,0);
        gameAccess=text(card,"",14,green,true);
        gameAccess.setPadding(0,dp(10),0,dp(4));
        gameAccess.setOnClickListener(v->openUsage());
        gap(root,12);
    }
    Graph graph;
    boolean editing=false, floor;
    int reading=-999;
    int dp(float x){return Math.round(x*getResources().getDisplayMetrics().density);}
    GradientDrawable box(int color,int radius){
        GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;
    }
    LinearLayout group(LinearLayout parent,boolean horizontal,int color,int pad){
        LinearLayout l=new LinearLayout(this);l.setOrientation(horizontal?0:1);
        l.setGravity(Gravity.CENTER_VERTICAL);
        l.setPadding(dp(pad),dp(pad),dp(pad),dp(pad));
        if(color!=0)l.setBackground(box(color,22));
        if(parent!=null)parent.addView(l,new LinearLayout.LayoutParams(-1,-2));
        return l;
    }
    TextView text(LinearLayout parent,String str,int size,int color,boolean bold){
        TextView t=new TextView(this);t.setText(str);t.setTextSize(size);t.setTextColor(color);
        if(bold)t.setTypeface(Typeface.DEFAULT_BOLD);
        parent.addView(t,new LinearLayout.LayoutParams(-2,-2));return t;
    }
    void flex(View v){v.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));}
    void gap(LinearLayout l,int d){l.addView(new View(this),new LinearLayout.LayoutParams(-1,dp(d)));}
    final Runnable refresh=new Runnable(){public void run(){render();timer.postDelayed(this,3000);}};
    public void onCreate(Bundle b){
        super.onCreate(b);gameTab=b!=null&&b.getBoolean("gameTab");a=read(this,gameTab);
        LinearLayout screen=group(null,false,0,0);
        ScrollView sv=new ScrollView(this);
        screen.addView(sv,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout root=group(null,false,0,16);
        sv.addView(root,new ScrollView.LayoutParams(-1,-2));
        LinearLayout head=group(root,true,0,0);
        flex(text(head,"风扇曲线",25,ink,true));status=text(head,"",13,green,true);
        if(PROFILE.experimental()){
            gap(root,6);
            text(root,PROFILE.name+" · 实验性适配（"+Build.MODEL+"）\n"+
                (PROFILE==FanProfile.WIN2?"仅请求系统总档位，不能分别控制两颗风扇。":"尚未实机验证，请先试用。")+
                "请确认风扇响应和停止还原正常后再开启自启。",13,0xff855115,false);
        }
        gap(root,12);
        LinearLayout tabs=group(root,true,0xffdfe9ed,4);
        normalTab=text(tabs,"日常曲线",16,ink,true);flex(normalTab);
        playTab=text(tabs,"游戏曲线",16,ink,true);flex(playTab);
        normalTab.setOnClickListener(v->loadTab(false,false));
        playTab.setOnClickListener(v->loadTab(true,false));
        gap(root,12);
        LinearLayout card=group(root,false,ink,15);
        LinearLayout numbers=group(card,true,0,0);
        LinearLayout left=group(numbers,false,0,0);flex(left);
        LinearLayout right=group(numbers,false,0,0);flex(right);
        text(left,"电池温度",13,0xffbad2da,false);
        gearTitle=text(right,"目标档位",13,0xffbad2da,false);
        tempView=text(left,"—",29,white,true);gear=text(right,"—",29,0xff88f1cd,true);
        info=text(card,"",13,0xffd4e5eb,false);
        gap(card,6);
        graph=new Graph();card.addView(graph,new LinearLayout.LayoutParams(-1,dp(112)));
        summary=text(card,"",13,0xffaaf5dc,false);
        gap(root,12);
        LinearLayout startup=group(root,false,white,13);
        auto=new Switch(this);
        auto.setText("开机自动启动调速");auto.setTextSize(16);auto.setTextColor(ink);
        auto.setChecked(Boot.enabled(this));
        startup.addView(auto,new LinearLayout.LayoutParams(-1,dp(42)));
        TextView hint=text(startup,"",13,muted,false);
        hint.setText(auto.isChecked()?prefs(this).getString("bootStatus","首次解锁后生效。手动停止只影响本次开机。"):"下次开机需手动启动调速。");
        auto.setOnCheckedChangeListener((v,on)->{
            prefs(this).edit().putBoolean("bootEnabled",on).remove("bootStatus").apply();
            hint.setText(on?"首次解锁后生效。手动停止只影响本次开机。":"下次开机需手动启动调速。");
        });
        gap(root,12);
        gamePanel(root);
        panel=group(root,false,white,16);
        LinearLayout row=group(panel,true,0,0);
        panelTitle=text(row,"日常曲线",18,ink,true);flex(panelTitle);
        TextView reset=text(row,"恢复默认",14,green,true);
        reset.setMinHeight(dp(40));reset.setGravity(Gravity.CENTER);
        keep=new Switch(this);
        reset.setOnClickListener(v->loadTab(gameTab,true));
        smooth=group(root,false,white,16);
        LinearLayout.LayoutParams sp=(LinearLayout.LayoutParams)smooth.getLayoutParams();
        sp.topMargin=dp(12);
        text(smooth,"平滑调速",18,ink,true);
        gap(smooth,6);
        text(smooth,"升速无需等待，达到满档温度时直接升到 100 档。",13,muted,false);
        gap(smooth,14);
        String[] names={"开转温度","起始档位","每升高 1 ℃","停转温差","降速延迟","调速死区","最短运行时间"};
        String[] help={"持续需要降速或停转才执行，温度回升后取消等待。",
            "相差小于设定档数时保持原档。启动、停转和满档不受限制。",
            "从启动风扇时算起。低温时先降到起始档，时间到后再停转。"};
        for(int i=0;i<a.length;i++){
            final int k=i;
            LinearLayout section=i<4?panel:smooth;
            LinearLayout r=group(section,true,0,0);
            flex(text(r,names[i],15,ink,false));labels[i]=text(r,"",16,green,true);
            SeekBar s=new SeekBar(this);bars[i]=s;s.setContentDescription(names[i]);
            s.setMax((Curve.MAX[i]-Curve.MIN[i])/Curve.STEP[i]);s.setProgress((a[i]-Curve.MIN[i])/Curve.STEP[i]);
            section.addView(s,new LinearLayout.LayoutParams(-1,dp(40)));
            if(i>=4){
                text(section,help[i-4],13,muted,false);
                if(i<6)gap(section,15);
            }
            s.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
                public void onStartTrackingTouch(SeekBar bar){editing=true;}
                public void onStopTrackingTouch(SeekBar bar){editing=false;saveAndApply();}
                public void onProgressChanged(SeekBar bar,int p,boolean user){
                    if(changing)return;
                    a[k]=p*Curve.STEP[k]+Curve.MIN[k];render();
                    if(user&&!editing)saveAndApply();
                }
            });
        }
        keep.setText("充电保持运转");keep.setTextColor(ink);keep.setTextSize(15);
        keep.setChecked(prefs(this).getBoolean(Curve.holdKey(gameTab),false));
        panel.addView(keep,new LinearLayout.LayoutParams(-1,dp(48)));
        keep.setOnCheckedChangeListener((btn,bOn)->{
            if(!changing)saveAndApply();
        });
        text(panel,"开启后，充电时最低维持起始档，息屏也生效。充满或拔线后，按温度启停。",13,muted,false);
        gap(root,10);
        text(root,"档位对应系统滑块，最高 100 档。息屏、充电和通话时，系统可能限制风扇运行。",13,muted,false);
        notify=text(root,"允许通知，在通知栏查看或停止调速",14,green,true);
        notify.setPadding(0,dp(12),0,dp(12));
        notify.setOnClickListener(v->requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},1));
        LinearLayout footer=group(screen,false,white,14);
        note=text(footer,"",13,muted,false);gap(footer,6);
        start=new Button(this);start.setTextColor(white);start.setTextSize(17);
        start.setOnClickListener(v->toggle());footer.addView(start,new LinearLayout.LayoutParams(-1,dp(52)));
        setContentView(screen);render();
    }
    void saveAndApply(){
        SharedPreferences.Editor edit=prefs(this).edit();
        for(int i=0;i<a.length;i++)edit.putInt(Curve.key(gameTab,i),a[i]);
        edit.putBoolean(Curve.holdKey(gameTab),keep.isChecked()).apply();
        if(Control.active!=null)Control.active.apply(true);
        render();
    }
    void toggle(){
        if(Control.active!=null){Control.active.finishControl("");render();return;}
        if(!granted(this)){
            new AlertDialog.Builder(this).setTitle("需要一次 ADB 授权")
                .setMessage("请在电脑上执行以下命令后返回。应用只调整风扇开关、模式和速度。\n\nadb shell pm grant "+getPackageName()+" "+PERM)
                .setPositiveButton("知道了",null).show();return;
        }
        if(saved(this)){
            try{restore(this);Control.message="";}catch(Exception e){Control.message="还原失败，请手动检查风扇设置";}
            render();return;
        }
        start.setEnabled(false);
        try{startForegroundService(new Intent(this,Control.class));}
        catch(Exception e){Control.message="无法启动，请检查后台运行权限";}
        timer.postDelayed(this::render,350);
    }
    void render(){
        if(changing)return;
        Curve c=new Curve(a);
        Intent sample=battery(this);
        reading=temp(sample);floor=hold(this,gameTab,sample);
        styleTab(normalTab,!gameTab);styleTab(playTab,gameTab);
        panelTitle.setText(gameTab?"游戏参数":"日常参数");
        boolean fixed=gameTab&&fixedToggle.isChecked();
        fixedBox.setVisibility(gameTab?View.VISIBLE:View.GONE);
        gearBox.setVisibility(fixed?View.VISIBLE:View.GONE);
        smooth.setVisibility(fixed?View.GONE:View.VISIBLE);
        panel.setVisibility(fixed?View.GONE:View.VISIBLE);
        Control svc=Control.active;
        String issue=problem(this);
        boolean active=svc!=null, ok=granted(this), valid=issue==null, recover=saved(this)&&!active;
        auto.setEnabled(valid||auto.isChecked());
        boolean game=active&&svc.gaming;
        boolean live=active&&game==gameTab;
        gearTitle.setText(live?"目标档位":"预览档位");
        int count=Games.list(this).size();
        boolean allowed=Games.access(this);
        gameSummary.setText(count==0?"选择应用  ›":"已选 "+count+" 个  ›");
        gameLevel.setText((1+gameBar.getProgress())+" 档");
        gameHint.setText(!Games.enabled(this)?"自动切换已关闭，仅使用日常曲线。":
            count==0?"选择白名单应用后，进入游戏自动切换。上方标签仅用于编辑与预览。":
            !allowed?"授权后可识别前台应用。当前仍按日常曲线调速。":
            Games.fixed(this)?"游戏使用固定档位，不随温度升高。退出游戏后恢复日常曲线。":
            "白名单游戏保持活动时，小窗和悬浮工具不会直接切回日常曲线。");
        boolean tracking=active&&Games.enabled(this)&&allowed&&count>0;
        recognition.setVisibility(tracking?View.VISIBLE:View.GONE);
        if(tracking)recognition.setText(svc.games.status());
        gameAccess.setText(allowed?"使用情况访问权限已开启  ›":"授权识别前台应用  ›");
        int run=get(this,RUN),target=live?svc.value:fixed?Games.gear(this):c.target(reading,false,floor);
        tempView.setText(reading==-999?"—":(reading/10f)+" ℃");
        gear.setText(reading==-999||target<0?"—":target+" 档");
        info.setText((live?(game?"游戏调速":"日常调速"):(gameTab?"游戏预览":"日常预览"))+"    ·    "+(run==1?"风扇运转中":run==0?"风扇未运转":"运行状态未知"));
        status.setText(PROFILE==FanProfile.UNKNOWN?"机型不匹配":!valid?"参数异常":!ok?"等待授权":game?"●  游戏中":active?"●  日常中":"未启动");
        summary.setText((floor?"充电最低 "+c.base+" 档     ":((c.start-c.gap)+" ℃ 停转     "+c.start+" ℃ 开转     "))+
            String.format(java.util.Locale.ROOT,"%.1f ℃ 满档",c.full()));
        if(fixed)summary.setText("游戏固定 "+target+" 档    ·    不跟随温度变化");
        String[] v={a[0]+" ℃",a[1]+" 档","增加 "+a[2]+" 档",a[3]+" ℃",a[4]+" 秒",a[5]+" 档",a[6]+" 秒"};
        for(int i=0;i<a.length;i++)labels[i].setText(v[i]);
        if(live){
            String reason=svc.ramp.reason(SystemClock.elapsedRealtime());
            if(!reason.isEmpty())info.setText(reason+"   ·   "+(run==1?"运转中":run==0?"未运转":"状态未知"));
        }
        graph.invalidate();
        start.setEnabled(valid||active);
        start.setText(active?"停止并还原":!valid?"暂不可用":!ok?"查看授权方式":recover?"还原上次设置":"启动曲线控制");
        if(start.getTag()==null||!Boolean.valueOf(active).equals(start.getTag())){
            start.setTag(active);start.setBackground(box(active?ink:green,15));
        }
        note.setText(!valid?Build.MODEL+" · "+issue+"，已禁止写入":!ok?"需要一次 ADB 授权":!Control.message.isEmpty()?Control.message:
            recover?"上次控制意外中断，请先还原设置":active?(game?"游戏策略生效中":"日常曲线生效中"):"启动后自动匹配前台应用，停止时还原原设置");
        notify.setVisibility(getSystemService(NotificationManager.class).areNotificationsEnabled()?View.GONE:View.VISIBLE);
    }
    // Let Android drop this activity when it has been hidden for a while.
    private final Runnable releaseUi=()->{
        if(Control.active!=null&&!isFinishing()&&!isDestroyed()&&!isChangingConfigurations()&&isTaskRoot()&&!this.inPicker)finish();
    };
    private boolean inPicker;
    protected void onStop(){
        super.onStop();
        if(Control.active!=null&&!inPicker&&!isFinishing()&&!isChangingConfigurations())timer.postDelayed(releaseUi,30000);
    }
    protected void onDestroy(){timer.removeCallbacksAndMessages(null);super.onDestroy();}
    protected void onResume(){super.onResume();inPicker=false;timer.removeCallbacks(releaseUi);refresh.run();}
    protected void onPause(){timer.removeCallbacks(refresh);super.onPause();}
    final class Graph extends View {
        final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        Graph(){super(Main.this);}
        protected void onDraw(Canvas canvas){
            Curve c=new Curve(a);
            float l=dp(29), r=getWidth()-dp(20), b=getHeight()-dp(24), top=dp(12);
            int lo=Math.min(c.start-c.gap-1,28), hi=Math.max(42,c.start+6);
            float dx=(r-l)/(hi-lo),dy=(b-top)/100;
            p.setTextSize(dp(11));p.setTextAlign(Paint.Align.RIGHT);
            for(int v=0;v<=100;v+=50){
                float y=b-v*dy;p.setColor(0xff38535c);p.setStrokeWidth(dp(1));canvas.drawLine(l,y,r,y,p);
                p.setColor(0xffbcd3dc);canvas.drawText(""+v,l-dp(6),y+dp(4),p);
            }
            p.setTextAlign(Paint.Align.CENTER);
            for(int i=0;i<=4;i++){
                int t=lo+Math.round((hi-lo)*i/4f);
                canvas.drawText(t+"°",l+(t-lo)*dx,b+dp(17),p);
            }
            float x=l+(c.start-lo)*dx;
            Path path=new Path();path.moveTo(l,floor?b-c.base*dy:b);path.lineTo(x,floor?b-c.base*dy:b);path.lineTo(x,b-c.base*dy);
            path.lineTo(Math.min(r,l+(c.full()-lo)*dx),b-c.target(hi*10,false)*dy);
            if(c.full()<hi)path.lineTo(r,top);
            boolean fixed=gameTab&&Games.fixed(Main.this);
            boolean live=Control.active!=null&&Control.active.gaming==gameTab;
            if(fixed){
                path.reset();path.moveTo(l,b-Games.gear(Main.this)*dy);path.lineTo(r,b-Games.gear(Main.this)*dy);
            }
            p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(dp(2.5f));p.setColor(0xff88f1cd);canvas.drawPath(path,p);
            p.setStyle(Paint.Style.FILL);
            if(reading>=lo*10&&reading<=hi*10){
                float px=l+(reading/10f-lo)*dx,py=b-(fixed?Games.gear(Main.this):c.target(reading,live&&Control.active.value>0,floor))*dy;
                if(live && Control.active.value>=0){
                    float actual=b-Control.active.value*dy;
                    if(!fixed&&Math.abs(py-actual)>dp(3)){
                        p.setStrokeWidth(dp(1));p.setColor(0xfff7f2d8);canvas.drawLine(px,py,px,actual,p);
                        canvas.drawCircle(px,py,dp(3),p);
                    }
                    py=actual;
                }
                p.setColor(0xffffd48b);canvas.drawCircle(px,py,dp(5),p);
            }
        }
    }
}

