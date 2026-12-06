package io.github.heatwaveqc.tyr.progression.mixin;

import io.github.heatwaveqc.tyr.progression.runtime.forms.DeathRetribution;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Reject the native hurt call before source bypass rules and hurt side effects.
 * Intentionally no void, genericKill or bypass-invulnerability tag exception. */
@Mixin(LivingEntity.class)
public abstract class DeathRetributionDamageMixin {
    @Inject(method="hurt(Lnet/minecraft/world/damagesource/DamageSource;F)Z",
        at=@At("HEAD"),cancellable=true,require=1)
    private void tyr$retributionImmune(DamageSource source,float amount,CallbackInfoReturnable<Boolean> result){
        if((Object)this instanceof ServerPlayer player&&DeathRetribution.invulnerable(player))
            result.setReturnValue(false);
    }
}
