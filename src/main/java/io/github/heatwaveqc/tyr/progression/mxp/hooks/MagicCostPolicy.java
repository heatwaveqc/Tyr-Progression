package io.github.heatwaveqc.tyr.progression.mxp.hooks;

import io.github.heatwaveqc.tyr.progression.runtime.MagicSkillRuntime;
import io.github.heatwaveqc.tyr.progression.data.MagicActionIdentity;
import io.github.heatwaveqc.tyr.progression.foundation.MagicSkillMath;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.fml.ModList;

/** Discount a positive, already quoted expenditure; keep original nominal price for MXP. */
public final class MagicCostPolicy {
    private MagicCostPolicy(){}
    public static int discounted(int original,double fraction){
        return (int)MagicSkillMath.reduce(original,fraction,.95);
    }
    public static int quote(ServerPlayer player,String source,int price){
        return quote(player,source,price,null);
    }
    public static int quote(ServerPlayer player,String source,int price,MagicActionIdentity identity){
        // Managed ANS quotes alone own shared pricing; never discount again at native debit.
        if(io.github.heatwaveqc.tyr.progression.mxp.core.AnsThriftMath.nativeQuoteHeld(source,ModList.get().isLoaded("ars_n_spells")))return price;
        return discounted(price,rate(player,source,identity));
    }

    /** Evaluates one originating school; no other school is added for shared mana. */
    public static double rate(ServerPlayer player,String source){
        return rate(player,source,null);
    }
    public static double rate(ServerPlayer player,String source,MagicActionIdentity identity){
        return MagicSkillRuntime.contribution(player,"magic_cost_discount",source,.95,identity);
    }
}
