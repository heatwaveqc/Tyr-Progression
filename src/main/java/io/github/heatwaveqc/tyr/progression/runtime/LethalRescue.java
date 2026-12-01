package io.github.heatwaveqc.tyr.progression.runtime;

import io.github.heatwaveqc.tyr.progression.core.ProgressionApi;
import io.github.heatwaveqc.tyr.progression.data.MechanicalSpec;
import io.github.heatwaveqc.tyr.progression.foundation.LethalRescuePolicy;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.MxpPlayerPolicy;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageTypes;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import java.nio.charset.StandardCharsets;
import java.util.Comparator;
import java.util.UUID;

/** Last-resort personal rescue only on an otherwise accepted native death.
 * Earlier native totems/rescues retain priority. No new death or boss receipt. */
public final class LethalRescue {
    private LethalRescue(){}
    private static final TagKey<net.minecraft.world.damagesource.DamageType> BYPASS=
        TagKey.create(Registries.DAMAGE_TYPE,ResourceLocation.fromNamespaceAndPath("tyr_progression","lethal_rescue_bypass"));
    public static void register(){NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST,LethalRescue::death);}
    private static String key(String id){
        return "tyr_progression:lethal_rescue/"+UUID.nameUUIDFromBytes(id.getBytes(StandardCharsets.UTF_8));
    }
    private static long ready(ServerPlayer p,String id){
        try{return Long.parseLong(ProgressionApi.mode(p,key(id),"0"));}
        catch(NumberFormatException bad){return Long.MAX_VALUE;}
    }
    private static void death(LivingDeathEvent e){
        if(e.isCanceled()||!(e.getEntity() instanceof ServerPlayer p)||!MxpPlayerPolicy.eligible(p)
            ||p instanceof net.neoforged.neoforge.common.util.FakePlayer||NewbieMode.isNewbie(p)
            ||e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)
            ||e.getSource().is(DamageTypes.FELL_OUT_OF_WORLD)||e.getSource().is(DamageTypes.GENERIC_KILL)
            ||e.getSource().is(BYPASS))return;
        long now=p.server.overworld().getGameTime();
        var a=EffectRuntime.active(p).stream().filter(x->x.effect().type().equals("lethal_rescue")
            &&LethalRescuePolicy.ready(now,ready(p,x.id())))
            .max(Comparator.comparingDouble((EffectRuntime.Active x)->x.effect().amountPerRank()*x.rank())
                .thenComparing(EffectRuntime.Active::id)).orElse(null);
        if(a==null)return;
        double heal=LethalRescuePolicy.health(p.getMaxHealth(),Math.min(1,a.effect().amountPerRank()*a.rank()));
        if(heal<=0)return;
        int cooldown=MechanicalSpec.integer(a.effect().params(),"cooldown_ticks",1200,20,72000);
        if(!ProgressionApi.setMode(p,key(a.id()),Long.toString(now+cooldown)))return;
        p.setHealth((float)heal);
        e.setCanceled(true);
    }
}
