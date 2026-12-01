package io.github.heatwaveqc.tyr.progression.mxp.mixin;

import io.github.heatwaveqc.tyr.progression.runtime.curios.CurioAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.gen.Invoker;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Iron's 3.16.3: reuse native spell container validation, deduplication and selection. */
@Pseudo
@Mixin(targets = "io.redspace.ironsspellbooks.api.magic.SpellSelectionManager", remap = false)
public abstract class IronMultiSpellbookMixin {
    @Invoker(value = "initItem", remap = false)
    protected abstract void tmm$initItem(ItemStack stack, String equipmentSlot);

    @Inject(method = "initCurioItems", at = @At("TAIL"), remap = false, require = 1)
    private void tmm$secondaryBooks(Player player, CallbackInfo ci) {
        // Preserve the native unindexed primary identifier. Native CastSource checks the prefix.
        for (int index = 1; index <= 2; index++) {
            if (!CurioAccess.hasActiveSlot(player, "spellbook", index)) continue;
            ItemStack stack = CurioAccess.equipped(player, "spellbook", index);
            if (!stack.isEmpty()) tmm$initItem(stack, "spellbook_" + index);
        }
    }
}
