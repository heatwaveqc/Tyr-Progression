package io.github.heatwaveqc.tyr.progression.data;

import io.github.heatwaveqc.tyr.progression.core.MutationPowerPolicy;
import io.github.heatwaveqc.tyr.progression.model.Definition;

/** Explicit config opt-in to an ordinary registered MobEffect as an entitlement. */
public final class PermanentBuffSpec {
    private PermanentBuffSpec(){}
    public static final String TYPE="permanent_buff";
    public static void validate(Definition.Effect fx){
        if(!MutationPowerPolicy.validId(fx.params().get("effect")))
            throw new IllegalArgumentException("Permanent buff requires exact registered effect ID");
        if(fx.params().containsKey("duration_ticks") || fx.params().containsKey("interval_ticks"))
            throw new IllegalArgumentException("Permanent buffs have no duration or refresh interval");
        MechanicalSpec.integer(fx.params(),"amplifier",0,0,9);
        if(!Double.isFinite(fx.amountPerRank()) || fx.amountPerRank()<0 || fx.amountPerRank()>9)
            throw new IllegalArgumentException("Invalid permanent buff amplifier increment");
    }
    public static int amplifier(Definition.Effect fx,int rank){
        if(rank<1)return -1;
        return Math.min(9,MechanicalSpec.integer(fx.params(),"amplifier",0,0,9)
            +(int)Math.floor(fx.amountPerRank()*(rank-1)));
    }
}
