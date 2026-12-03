package io.github.heatwaveqc.tyr.progression.encounters;

import java.util.function.Function;
import io.github.heatwaveqc.tyr.library.compat.ProviderVersions;

/** Native provider compatibility for the optional encounters feature. */
public final class EncounterProviderPolicy {
    private EncounterProviderPolicy() {}
    public static boolean apotheosis(Function<String, String> version) {
        return ProviderVersions.from(version).exact("apotheosis","8.9.0");
    }
    public static boolean bornInChaos(Function<String, String> version) {
        return apotheosis(version) && ProviderVersions.from(version).exact("born_in_chaos_v1","1.7.6");
    }
    public static boolean graveyard(Function<String, String> version) {
        return apotheosis(version) && ProviderVersions.from(version).exact("graveyard","4.0.1","4.0.1+mc1.21.1");
    }
}
