package io.github.heatwaveqc.tyr.progression.encounters;

import java.util.function.Function;

/** Native provider compatibility for the optional encounters feature. */
public final class EncounterProviderPolicy {
    private EncounterProviderPolicy() {}
    public static boolean apotheosis(Function<String, String> version) {
        return "8.9.0".equals(version.apply("apotheosis"));
    }
    public static boolean bornInChaos(Function<String, String> version) {
        return apotheosis(version) && "1.7.6".equals(version.apply("born_in_chaos_v1"));
    }
    public static boolean graveyard(Function<String, String> version) {
        String v = version.apply("graveyard");
        return apotheosis(version) && ("4.0.1".equals(v) || "4.0.1+mc1.21.1".equals(v));
    }
}
