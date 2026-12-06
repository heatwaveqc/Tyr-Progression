package io.github.heatwaveqc.tyr.progression.mxp.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.heatwaveqc.tyr.progression.runtime.forms.DragonSecondaryDamage;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/** Native effect applier attribution is already present on the DamageSource.
 * Preserve status duration, movement calculation, wet/fire and PvP gates. */
@Pseudo
@Mixin(targets={
    "by.dragonsurvivalteam.dragonsurvival.common.effects.BurnEffect",
    "by.dragonsurvivalteam.dragonsurvival.common.effects.DrainEffect"
},remap=false)
public abstract class DragonSecondaryStatusDamageMixin {
    @WrapOperation(method="applyEffectTick(Lnet/minecraft/world/entity/LivingEntity;I)Z",
        at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/LivingEntity;hurt(Lnet/minecraft/world/damagesource/DamageSource;F)Z"),
        require=0,remap=false)
    private boolean tyr$nativeSecondaryDamage(LivingEntity victim,DamageSource source,float amount,Operation<Boolean> original){
        return original.call(victim,source,DragonSecondaryDamage.status(source,victim.level(),amount));
    }
}
