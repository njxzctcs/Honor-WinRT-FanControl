package local.winrt.fancurve;
import android.app.*;
import android.content.*;
import android.os.*;
import static local.winrt.fancurve.Device.*;

public final class Control extends Service {
    static Control active;
    static String message="";
    static final String STOP="local.winrt.fancurve.STOP";
    final Handler h=new Handler(Looper.getMainLooper());
    int value=-1;
    final Ramp ramp=new Ramp();
    final Games games=new Games();
    boolean gaming;
    private Curve daily,play;
    private Intent sample;
    private long sampledAt;
    private int lastT=-999,lastRun=-1,lastGear=-1;
    private int bootWait;
    private boolean bootStart;
    private final Runnable begin=()->beginControl();
    void beginControl(){
        if(ended)return;
        try{
            if(!granted(this))throw new IllegalStateException();
            sample=battery(this);sampledAt=SystemClock.elapsedRealtime();
            if(!valid(this)||temp(sample)==-999){
                if(bootStart && bootWait++<6){h.postDelayed(begin,5000);return;}
                throw new IllegalStateException();
            }
            save(this);
            IntentFilter actions=new IntentFilter(Intent.ACTION_BATTERY_CHANGED);
            actions.addAction(Intent.ACTION_SCREEN_OFF);
            actions.addAction(Intent.ACTION_USER_PRESENT);
            actions.addAction(Intent.ACTION_SCREEN_ON);
            registerReceiver(updates,actions,Context.RECEIVER_NOT_EXPORTED);
            registered=true;
            prefs(this).edit().remove("bootStatus").apply();
            loop.run();
        }catch(RuntimeException e){
            if(bootStart)prefs(this).edit().putString("bootStatus","开机初始化失败，请手动启动").apply();
            finishControl("启动失败，请检查权限");
        }
    }
    void schedule(){
        h.removeCallbacks(loop);
        if(ended)return;
        long until=ramp.nextChange-SystemClock.elapsedRealtime();
        boolean awake=getSystemService(PowerManager.class).isInteractive();
        if(!awake){h.postDelayed(loop,30000L);return;}
        long period=games.nextCheck();
        h.postDelayed(loop,until>0?Math.min(period,until):period);
    }
    boolean ended,registered;
    final BroadcastReceiver updates=new BroadcastReceiver(){
        public void onReceive(Context c,Intent event){
            if(ended || active!=Control.this)return;
            if(Intent.ACTION_BATTERY_CHANGED.equals(event.getAction())){
                boolean changed=temp(event)!=temp(sample)||charging(event)!=charging(sample);
                sample=event;sampledAt=SystemClock.elapsedRealtime();
                if(!changed)return;
            }
            apply(false);
        }
    };
    String last="";
    NotificationManager nm;
    final Runnable loop=new Runnable(){public void run(){
        apply(false);

    }};
    public IBinder onBind(Intent i){return null;}
    public void onCreate(){
        super.onCreate();
        nm=getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel("running","曲线控制",NotificationManager.IMPORTANCE_LOW));
    }
    Notification notification(String line){
        int flags=PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE;
        PendingIntent open=PendingIntent.getActivity(this,1,new Intent(this,Main.class),flags);
        PendingIntent stop=PendingIntent.getService(this,2,new Intent(this,Control.class).setAction(STOP),flags);
        return new Notification.Builder(this,"running").setSmallIcon(android.R.drawable.ic_menu_manage)
            .setContentTitle(gaming?(Games.fixed(this)?"游戏模式 · 固定档位":"风扇曲线 · 游戏调速"):"风扇曲线 · 日常调速").setContentText(line).setContentIntent(open)
            .setOngoing(true).setOnlyAlertOnce(true).addAction(android.R.drawable.ic_media_pause,"停止并还原",stop).build();
    }
    public int onStartCommand(Intent intent,int flags,int id){
        if(intent!=null&&STOP.equals(intent.getAction())) {finishControl("");return START_NOT_STICKY;}
        startForeground(8,notification("读取电池温度"));
        if(active==null){
            active=this;message="";
            bootStart=intent!=null&&Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction());
            beginControl();
        }
        return ended?START_NOT_STICKY:START_STICKY;
    }
    void apply(boolean reset){
        if(ended||!registered)return;
        try {
            long now=SystemClock.elapsedRealtime();
            if(sample==null||now-sampledAt>=5000){
                sample=battery(this);sampledAt=now;
            }
            int t=temp(sample);
            if(reset||daily==null){
                daily=new Curve(read(this,false));play=new Curve(read(this,true));
            }
            if(t==-999)throw new IllegalStateException("无法读取电池温度");
            if(value>=0 && (get(this,MODE)!=1 || get(this,SWITCH)!=(value>0?1:0)
                    || (value>0 && get(this,SPEED)!=value))){
                prefs(this).edit().remove("oldMode").remove("oldSpeed").remove("oldSwitch").commit();
                finishControl("检测到外部调整，已停止并保留新设置");
                return;
            }
            boolean previous=gaming;
            gaming=games.current(this);
            int v=gaming&&Games.fixed(this)?ramp.fixed(Games.gear(this),now):
                    ramp.update(gaming?play:daily,t,hold(this,gaming,sample),now,reset||previous!=gaming);
            if(v!=value && v==0){
                put(this,SWITCH,0);put(this,MODE,1);
            } else if(v!=value){
                put(this,SPEED,v);put(this,MODE,1);put(this,SWITCH,1);
            }
            value=v;
            schedule();
            int run=get(this,RUN);
            if(previous==gaming&&t==lastT&&run==lastRun&&v==lastGear)return;
            lastT=t;lastRun=run;lastGear=v;
            String msg=(t/10f)+" ℃   ·   "+(v==0?"低温待机":"目标 "+v+" 档")+
              (run==1?"   ·   运转中":run==0?"   ·   未运转":"   ·   状态未知");
            if(previous!=gaming||!msg.equals(last)){nm.notify(8,notification(msg));last=msg;}
        }catch(RuntimeException e){finishControl("温度或风扇设置异常，调速已停止");}
    }
    void finishControl(String info){
        if(ended)return;
        ended=true;active=null;h.removeCallbacksAndMessages(null);
        if(registered){unregisterReceiver(updates);registered=false;}
        message=info;
        try{restore(this);}catch(RuntimeException e){message="设置未还原，请检查授权并重试";}
        stopForeground(STOP_FOREGROUND_REMOVE);
        stopSelf();
    }
    public void onDestroy(){
        if(!ended)finishControl("服务已停止");
        super.onDestroy();
    }
}


