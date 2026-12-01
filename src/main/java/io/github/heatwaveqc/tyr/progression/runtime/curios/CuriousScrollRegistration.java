package io.github.heatwaveqc.tyr.progression.runtime.curios;

import com.mojang.serialization.Codec;
import io.github.heatwaveqc.tyr.progression.ProgressionMod;
import io.github.heatwaveqc.tyr.progression.foundation.CuriousScrollCatalogue;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.neoforged.neoforge.registries.RegisterEvent;

/** Additive module registration; stable IDs on both sides, opt-in server redemption. */
@EventBusSubscriber(modid = ProgressionMod.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class CuriousScrollRegistration {
    private CuriousScrollRegistration() {}
    public static final AttachmentType<Boolean> INCIDENT_FENCE =
        AttachmentType.builder(() -> false).serialize(Codec.BOOL).copyOnDeath().build();

    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(Registries.ITEM, helper ->
            CuriousScrollCatalogue.entries().values().forEach(e ->
                helper.register(ResourceLocation.fromNamespaceAndPath(ProgressionMod.MOD_ID, e.itemPath()),
                    new CuriousScrollItem(new Item.Properties().stacksTo(64), e.slot()))));
        event.register(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, helper ->
            helper.register(ResourceLocation.fromNamespaceAndPath(ProgressionMod.MOD_ID, "curious_scroll_incident"),
                INCIDENT_FENCE));
    }
}
