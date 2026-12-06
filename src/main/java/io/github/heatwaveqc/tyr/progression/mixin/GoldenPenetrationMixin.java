package io.github.heatwaveqc.tyr.progression.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.heatwaveqc.tyr.progression.runtime.GildedSovereigntyRuntime;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** One native armor input adjustment, not a second hit or armor-attribute mutation. */
@Mixin(LivingEntity.class)
public abstract class GoldenPenetrationMixin {
    @WrapOperation(method="getDamageAfterArmorAbsorb",at=@At(value="INVOKE",target="Lnet/minecraft/world/damagesource/CombatRules;getDamageAfterAbsorb(Lnet/minecraft/world/entity/LivingEntity;FLnet/minecraft/world/damagesource/DamageSource;FF)F"))
    private float tyr$penetration(LivingEntity target,float damage,DamageSource source,float armor,float toughness,Operation<Float> original){
        return original.call(target,damage,source,GildedSovereigntyRuntime.armor(source,target,armor),toughness);
    }
}
