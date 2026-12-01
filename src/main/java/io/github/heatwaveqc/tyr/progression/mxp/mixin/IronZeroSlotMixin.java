package io.github.heatwaveqc.tyr.progression.mxp.mixin;

import io.github.heatwaveqc.tyr.progression.runtime.curios.CurioAccess;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Stop Iron's held-book convenience equip before either the native equip callback or stack split at zero capacity. */
@Pseudo
@Mixin(targets = "io.redspace.ironsspellbooks.api.util.Utils", remap = false)
public abstract class IronZeroSlotMixin {
    @Inject(method = "serverSideInitiateCast",
        at = @At(value = "INVOKE", target = "Lio/redspace/ironsspellbooks/item/SpellBook;onEquipFromUse(Ltop/theillusivec4/curios/api/SlotContext;Lnet/minecraft/world/item/ItemStack;)V"),
        cancellable = true, remap = false, require = 1)
    private static void tmm$requirePrimarySlot(ServerPlayer player, CallbackInfoReturnable<Boolean> cir) {
        if (!CurioAccess.hasActiveSlot(player, "spellbook", 0)
            || !CurioAccess.equipped(player, "spellbook", 0).isEmpty()) cir.setReturnValue(false);
    }
}
