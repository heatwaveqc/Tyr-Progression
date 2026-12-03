package io.github.heatwaveqc.tyr.progression.runtime;

import io.github.heatwaveqc.tyr.library.discovery.PublicItems;
import io.github.heatwaveqc.tyr.progression.ProgressionMod;
import io.github.heatwaveqc.tyr.progression.runtime.cuisine.BloodCuisineItems;
import io.github.heatwaveqc.tyr.progression.runtime.clothing.ClothingItems;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredRegister;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** All currently public Progression items. New owned registers join here once, not per item. */
public final class ProgressionCreativeTab {
    private ProgressionCreativeTab() {}
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ProgressionMod.MOD_ID);
    public static final Supplier<CreativeModeTab> ITEMS = TABS.register("items", () ->
            CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.tyr_progression.items"))
                    .icon(() -> HunterItems.BIO_MUTAGEN.get().getDefaultInstance())
                    .displayItems((parameters, output) -> {
                        List<Supplier<? extends Item>> holders = new ArrayList<>();
                        holders.addAll(HunterItems.ITEMS.getEntries());
                        holders.addAll(BloodCuisineItems.ITEMS.getEntries());
                        holders.addAll(ClothingItems.ITEMS.getEntries());
                        PublicItems.populate(output, ProgressionMod.MOD_ID, holders,
                                item -> true, PublicItems::defaultExample);
                    }).build());
}
