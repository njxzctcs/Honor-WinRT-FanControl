package local.winrt.fancurve;

import android.app.AppOpsManager;
import android.app.KeyguardManager;
import android.app.usage.UsageEvents;
import android.app.usage.UsageStatsManager;
import android.content.Context;
import android.os.PowerManager;
import java.util.*;
import static local.winrt.fancurve.Device.prefs;

final class Games {
    private final GameState state=new GameState();
    private long cursor,checkedAt;
    private final UsageEvents.Event event=new UsageEvents.Event();
    private boolean checking;
    long nextCheck(){return checking?Math.max(1L,checkedAt+5000L-android.os.SystemClock.elapsedRealtime()):5000L;}
    static Set<String> list(Context c){return prefs(c).getStringSet("games",Collections.emptySet());}
    static boolean enabled(Context c){return prefs(c).getBoolean("autoGame",true);}
    static boolean fixed(Context c){return prefs(c).getBoolean("gameFixed",false);}
    static int gear(Context c){return Math.max(1,Math.min(100,prefs(c).getInt("gameGear",80)));}
    static boolean access(Context c){
        try{
            return c.getSystemService(AppOpsManager.class).unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,android.os.Process.myUid(),c.getPackageName())==AppOpsManager.MODE_ALLOWED;
        }catch(RuntimeException ignored){return false;}
    }

    private Set<String> lastList=Collections.emptySet();
    private long lastHit=-1;
    private boolean failed;
    String status(){
        if(failed)return "本次识别失败，等待下次复查";
        if(lastHit<0)return "本次运行尚未匹配到游戏";
        long seconds=(android.os.SystemClock.elapsedRealtime()-lastHit)/1000;
        if(seconds<10)return "刚刚匹配到白名单游戏";
        if(seconds<60)return "上次匹配游戏在 "+seconds+" 秒前";
        return "上次匹配游戏在 "+seconds/60+" 分钟前";
    }

    // API 35 added a public package filter. Keep this project buildable with SDK 34.
    private static UsageEvents history(UsageStatsManager manager,long from,long now,Set<String> selected){
        if(android.os.Build.VERSION.SDK_INT>=35){
            try {
                Class<?> query=Class.forName("android.app.usage.UsageEventsQuery");
                Class<?> builder=Class.forName("android.app.usage.UsageEventsQuery$Builder");
                Object b=builder.getConstructor(long.class,long.class).newInstance(from,now);
                builder.getMethod("setPackageNames",String[].class).invoke(b,(Object)selected.toArray(new String[0]));
                builder.getMethod("setEventTypes",int[].class).invoke(b,(Object)new int[]{
                    UsageEvents.Event.ACTIVITY_RESUMED,UsageEvents.Event.ACTIVITY_PAUSED,
                    UsageEvents.Event.ACTIVITY_STOPPED});
                return (UsageEvents)UsageStatsManager.class.getMethod("queryEvents",query)
                    .invoke(manager,builder.getMethod("build").invoke(b));
            }catch(ReflectiveOperationException | RuntimeException ignored){}
        }
        return manager.queryEvents(from,now);
    }
    private boolean clear(){
        checking=false;state.clear();cursor=0;return false;
    }
    boolean current(Context c){
        Set<String> selected=list(c);
        if(!enabled(c)||selected.isEmpty()){lastHit=-1;failed=false;return clear();}
        try {
            if(!access(c)){lastHit=-1;failed=false;return clear();}
            if(!c.getSystemService(PowerManager.class).isInteractive()||
                    c.getSystemService(KeyguardManager.class).isKeyguardLocked()){
                checking=false;
                return false;
            }
            long tick=android.os.SystemClock.elapsedRealtime();
            long now=System.currentTimeMillis();
            if(!selected.equals(lastList)){
                clear();lastList=new HashSet<>(selected);lastHit=-1;
            }
            if(checking && tick-checkedAt<5000L)return state.active(selected,now);
            checkedAt=tick;
            UsageStatsManager manager=c.getSystemService(UsageStatsManager.class);
            boolean rebuild=cursor==0 || cursor>now || now-cursor>120000;
            // Rebuild from events since boot, up to six hours back. During steady
            // use replay a short overlap to include events reported late.
            UsageEvents events=rebuild?history(manager,now-Math.min(tick,21600000L),now,selected):
                    manager.queryEvents(Math.max(0,cursor-15000L),now);
            if(events==null)throw new IllegalStateException();
            if(rebuild)state.clear();
            UsageEvents.Event ev=event;
            while(events.getNextEvent(ev)){
                String pkg=ev.getPackageName();
                if(pkg==null||!selected.contains(pkg))continue;
                switch(ev.getEventType()){
                    case UsageEvents.Event.ACTIVITY_RESUMED:
                        state.resume(pkg,ev.getClassName(),ev.getTimeStamp(),selected);break;
                    case UsageEvents.Event.ACTIVITY_PAUSED:
                    case UsageEvents.Event.ACTIVITY_STOPPED:
                        state.leave(pkg,ev.getClassName(),ev.getTimeStamp(),
                            ev.getEventType()==UsageEvents.Event.ACTIVITY_STOPPED);break;
                }
            }
            cursor=now;
            checking=true;failed=false;
            boolean game=state.active(selected,now);
            if(game)lastHit=tick;
            return game;
        }catch(RuntimeException ignored){
            failed=true;
            // A transient query failure must not cause an immediate mode change.
            if(cursor>0 && Math.abs(System.currentTimeMillis()-cursor)<15000)
                return state.active(selected,System.currentTimeMillis());
            return clear();
        }
    }
}
