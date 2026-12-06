package io.github.heatwaveqc.tyr.progression.mxp.mixin;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.NativeSpellTiming;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;

/** Scope to new preparation with actual recipe; no global timer interception. */
@Pseudo
@Mixin(targets="dev.arsconflux.api.casting.ActiveCasts",remap=false)
public abstract class ConfluxNativeChantMixin {
    @WrapOperation(method="defer(Lcom/hollingsworth/arsnouveau/api/spell/Spell;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/InteractionHand;Ldev/arsconflux/api/casting/ActiveCastSource;Ldev/arsconflux/api/casting/ActiveCastPolicy;Ljava/lang/Runnable;Ldev/arsconflux/api/casting/ActiveCastGuard;)Ldev/arsconflux/api/casting/ActiveCasts$Deferral;",
        at=@At(value="INVOKE",target="Ldev/arsconflux/api/casting/CastingTiming;chantTicks(Lnet/minecraft/world/entity/LivingEntity;I)I"),
        require=0,remap=false)
    private static int tyr$preparation(LivingEntity actor,int nativeTicks,Operation<Integer> original,
                                      @Coerce Object spell,LivingEntity caster){
        int ticks=original.call(actor,nativeTicks);
        return actor==caster?NativeSpellTiming.confluxChant(spell,actor,ticks):ticks;
    }
}
