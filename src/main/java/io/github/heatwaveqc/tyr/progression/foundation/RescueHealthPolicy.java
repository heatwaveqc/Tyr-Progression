package io.github.heatwaveqc.tyr.progression.foundation;

/** Pure missing-health fraction after a confirmed native rescue. No death admission or cost policy. */
public final class RescueHealthPolicy {
    private RescueHealthPolicy(){}
    public static float target(float restored,float maximum,double fraction){
        if(!Float.isFinite(restored)||!Float.isFinite(maximum)||restored<=0||maximum<=restored
            ||!Double.isFinite(fraction)||fraction<=0)return restored;
        return (float)Math.min(maximum,restored+((double)maximum-restored)*Math.min(1,fraction));
    }
}
