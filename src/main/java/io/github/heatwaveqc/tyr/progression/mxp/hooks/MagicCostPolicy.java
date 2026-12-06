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

    /** Exact wand spell quote. Goety performs a further native armor multiplier on debit.
     * Never turn a previously positive native payment into a zero payment through rounding. */
    public static int goetyQuote(ServerPlayer player,Object spell,net.minecraft.world.item.ItemStack wand,int price,boolean settlement){
        if(price<=0||spell==null||wand.isEmpty()||!ModList.get().getModContainerById("goety")
            .filter(c->c.getModInfo().getVersion().toString().equals("3.2.3")).isPresent())return price;
        double rate=rate(player,"goety:spell",NativeMagicIdentity.goety(spell,wand));
        if(!settlement)return discounted(price,rate);
        Object multiplier=MxpReflect.staticCall("com.Polarice3.Goety.utils.SEHelper","soulDiscount",player);
        return multiplier instanceof Number n?MagicSkillMath.goetySettlementQuote(price,rate,n.floatValue()):price;
    }

    /** Evaluates one originating school; no other school is added for shared mana. */
    public static double rate(ServerPlayer player,String source){
        return rate(player,source,null);
    }
    public static double rate(ServerPlayer player,String source,MagicActionIdentity identity){
        return MagicSkillRuntime.contribution(player,"magic_cost_discount",source,.95,identity);
    }
}
