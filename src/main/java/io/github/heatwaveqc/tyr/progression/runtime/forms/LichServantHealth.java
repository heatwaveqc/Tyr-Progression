package io.github.heatwaveqc.tyr.progression.runtime.forms;

import io.github.heatwaveqc.tyr.library.attribute.OwnedAttributeModifiers;
import io.github.heatwaveqc.tyr.library.compat.TickObservationCache;
import io.github.heatwaveqc.tyr.progression.foundation.HealthModifierPolicy;
import io.github.heatwaveqc.tyr.progression.foundation.MagicSkillMath;
import io.github.heatwaveqc.tyr.progression.runtime.EffectRuntime;
import java.util.Map;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/** Reconcile one reserved max-health modifier against verified live undead ownership.
 * Preserve absolute HP and all unrelated attributes; never heal through rank/owner changes. */
public final class LichServantHealth {
    private static final String EFFECT="lich_servant_health";
    private static final ResourceLocation ID=ResourceLocation.fromNamespaceAndPath("tyr_progression","lich_servant_health");
    private static final AttributeModifier.Operation OP=AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL;
    private static final int RECHECK_TICKS=20;
    private static final TickObservationCache<ResourceKey<Level>,Boolean> ACTIVE=new TickObservationCache<>();
    private LichServantHealth(){}
    public static void register(){
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST,LichServantHealth::join);
        NeoForge.EVENT_BUS.addListener(LichServantHealth::tick);
        NeoForge.EVENT_BUS.addListener(LichServantHealth::stopped);
    }
    private static void stopped(ServerStoppedEvent event){ACTIVE.clear();}
    private static void join(EntityJoinLevelEvent event){
        if(event.getEntity() instanceof Mob mob&&event.getLevel() instanceof ServerLevel level)
            reconcile(mob,level);
    }
    private static void tick(EntityTickEvent.Post event){
        if(event.getEntity() instanceof Mob mob&&mob.level() instanceof ServerLevel level&&
            (mob.tickCount==1||Math.floorMod(mob.tickCount,RECHECK_TICKS)==Math.floorMod(mob.getId(),RECHECK_TICKS)))
            reconcile(mob,level);
    }
    private static boolean hasActiveOwner(ServerLevel level){
        // At most one cheap per-level player observation per game tick, never a world entity scan.
        return ACTIVE.observe(level.dimension(),level,level.getGameTime(),()->level.players().stream()
            .anyMatch(p->p.isAlive()&&LichEffects.eligible(p)&&EffectRuntime.hasActive(p,EFFECT)));
    }
    private static void reconcile(Mob mob,ServerLevel level){
        if(!mob.isAlive()||mob.level()!=level||!level.getServer().isSameThread())return;
        var instance=mob.getAttribute(Attributes.MAX_HEALTH);
        if(instance==null)return;
        var old=instance.getModifier(ID);
        // Avoid native owner probes on unrelated mobs when the capability is unused.
        if(old==null&&!hasActiveOwner(level))return;
        ServerPlayer owner=LichServantEffects.owner(mob);
        double desired=owner==null?0:MagicSkillMath.cap(LichServantEffects.rate(owner,EFFECT,mob),1);
        if(old==null&&desired==0)return;
        if(old!=null&&desired!=0&&!OwnedAttributeModifiers.changed(old.amount(),old.operation(),desired,OP))return;
        float before=mob.getHealth();
        // Persistent only to survive vanilla HP deserialization, as with player skill health.
        // Reconcile on join and staggered ticks; invalid ownership/eligibility removes the ID.
        Map<ResourceLocation,AttributeModifier> wanted=desired==0?Map.of():
            Map.of(ID,new AttributeModifier(ID,desired,OP));
        if(OwnedAttributeModifiers.reconcilePermanent(instance,wanted,ID::equals)){
            float target=HealthModifierPolicy.clamp(before,mob.getMaxHealth());
            if(mob.getHealth()!=target)mob.setHealth(target);
        }
    }
}
