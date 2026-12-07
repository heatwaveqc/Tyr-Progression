package io.github.heatwaveqc.tyr.progression.mxp.mixin;

import io.github.heatwaveqc.tyr.progression.mxp.hooks.PsiCastHooks;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Exact Psi 110 CAD payment boundaries. The shorter cast overload delegates
 * to the implementation with a trailing int. Both payment sites belong only
 * to that implementation; preserve the existing cleanup on both returns.
 * Optional on other installations.
 */
@Pseudo
@Mixin(targets="vazkii.psi.common.item.ItemCAD",remap=false)
public abstract class PsiItemCadMixin {
    @WrapOperation(method="cast(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;Lvazkii/psi/common/core/handler/PlayerData;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;IIFLjava/util/function/Consumer;I)Ljava/util/Optional;",at=@At(value="INVOKE",target="Lvazkii/psi/api/spell/PreSpellCastEvent;getCost()I"),require=0,remap=false)
    private static int tmm$postedCost(@Coerce Object event,Operation<Integer> original){
        return PsiCastHooks.price(event,original.call(event));
    }
    @WrapOperation(method="cast(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;Lvazkii/psi/common/core/handler/PlayerData;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;IIFLjava/util/function/Consumer;I)Ljava/util/Optional;",at=@At(value="INVOKE",target="Lvazkii/psi/common/core/handler/PlayerData;deductPsi(IIZ)V"),require=0,remap=false)
    private static void tmm$observeDebit(@Coerce Object data,int psi,int cooldown,boolean sync,Operation<Void> original){
        var before=PsiCastHooks.before(data,psi);
        original.call(data,psi,cooldown,sync);
        PsiCastHooks.after(data,psi,before);
    }
    @Inject(method="cast",at=@At("RETURN"),require=0,remap=false)
    private static void tmm$clearCast(CallbackInfoReturnable<?> cir){PsiCastHooks.clear();}
}
