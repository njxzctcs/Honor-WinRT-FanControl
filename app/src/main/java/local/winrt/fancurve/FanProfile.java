package local.winrt.fancurve;

/** Only the shared MagicOS fan slider is controlled, even on multi-fan phones. */
enum FanProfile {
    RT("AAK-AN00","荣耀 WIN RT"),
    WIN("AAP-AN00","荣耀 WIN"),
    WIN2("BRM-AN00","荣耀 WIN2"),
    RT2("BRT-AN00","荣耀 WIN RT2"),
    UNKNOWN("","");

    final String model,name;
    FanProfile(String model,String name){this.model=model;this.name=name;}
    static FanProfile find(String model){
        for(FanProfile p:values())if(p!=UNKNOWN && p.model.equals(model))return p;
        return UNKNOWN;
    }
    boolean experimental(){return this!=UNKNOWN && this!=RT;}
    boolean bootDefault(){return this==RT;}
    String problem(int mode,int speed,int power){
        if(this==UNKNOWN)return "当前机型不在支持列表中";
        if(mode<0||mode>1)return "风扇模式不可读或不兼容";
        if(speed<0||speed>100)return "风扇档位不可读或不兼容";
        if(power<0||power>1)return "风扇开关不可读或不兼容";
        return null;
    }
}
