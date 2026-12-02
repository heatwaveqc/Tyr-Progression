package io.github.heatwaveqc.tyr.progression.enchanting.runtime.enchanting;

import java.util.function.Predicate;
import net.neoforged.fml.ModList;

/** Optional feature, not an Economy-wide dependency. No native mod classes here. */
public final class EnchantingFeatureGate {
    private EnchantingFeatureGate() {}

    public static boolean enabled(Predicate<String> loaded) {
        // Apotheosis and its split Enchanting module are distinct mod IDs.
        return loaded.test("improvableskills") && loaded.test("apotheosis")
            && loaded.test("apothic_enchanting");
    }

    public static boolean portableAnvilEnabled(Predicate<String> loaded, boolean reviewedOccultism) {
        return reviewedOccultism && loaded.test("occultism") && enabled(loaded);
    }

    private static String version(String id) {
        ModList mods = ModList.get();
        return mods == null ? null : mods.getModContainerById(id)
            .map(container -> container.getModInfo().getVersion().toString()).orElse(null);
    }
    public static boolean portableAnvilEnabled() {
        return io.github.heatwaveqc.tyr.progression.enchanting.foundation.EnchantingProviderPolicy.anvil(EnchantingFeatureGate::version);
    }
    public static boolean enabled() {
        return io.github.heatwaveqc.tyr.progression.enchanting.foundation.EnchantingProviderPolicy.enchanting(EnchantingFeatureGate::version);
    }
}
