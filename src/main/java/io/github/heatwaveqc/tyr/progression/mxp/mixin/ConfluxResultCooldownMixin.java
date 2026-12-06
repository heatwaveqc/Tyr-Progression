package io.github.heatwaveqc.tyr.progression.mxp.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.NativeSpellTiming;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/** The native result commit owns the duration, deduplication, acknowledgement and storage. */
@Pseudo
@Mixin(targets="dev.arsconflux.api.casting.PersistentCooldowns$Namespace",remap=false)
public abstract class ConfluxResultCooldownMixin {
    @WrapOperation(method="commit(Lnet/minecraft/world/entity/LivingEntity;Ljava/lang/String;Ljava/lang/String;J)V",
        at=@At(value="INVOKE",target="Ldev/arsconflux/api/casting/CastingTiming;cooldownTicks(Lnet/minecraft/world/entity/LivingEntity;J)J"),
        require=0,allow=1,remap=false)
    private long tyr$resultCooldown(LivingEntity actor,long ticks,Operation<Long> original,
                                    LivingEntity caster,String entry,String phase,long raw){
        long adjusted=original.call(actor,ticks);
        return actor==caster?NativeSpellTiming.confluxResultCooldown(actor,adjusted):adjusted;
    }
}
