package io.github.heatwaveqc.tyr.progression.encounters;

import io.github.heatwaveqc.tyr.library.compat.NeoForgeProviderVersions;

/** Dormant composition entrypoint until the old owner and pack data are reconciled. */
public final class EncounterModule {
    private EncounterModule() {}

    public static boolean register() {
        if (!EncounterProviderPolicy.apotheosis(NeoForgeProviderVersions.runtime())) return false;
        EncounterEvents.register();
        return true;
    }
}
