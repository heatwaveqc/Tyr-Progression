package io.github.heatwaveqc.tyr.progression.runtime.capabilities;

import io.github.heatwaveqc.tyr.progression.foundation.WitheringStarePolicy;
import io.github.heatwaveqc.tyr.progression.model.Definition;
import io.github.heatwaveqc.tyr.progression.runtime.EffectHandlers;
import io.github.heatwaveqc.tyr.progression.runtime.Selectors;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

public final class WitheringStareCapability implements EffectHandlers.Capability<WitheringStarePolicy> {
    @Override public WitheringStarePolicy decode(Definition.Effect effect){return WitheringStarePolicy.decode(effect);}
    @Override public EffectHandlers.Handler bind(WitheringStarePolicy policy){return new Bound(policy);}
    private record Bound(WitheringStarePolicy policy) implements EffectHandlers.Handler {
        @Override public void tick(ServerPlayer p,Definition.Effect effect,int rank){
            if(!policy.due(p.tickCount))return;
            var candidates=p.serverLevel().getEntitiesOfClass(LivingEntity.class,
                p.getBoundingBox().inflate(policy.range()),living->
                    living.isAlive()&&living!=p&&!(living instanceof EnderDragon)
                    &&Selectors.entity(policy.selector(),living));
            LivingEntity candidate=null;
            double nearest=policy.initialDistanceSquared();
            for(LivingEntity living:candidates){
                var direction=living.getEyePosition().subtract(p.getEyePosition());
                double dist=direction.lengthSqr();
                if(!WitheringStarePolicy.nearer(dist,nearest)||!p.hasLineOfSight(living))continue;
                if(!WitheringStarePolicy.aimed(p.getLookAngle().dot(direction.normalize())))continue;
                nearest=dist;
                candidate=living;
            }
            if(candidate==null)return;
            if(candidate instanceof WitherBoss){
                // Native damage enforces boss phase and invulnerability.
                candidate.hurt(p.damageSources().magic(),1.0f);
                return;
            }
            boolean applied=candidate.addEffect(new MobEffectInstance(MobEffects.WITHER,50,0),p);
            if(WitheringStarePolicy.fallbackDamage(applied,candidate.getType().is(EntityTypeTags.UNDEAD)))
                candidate.hurt(p.damageSources().magic(),1.0f);
        }
    }
}
