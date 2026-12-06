package io.github.heatwaveqc.tyr.progression.foundation;

import io.github.heatwaveqc.tyr.progression.model.Definition;
import static io.github.heatwaveqc.tyr.progression.foundation.ParameterValues.*;

/** Configurable native personal-resource healing quote and funded-health bounds. */
public final class ResourceHealingPolicy {
    private ResourceHealingPolicy(){}
    public static final String TYPE="resource_funded_healing";
    public record Spec(String provider,double costPerHp,int intervalTicks,double maximumRate){}
    public static Spec read(Definition.Effect fx){
        if(!fx.selector().matches("[a-z0-9_.-]+:[a-z0-9_./-]+")||
            !fx.attribute().isEmpty()||!fx.damageTag().isEmpty()||
            !Double.isFinite(fx.amountPerRank())||fx.amountPerRank()<=0||fx.amountPerRank()>1000)
            throw new IllegalArgumentException("Healing requires explicit personal resource and positive HP/second");
        var p=fx.params();
        if(!p.containsKey("cost_per_hp"))throw new IllegalArgumentException("Explicit healing cost required");
        return new Spec(fx.selector(),number(p,"cost_per_hp",10,.000001,1_000_000),
            integer(p,"interval_ticks",20,1,1200),number(p,"max_hp_per_second",1000,.000001,1000));
    }
    private static boolean positive(double n){return Double.isFinite(n)&&n>0;}
    public static double pulse(double rate,int interval,double maximum){
        if(!positive(rate)||!positive(maximum)||interval<1||interval>1200)return 0;
        return Math.min(rate,maximum)*interval/20.0;
    }
    /** Round health toward the previous value so native float storage cannot exceed funded HP. */
    public static float target(float health,float maximum,double hp){
        if(!Float.isFinite(health)||!Float.isFinite(maximum)||health<=0||maximum<=health||!positive(hp))return health;
        double wanted=Math.min(maximum,(double)health+hp);
        float target=(float)wanted;
        if(target>wanted)target=Math.nextDown(target);
        return Math.max(health,target);
    }
    /** Never round resource cost up past the missing health or native balance. */
    public static double request(double hp,double cost,double available,double quantum){
        if(!positive(hp)||!positive(cost)||!positive(available)||!Double.isFinite(quantum)||quantum<0)return 0;
        double wanted=Math.min(hp*cost,available);
        if(quantum>0)wanted=Math.floor(wanted/quantum)*quantum;
        return positive(wanted)?Math.min(wanted,available):0;
    }
    public static double fundedHp(double requestedHp,double actualDebit,double cost){
        if(!positive(requestedHp)||!positive(actualDebit)||!positive(cost))return 0;
        return Math.min(requestedHp,actualDebit/cost);
    }
}
