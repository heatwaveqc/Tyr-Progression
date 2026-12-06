package io.github.heatwaveqc.tyr.progression.mixin;

import io.github.heatwaveqc.tyr.progression.foundation.LichPhysiologyPolicy;
import io.github.heatwaveqc.tyr.progression.runtime.forms.LichEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.ModList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Supplement the native boolean, never invert an already inverted effect. */
@Mixin(LivingEntity.class)
public abstract class LichPotionInversionMixin {
    @Inject(method = "isInvertedHealAndHarm", at = @At("RETURN"), cancellable = true)
    private void tyr$forbiddenLichInversion(CallbackInfoReturnable<Boolean> cir) {
        if (Boolean.TRUE.equals(cir.getReturnValue()) || !((Object) this instanceof Player player)) return;
        boolean supported = LichPhysiologyPolicy.supportsInversion(
                tyr$providerVersion("witchery"), tyr$providerVersion("witchery_forbidden_magic"));
        if (supported && LichPhysiologyPolicy.inverted(false, true, LichEffects.forbidden(player))) {
            cir.setReturnValue(true);
        }
    }

    @org.spongepowered.asm.mixin.Unique
    private static String tyr$providerVersion(String id) {
        return ModList.get().getModContainerById(id)
                .map(container -> container.getModInfo().getVersion().toString()).orElse("");
    }
}
