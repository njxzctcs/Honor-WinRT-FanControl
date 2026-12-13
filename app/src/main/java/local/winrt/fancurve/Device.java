package local.winrt.fancurve;
import android.content.*;
import android.os.*;
import android.provider.Settings;
import android.content.pm.PackageManager;

final class Device {
    static final String MODE="thermal_fan_set_mode", SPEED="thermal_fan_speed",
      SWITCH="thermal_fan_set_state", RUN="thermal_fan_running_state";
    static final String PERM="android.permission.WRITE_SECURE_SETTINGS";
    static boolean granted(Context c){return c.checkSelfPermission(PERM)==PackageManager.PERMISSION_GRANTED;}
    static int get(Context c,String k){return Settings.Global.getInt(c.getContentResolver(),k,-1);}
    static boolean valid(Context c){
        int m=get(c,MODE),s=get(c,SPEED),w=get(c,SWITCH);
        return "AAK-AN00".equals(Build.MODEL) && (w==0||w==1) && (m==0||m==1) && s>=0 && s<=100;
    }
    static void put(Context c,String k,int n){
        if(!(k.equals(SPEED)?n>=0&&n<=100:(k.equals(SWITCH)||k.equals(MODE))&&(n==0||n==1)))
            throw new IllegalArgumentException("参数超出范围");
        if(get(c,k)==n)return;
        if(!Settings.Global.putInt(c.getContentResolver(),k,n) || get(c,k)!=n)
            throw new IllegalStateException("写入失败 "+k);
    }
    static boolean charging(Context c){
        Intent i=c.registerReceiver(null,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        return i!=null && i.getIntExtra(BatteryManager.EXTRA_PLUGGED,0)!=0 &&
                i.getIntExtra(BatteryManager.EXTRA_STATUS,0)==BatteryManager.BATTERY_STATUS_CHARGING;
    }
    static boolean hold(Context c,boolean game){return prefs(c).getBoolean(Curve.holdKey(game),false)&&charging(c);}
    static int temp(Context c){
        Intent i=c.registerReceiver(null,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        int t=i==null?-999:i.getIntExtra(BatteryManager.EXTRA_TEMPERATURE,-999);
        return t>=-300&&t<=900?t:-999;
    }
    static SharedPreferences prefs(Context c){return c.getSharedPreferences("curve",0);}
    static int[] read(Context c,boolean game){
        int[] a=Curve.defaults(game);
        SharedPreferences settings=prefs(c);
        for(int i=0;i<a.length;i++)
            a[i]=Math.max(Curve.MIN[i], Math.min(Curve.MAX[i],settings.getInt(Curve.key(game,i),a[i])));
        return a;
    }
    static boolean saved(Context c){return prefs(c).contains("oldMode");}
    static void save(Context c){
        if(saved(c))return;
        if(!prefs(c).edit().putInt("oldMode",get(c,MODE)).putInt("oldSpeed",get(c,SPEED))
            .putInt("oldSwitch",get(c,SWITCH)).commit())throw new IllegalStateException("未能保存原设置");
    }
    static void restore(Context c){
        if(!saved(c))return;
        SharedPreferences p=prefs(c);
        int w=p.getInt("oldSwitch",-1);
        if(w==0) put(c,SWITCH,0);
        put(c,SPEED,p.getInt("oldSpeed",-1));
        put(c,MODE,p.getInt("oldMode",-1));
        if(w==1)put(c,SWITCH,1);
        p.edit().remove("oldMode").remove("oldSpeed").remove("oldSwitch").commit();
    }
}
