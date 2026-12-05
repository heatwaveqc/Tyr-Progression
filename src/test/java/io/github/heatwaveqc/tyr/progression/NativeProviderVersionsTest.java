package io.github.heatwaveqc.tyr.progression;

import io.github.heatwaveqc.tyr.progression.foundation.NativeProviderVersions;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class NativeProviderVersionsTest {
    @Test void neoRetainsReviewedVersionsOnly(){
        assertFalse(NativeProviderVersions.neoActions("1.1.53"));
        assertTrue(NativeProviderVersions.neoActions("1.1.54"));
        assertTrue(NativeProviderVersions.neoActions("1.1.55"));
        assertTrue(NativeProviderVersions.neoBossAndWell("1.1.53"));
        assertTrue(NativeProviderVersions.neoBossAndWell("1.1.54"));
        assertTrue(NativeProviderVersions.neoBossAndWell("1.1.55"));
        assertFalse(NativeProviderVersions.neoBossAndWell("1.1.56"));
        assertFalse(NativeProviderVersions.neoActions(null));
    }
    @Test void botaniaBaseAndAddonAreIndependent(){
        assertTrue(NativeProviderVersions.botania("2.0.2"));
        assertTrue(NativeProviderVersions.botania("3.0.1"));
        assertFalse(NativeProviderVersions.botania("3.0.2"));
        assertFalse(NativeProviderVersions.botania(null));
        assertTrue(NativeProviderVersions.extraBotaniaActions("2.0.2","1.0.4"));
        assertFalse(NativeProviderVersions.extraBotaniaActions("3.0.1","1.0.4"));
        assertFalse(NativeProviderVersions.extraBotaniaActions("2.0.2","1.0.5"));
    }
}
