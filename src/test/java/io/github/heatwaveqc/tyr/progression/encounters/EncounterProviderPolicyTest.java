package io.github.heatwaveqc.tyr.progression.encounters;

import org.junit.jupiter.api.Test;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

class EncounterProviderPolicyTest {
    @Test void exactOptionalNativeProviderVersions() {
        var versions = Map.of("apotheosis","8.9.0","born_in_chaos_v1","1.7.6","graveyard","4.0.1+mc1.21.1");
        assertTrue(EncounterProviderPolicy.apotheosis(versions::get));
        assertTrue(EncounterProviderPolicy.bornInChaos(versions::get));
        assertTrue(EncounterProviderPolicy.graveyard(versions::get));
        assertFalse(EncounterProviderPolicy.apotheosis(Map.<String,String>of()::get));
        assertFalse(EncounterProviderPolicy.bornInChaos(Map.of("born_in_chaos_v1","1.7.6")::get));
        assertFalse(EncounterProviderPolicy.graveyard(Map.of("apotheosis","8.9.1","graveyard","4.0.1")::get));
        assertFalse(EncounterProviderPolicy.bornInChaos(Map.of("apotheosis","8.9.0","born_in_chaos_v1","1.7.7")::get));
        assertTrue(EncounterProviderPolicy.graveyard(Map.of("apotheosis","8.9.0","graveyard","4.0.1")::get));
    }
}
