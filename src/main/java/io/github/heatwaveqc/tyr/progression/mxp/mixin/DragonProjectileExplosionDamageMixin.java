package io.github.heatwaveqc.tyr.progression.mxp.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.heatwaveqc.tyr.progression.runtime.forms.DragonSecondaryDamage;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/** Bind the exact native blast source to a synchronous damage-only scope.
 * The native radius, fire, block interaction, calculator and knockback are unchanged. */
@Pseudo
@Mixin(targets="by.dragonsurvivalteam.dragonsurvival.registry.projectile.world_effects.ProjectileExplosionEffect",remap=false)
public abstract class DragonProjectileExplosionDamageMixin {
    @WrapOperation(method="apply(Lnet/minecraft/world/entity/projectile/Projectile;Ljava/lang/Void;I)V",
        at=@At(value="INVOKE",target="Lnet/minecraft/world/level/Level;explode(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/damagesource/DamageSource;Lnet/minecraft/world/level/ExplosionDamageCalculator;DDDFZLnet/minecraft/world/level/Level$ExplosionInteraction;)Lnet/minecraft/world/level/Explosion;"),
        require=0,remap=false)
    private Explosion tyr$nativeBlast(Level world,Entity sourceEntity,DamageSource source,ExplosionDamageCalculator calculator,
        double x,double y,double z,float radius,boolean fire,Level.ExplosionInteraction interaction,Operation<Explosion> original){
        return DragonSecondaryDamage.explosion(source,world,
            ()->original.call(world,sourceEntity,source,calculator,x,y,z,radius,fire,interaction));
    }
}
