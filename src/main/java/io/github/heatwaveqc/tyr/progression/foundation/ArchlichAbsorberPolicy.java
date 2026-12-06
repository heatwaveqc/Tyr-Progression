package io.github.heatwaveqc.tyr.progression.foundation;

/** Native work-step and consumed-item yield bounds. Existing soul transfers never receive a yield multiplier. */
public final class ArchlichAbsorberPolicy {
    private ArchlichAbsorberPolicy(){}
    private static double cap(double rate,double max){
        return Double.isFinite(rate)?Math.max(0,Math.min(max,rate)):0;
    }
    public static int steps(double extraRate){
        return 1+(int)Math.floor(cap(extraRate,5));
    }
    public static int itemYield(int nominal,double extraRate){
        double rate=cap(extraRate,1);
        if(nominal<=0||rate==0||nominal>=Integer.MAX_VALUE/2)return nominal;
        return (int)Math.min(Integer.MAX_VALUE/2L,Math.floor(nominal*(1+rate)));
    }
}
