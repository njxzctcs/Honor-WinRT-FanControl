package local.winrt.fancurve;

// Temperature is measured in tenths of a degree Celsius. Output is the HONOR slider value.
final class Curve {
    static final int[] DEFAULT = {32, 40, 10, 2, 20, 5, 60};
    static final int[] GAME = {30, 60, 10, 2, 40, 5, 60};
    static int[] defaults(boolean game){return (game?GAME:DEFAULT).clone();}
    static String key(boolean game, int index){return (game?"gameV":"v")+index;}
    static String holdKey(boolean game){return game?"holdGame":"hold";}
    static final int[] MIN = {25, 5, 1, 1, 0, 0, 0}, MAX = {40, 100, 25, 5, 90, 20, 180};
    static final int[] STEP = {1,1,1,1,5,1,5};
    final int start, base, slope, gap, delay, band, minimum;
    Curve(int[] a) {start=a[0];base=a[1];slope=a[2];gap=a[3];
        delay=a[4];band=a[5];minimum=a[6];
    }
    int target(int t, boolean on) {
        if(t <= (start-gap)*10 || (!on && t<start*10)) return 0;
        return Math.min(100, base + (Math.max(0,t-start*10)*slope+5)/10);
    }
    int target(int t,boolean on,boolean hold){
        return Math.max(hold?base:0,target(t,on));
    }
    float full(){return start+(100-base)/(float)slope;}
}
