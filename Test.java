package local.winrt.fancurve;

public class Test {
    static int count;
    static void check(boolean v){ count++; if(!v) throw new AssertionError("check "+count); }
    static final Curve c=new Curve(Curve.DEFAULT);
    static void step(Ramp r,long ms,int t,int expected) {
        int actual=r.update(c,t,false,ms,false);
        if(actual!=expected) throw new AssertionError(ms+" ms at "+t+": expected "+expected+", got "+actual);
        count++;
    }
    public static void main(String[] args){
        check(FanProfile.find("AAK-AN00")==FanProfile.RT);
        check(FanProfile.find("AAP-AN00")==FanProfile.WIN);
        check(FanProfile.find("BRM-AN00")==FanProfile.WIN2);
        check(FanProfile.find("BRT-AN00")==FanProfile.RT2);
        for(String model:new String[]{null,"","BRM-AN01","BRT-AN00-X","brm-an00","WIN2"}){
            FanProfile p=FanProfile.find(model);
            check(p==FanProfile.UNKNOWN && !p.bootDefault() && !p.experimental() && p.problem(1,50,1)!=null);
        }
        for(FanProfile p:new FanProfile[]{FanProfile.RT,FanProfile.WIN,FanProfile.WIN2,FanProfile.RT2}){
            check(p.bootDefault()==(p==FanProfile.RT) && p.experimental()==(p!=FanProfile.RT));
            for(int mode=-1;mode<=2;mode++)for(int speed=-1;speed<=101;speed++)for(int power=-1;power<=2;power++){
                boolean valid=(mode==0||mode==1)&&(power==0||power==1)&&speed>=0&&speed<=100;
                check((p.problem(mode,speed,power)==null)==valid);
            }
        }
        check(c.target(319,false)==0 && c.target(320,false)==40 && c.target(301,true)==40);
        check(c.target(300,true)==0 && c.target(345,false)==65 && c.target(380,true)==100 && c.full()==38);
        check(c.target(260,false,true)==40 && c.target(260,true,false)==0);
        check(c.target(350,true,true)==70 && c.target(390,false,true)==100);
        for(int s=25;s<=40;s++)for(int b=5;b<=100;b+=5)for(int k=1;k<=25;k++) {
            Curve f=new Curve(new int[]{s,b,k,2,20,5,60}); int last=0;
            for(int t=200;t<=600;t++){
                int v=f.target(t,false);check(v>=last&&v<=100);last=v;
            }
        }
        Ramp r=new Ramp();
        step(r,0,350,70);step(r,5000,360,80);step(r,10000,350,80);
        step(r,15000,360,80);check(r.nextChange<0);
        step(r,20000,350,80);step(r,25000,340,80);step(r,30000,340,80);
        step(r,35000,340,80);step(r,39999,340,80);step(r,40000,340,60);
        step(r,41000,344,60);step(r,42000,345,65);
        step(r,43000,341,65);step(r,74000,341,65);
        step(r,75000,378,98);step(r,76000,364,98);
        step(r,76001,380,100);check(r.nextChange<0);
        step(r,80000,300,100);step(r,99000,310,100);step(r,100000,300,100);
        step(r,119999,300,100);step(r,120000,300,0);
        step(r,121000,319,0);step(r,122000,320,40);
        r=new Ramp();
        step(r,0,360,80);step(r,5000,300,80);step(r,25000,300,40);
        check(r.nextChange==60000);step(r,59999,280,40);step(r,60000,300,0);
        check(r.update(c,270,true,62000,false)==40);
        step(r,63000,300,40);step(r,83000,300,40);
        check(r.update(c,270,true,122000,false)==40);
        check(r.nextChange<0);
        step(r,125000,290,40);step(r,145000,290,0);
        Curve raw=new Curve(new int[]{32,40,10,2,0,0,0});
        r=new Ramp();
        for(int t:new int[]{300,320,321,320,360,355,353,300,380,299}){
            int v=r.requested;
            check(r.update(raw,t,false,0,false)==raw.target(t,v>0));
        }
        // Disabling a delay must immediately clear the timer.
        step(r,1000,380,100);step(r,2000,320,100);
        check(r.update(raw,320,false,3000,true)==40 && r.nextChange<0);
        // Minimum run does not delay a rebound, repeated broadcasts do not restart timers.
        r=new Ramp();step(r,0,340,60);step(r,1,280,60);
        step(r,1,280,60);step(r,20001,280,40);step(r,22000,360,80);
        step(r,23000,379,99);step(r,24000,380,100);
        // Band larger than the starting gear must not suppress start or stop.
        Curve wide=new Curve(new int[]{32,5,10,2,0,20,0});
        r=new Ramp();check(r.update(wide,320,false,0,false)==5);
        check(r.update(wide,300,false,1,false)==0);
        GameState front=new GameState();
        java.util.Set<String> selected=new java.util.HashSet<>(java.util.Arrays.asList("a","b"));
        front.resume("x","tool",0,selected);check(!front.active(selected,0));
        front.resume("a","Init",0,selected);
        front.leave("a","Init",20,false);
        front.resume("a","Game",30,selected);
        front.leave("a","Init",40,true);
        check(front.active(selected,50));
        // 09:12:52 game, 09:15:26 floating app, 09:15:28 floating app closes.
        front.resume("x","tool",154000,selected);
        check(front.active(selected,154000));
        front.leave("x","tool",156000,true);
        check(front.active(selected,1322000));
        front.leave("a","Game",1323000,false);
        front.leave("a","Game",1323000,true);
        check(!front.active(selected,1323001));
        front.resume("a","Game",0,selected);
        front.leave("a","Game",5000,false);
        check(front.active(selected,12999));
        check(!front.active(selected,13000));
        front.resume("a","Game",0,selected);
        front.leave("a","Game",2000,false);
        front.resume("a","Game",3000,selected);
        front.leave("a","Game",2000,true);
        check(front.active(selected,15000));
        front.resume("b","Main",16000,selected);
        front.leave("a","Game",17000,true);check(front.active(selected,18000));
        selected.remove("b");check(!front.active(selected,19000));
        front.resume("a","game",0,selected);front.clear();check(!front.active(selected,1));
        r=new Ramp();
        step(r,0,300,0);
        check(r.fixed(80,1000)==80);
        check(r.fixed(80,2000)==80);
        step(r,3000,340,80);
        check(r.nextChange==23000);
        check(r.fixed(65,4000)==65 && r.nextChange<0);
        step(r,5000,390,100);
        check(r.fixed(1,6000)==1);
        check(r.fixed(100,7000)==100);
        step(r,8000,350,100);step(r,28000,350,70);
        check(r.fixed(0,30000)==1 && r.fixed(200,32000)==100);
        int[] game=Curve.defaults(true),daily=Curve.defaults(false);
        check(game[0]==30 && game[1]==60 && game[4]==40 && daily[4]==20);
        game[0]=35;check(Curve.defaults(true)[0]==30&&daily[0]==32);
        check(!Curve.holdKey(true).equals(Curve.holdKey(false)));
        for(int i=0;i<7;i++)check(!Curve.key(true,i).equals(Curve.key(false,i)));
        Curve g=new Curve(Curve.GAME);
        r=new Ramp();
        check(r.update(c,330,false,0,false)==50);
        check(r.update(g,330,false,2000,true)==90);
        check(r.update(g,340,false,4000,false)==100);
        check(r.update(c,340,false,6000,true)==100 && r.nextChange==26000);
        check(r.update(c,340,false,26000,false)==60);
        System.out.println("FanProfile, Curve, Ramp and GameState tests OK: "+count+" checks");
    }
}

