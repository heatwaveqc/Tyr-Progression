package io.github.heatwaveqc.tyr.progression.runtime;

import io.github.heatwaveqc.tyr.progression.foundation.DetectionPolicy;
import io.github.heatwaveqc.tyr.progression.foundation.RetaliationHistory;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

/** Existing progression affinity boundary. #925 must reconcile the shared retaliation provider here. */
final class AffinityRuntime {
    private AffinityRuntime(){}
    private static final RetaliationHistory HISTORY=new RetaliationHistory();
    static void incoming(LivingIncomingDamageEvent e){
        if(e.getSource().getEntity() instanceof ServerPlayer p&&e.getEntity() instanceof Mob mob)
            HISTORY.record(mob.getUUID(),p.getUUID(),p.serverLevel().getGameTime());
    }
    static boolean recent(Mob mob,ServerPlayer p){return HISTORY.recent(mob.getUUID(),p.getUUID(),p.serverLevel().getGameTime());}
    static void tick(ServerPlayer p){if(p.tickCount%200==0)HISTORY.expire(p.serverLevel().getGameTime());}
    static void forget(ServerPlayer p){HISTORY.forget(p.getUUID());}
    static void serverStopped(ServerStoppedEvent e){HISTORY.clear();}

    static void targetChange(ServerPlayer p,LivingChangeTargetEvent event){
        if(!(event.getEntity() instanceof Mob mob)||mob instanceof EnderDragon||mob instanceof WitherBoss||recent(mob,p))return;
        var contributions=new DetectionPolicy.Contributions();
        EffectHandlers.dispatch(p,EffectHandlers.DETECTION,(h,e,r)->h.contributeDetection(p,event,contributions,r));
        double follow=Double.NaN;
        if(contributions.usesNativeRange()&&mob.getAttribute(Attributes.FOLLOW_RANGE)!=null)
            follow=mob.getAttributeValue(Attributes.FOLLOW_RANGE);
        double limit=contributions.limit(follow);
        if(Double.isFinite(limit)&&!p.isCreative()&&!p.isSpectator()&&!NewbieMode.isNewbie(p)
                &&mob.getTarget()!=p&&mob.distanceToSqr(p)>limit*limit){
            event.setNewAboutToBeSetTarget(null);return;
        }
        boolean[] neutral={false};
        EffectHandlers.dispatch(p,EffectHandlers.NEUTRALITY,(h,e,r)->{
            if(!neutral[0])neutral[0]=h.neutralizes(p,event);
        });
        if(neutral[0])event.setNewAboutToBeSetTarget(null);
    }
}
