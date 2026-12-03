package io.github.heatwaveqc.tyr.progression.enchanting;

import io.github.heatwaveqc.tyr.progression.enchanting.runtime.enchanting.ArcaneDiscriminationRegistration;
import io.github.heatwaveqc.tyr.progression.enchanting.runtime.enchanting.EnchantingFeatureGate;
import io.github.heatwaveqc.tyr.progression.enchanting.runtime.enchanting.PortableEnchantingConfig;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.loading.FMLEnvironment;

/** Feature-local composition entrypoint. Host must wire exactly once, only after
 * reviewed replacement of the Economy feature. No automatic mod entrypoint. */
public final class EnchantingModule {
    private EnchantingModule() {}
    public static boolean register(IEventBus bus, ModContainer container) {
        if (!EnchantingFeatureGate.enabled()) return false;
        container.registerConfig(ModConfig.Type.SERVER, PortableEnchantingConfig.SPEC,
            "tyr_progression-portable-enchanting-server.toml");
        ArcaneDiscriminationRegistration.register(bus);
        if (FMLEnvironment.dist == Dist.CLIENT)
            bus.addListener(io.github.heatwaveqc.tyr.progression.enchanting.client.ArcaneDiscriminationScreens::register);
        return true;
    }
}
