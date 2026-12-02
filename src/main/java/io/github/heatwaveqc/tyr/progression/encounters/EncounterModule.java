package io.github.heatwaveqc.tyr.progression.encounters;

import net.neoforged.fml.ModList;

/** Dormant composition entrypoint until the old owner and pack data are reconciled. */
public final class EncounterModule {
    private EncounterModule() {}
    private static String version(String id) {
        var mods = ModList.get();
        return mods == null ? null : mods.getModContainerById(id)
            .map(container -> container.getModInfo().getVersion().toString()).orElse(null);
    }
    public static boolean register() {
        if (!EncounterProviderPolicy.apotheosis(EncounterModule::version)) return false;
        EncounterEvents.register();
        return true;
    }
}
