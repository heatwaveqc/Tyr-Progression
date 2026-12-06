package io.github.heatwaveqc.tyr.progression.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import io.github.heatwaveqc.tyr.progression.runtime.UtilityEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CaveVines;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The native CaveVines pick helper is shared by head/body vines and foxes.
 * Only the actual server player gets the configured produce bonus. */
@Mixin(CaveVines.class)
public interface GlowBerryHarvestMixin {
    @ModifyExpressionValue(method="use(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/InteractionResult;",
        at=@At(value="NEW",target="(Lnet/minecraft/world/level/ItemLike;I)Lnet/minecraft/world/item/ItemStack;"))
    private static ItemStack tyr$matureFruit(ItemStack stack,Entity picker,BlockState state,Level world,BlockPos pos){
        return picker instanceof ServerPlayer p&&p.level()==world?UtilityEffects.pickedProduce(p,state,stack):stack;
    }
}
