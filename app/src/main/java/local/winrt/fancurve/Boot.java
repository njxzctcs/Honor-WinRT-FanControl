package local.winrt.fancurve;

import android.content.*;
import static local.winrt.fancurve.Device.*;

public final class Boot extends BroadcastReceiver {
    static boolean enabled(Context c){
        return PROFILE!=FanProfile.UNKNOWN && prefs(c).getBoolean("bootEnabled",PROFILE.bootDefault());
    }
    public void onReceive(Context c,Intent intent){
        if(!Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction()) || !enabled(c) || Control.active!=null)return;
        String issue="系统未允许后台启动，请手动启动曲线控制";
        try{
            if(granted(c)){
                c.startForegroundService(new Intent(c,Control.class).setAction(Intent.ACTION_BOOT_COMPLETED));
                return;
            }
            issue="开机启动缺少 ADB 授权";
        }catch(RuntimeException ignored){}
        prefs(c).edit().putString("bootStatus",issue).apply();
    }
}
