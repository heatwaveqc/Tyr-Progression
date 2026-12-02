package io.github.heatwaveqc.tyr.progression.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import io.github.heatwaveqc.tyr.progression.runtime.NativeLootBonuses;
import io.github.heatwaveqc.tyr.progression.runtime.NativeHarvest;
import io.github.heatwaveqc.tyr.progression.runtime.LootBonusMath;
import net.minecraft.core.Holder;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Final;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.ApplyBonusCount;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Legacy formula fallback only. Exact native barehand breaks already carry
 * Fortune on their temporary loot TOOL, including native enchantment predicates. */
@Mixin(ApplyBonusCount.class)
public abstract class MonkFortuneMixin {
    @Shadow @Final private Holder<Enchantment> enchantment;

    @ModifyArg(method = "run",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/level/storage/loot/functions/ApplyBonusCount$Formula;calculateNewCount(Lnet/minecraft/util/RandomSource;II)I"),
            index = 2)
    private int tmm$barehandFortune(int actual, @Local(argsOnly = true) LootContext context) {
        if (!(context.getParamOrNull(LootContextParams.THIS_ENTITY) instanceof ServerPlayer player))
            return actual;
        return LootBonusMath.fortuneFormulaLevel(actual,enchantment.is(Enchantments.FORTUNE),
            NativeHarvest.fortuneMaterialized(player,context),
            ()->NativeLootBonuses.monkFortune(player,context)+NativeLootBonuses.configuredFortune(player,context));
    }
}
