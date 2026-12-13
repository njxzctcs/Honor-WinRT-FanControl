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
    private boolean clear(){
        checking=false;state.clear();cursor=0;return false;
    }
    boolean current(Context c){
        Set<String> selected=list(c);
        if(!enabled(c)||selected.isEmpty())return clear();
        try {
            if(!c.getSystemService(PowerManager.class).isInteractive()||
                    c.getSystemService(KeyguardManager.class).isKeyguardLocked()||!access(c))return clear();
            long tick=android.os.SystemClock.elapsedRealtime();
            if(checking && tick-checkedAt<5000L)return state.active(selected);
            checkedAt=tick;
            long now=System.currentTimeMillis();
            if(cursor==0 || cursor>now || now-cursor>120000){
                state.clear();
                cursor=now-60000;
            }
            UsageEvents events=c.getSystemService(UsageStatsManager.class).queryEvents(cursor,now);
            if(events==null)return clear();
            UsageEvents.Event ev=event;
            while(events.getNextEvent(ev)){
                switch(ev.getEventType()){
                    case UsageEvents.Event.ACTIVITY_RESUMED:
                        state.resume(ev.getPackageName(),selected);break;
                    case UsageEvents.Event.ACTIVITY_PAUSED:
                        state.pause(ev.getPackageName());break;
                    case UsageEvents.Event.SCREEN_NON_INTERACTIVE:
                    case UsageEvents.Event.KEYGUARD_SHOWN:
                        state.clear();break;
                }
            }
            cursor=now-1500;
            checking=true;
            return state.active(selected);
        }catch(RuntimeException ignored){return clear();}
    }
}

