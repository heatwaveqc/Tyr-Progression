package io.github.heatwaveqc.tyr.progression.mxp.mixin;

import io.github.heatwaveqc.tyr.progression.mxp.hooks.MxpCastHooks;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.NativeSpellTiming;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Complete only after a returning Iron's cast, not merely its prepayment event. */
@Pseudo
@Mixin(targets = "io.redspace.ironsspellbooks.api.spells.AbstractSpell", remap = false)
public abstract class MxpIronsCastMixin {
    /** Native initiation computes and sends the same duration; do not alter a channel's lifetime. */
    @WrapOperation(method="attemptInitiateCast",at=@At(value="INVOKE",
        target="Lio/redspace/ironsspellbooks/api/spells/AbstractSpell;getEffectiveCastTime(ILnet/minecraft/world/entity/LivingEntity;)I"),
        require=0,remap=false)
    private int tyr$windup(@Coerce Object spell,int spellLevel,LivingEntity actor,Operation<Integer> original){
        return NativeSpellTiming.ironWindup(spell,actor,original.call(spell,spellLevel,actor));
    }
    @Inject(method = "castSpell", at = @At("RETURN"), remap = false, require = 0)
    private void tmm$ironCastReturned(CallbackInfo ci) {
        if (!io.github.heatwaveqc.tyr.progression.mxp.MxpMod.active()) return;
        MxpCastHooks.ironCastReturned();
    }
}
