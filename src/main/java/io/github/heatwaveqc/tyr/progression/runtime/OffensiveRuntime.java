package io.github.heatwaveqc.tyr.progression.runtime;

import io.github.heatwaveqc.tyr.progression.data.PathRegistry;
import io.github.heatwaveqc.tyr.progression.foundation.OffensivePolicy;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import java.util.List;

/** Late offensive settlement and temporary mixed legacy post-hit bridge. */
final class OffensiveRuntime {
    private OffensiveRuntime(){}
    static void incoming(ServerPlayer p,LivingIncomingDamageEvent event){
        var settlement=new OffensivePolicy.DamageSettlement();
        EffectHandlers.dispatchLocated(p,EffectHandlers.OFFENSIVE_DAMAGE,(h,a)->{
            if(CombatMatch.match(p,event.getEntity(),event.getSource(),a.effect()))
                settlement.contribute(h.offensiveMultiplier(p,event,a.id(),a.rank()));
        });
        if(settlement.changes())event.setAmount(settlement.amount(event.getAmount()));
    }
    /** Called at the original occurrence position within the positive post-hit traversal.
     * No second eligibility scan: earlier native heal/status writes may alter later conditions.
     * Replace this bridge with a shared post-hit route when its other effects migrate.
     */
    static void creditMatchedHit(ServerPlayer p,LivingDamageEvent.Post event,EffectRuntime.Active active){
        PathRegistry.snapshot().capabilities().dispatchLocated(EffectHandlers.OFFENSIVE_DAMAGE,List.of(active),
            (h,a)->h.creditOffensiveHit(p,event,a.id(),a.rank()));
    }
}
