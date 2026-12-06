package io.github.heatwaveqc.tyr.progression.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import io.github.heatwaveqc.tyr.progression.runtime.LavaTreasureRuntime;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntryContainer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(LootPool.class)
public abstract class LavaTreasurePoolMixin {
    @Shadow @Final private List<LootPoolEntryContainer> entries;
    @WrapMethod(method="addRandomItem")
    private void tyr$category(Consumer<ItemStack> output,LootContext context,Operation<Void> original){
        if(!LavaTreasureRuntime.select((LootPool)(Object)this,entries,context,output))original.call(output,context);
    }
}
