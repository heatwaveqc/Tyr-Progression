package io.github.heatwaveqc.tyr.progression.foundation;

/** Pure bounds for a persistent cooldown and finite post-rescue health. */
public final class LethalRescuePolicy {
    private LethalRescuePolicy(){}
    public static boolean ready(long now,long ready){return now>=0&&ready>=0&&now>=ready;}
    public static double health(double maximum,double fraction){
        if(!Double.isFinite(maximum)||maximum<=0||!Double.isFinite(fraction)||fraction<=0||fraction>1)return 0;
        return Math.min(maximum,Math.max(1,maximum*fraction));
    }
}
