package io.github.heatwaveqc.tyr.progression.mxp.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.heatwaveqc.tyr.progression.runtime.capabilities.EquippedManaRepair;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/** Extend only the native repair predicate, never global registry tags. */
@Pseudo
@Mixin(targets="velrondevs.botania.common.handler.ManaRepairHandler",remap=false)
public abstract class BotaniaEquippedManaRepairMixin {
    @WrapOperation(method="onPlayerTick(Lnet/neoforged/neoforge/event/tick/PlayerTickEvent$Post;)V",
        at=@At(value="INVOKE",target="Lnet/minecraft/world/item/ItemStack;is(Lnet/minecraft/tags/TagKey;)Z"),
        require=0,remap=false)
    private static boolean tyr$equippedRepair(ItemStack stack,TagKey<Item> tag,Operation<Boolean> original,
                                               PlayerTickEvent.Post event){
        return original.call(stack,tag) ||
            ("botania:mana_repairable".equals(tag.location().toString()) &&
                EquippedManaRepair.extendsRepair(event.getEntity(),stack));
    }
}
