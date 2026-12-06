package io.github.heatwaveqc.tyr.progression.foundation;

/** Pure missing-health fraction after a confirmed native rescue. No death admission or cost policy. */
public final class RescueHealthPolicy {
    private RescueHealthPolicy(){}
    /** Fixed legacy duration or explicitly ranked duration; longest live entitlement wins in caller. */
    public static int guardDuration(int fixedTicks,int perRankTicks,int rank){
        if(rank<1||fixedTicks<0||perRankTicks<0)return 0;
        return (int)Math.min(1200,perRankTicks==0?fixedTicks:(long)perRankTicks*rank);
    }
    public static float target(float restored,float maximum,double fraction){
        if(!Float.isFinite(restored)||!Float.isFinite(maximum)||restored<=0||maximum<=restored
            ||!Double.isFinite(fraction)||fraction<=0)return restored;
        return (float)Math.min(maximum,restored+((double)maximum-restored)*Math.min(1,fraction));
    }
}
