package io.github.heatwaveqc.tyr.progression;

import io.github.heatwaveqc.tyr.progression.foundation.LichPhysiologyPolicy;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class LichPhysiologyPolicyTest {
    @Test void exactAuditedPairOnly() {
        assertTrue(LichPhysiologyPolicy.supportsInversion("0.5.39", "0.5.37"));
        assertTrue(LichPhysiologyPolicy.supportsInversion("0.5.39+mc1.21.1", "0.5.37+mc1.21.1"));
        assertTrue(LichPhysiologyPolicy.supportsInversion("0.5.42", "0.5.42"));
        assertTrue(LichPhysiologyPolicy.supportsInversion("0.5.42+mc1.21.1", "0.5.42+mc1.21.1"));
        assertFalse(LichPhysiologyPolicy.supportsInversion("0.5.42", "0.5.37"));
        assertFalse(LichPhysiologyPolicy.supportsInversion("0.5.39", "0.5.42"));
        assertFalse(LichPhysiologyPolicy.supportsInversion("0.5.43", "0.5.43"));
        assertFalse(LichPhysiologyPolicy.supportsInversion("0.5.42", "0.5.42+mc1.21.4"));
        assertFalse(LichPhysiologyPolicy.supportsInversion("0.5.39", "0.5.370"));
        assertFalse(LichPhysiologyPolicy.supportsInversion(null, "0.5.37"));
        assertFalse(LichPhysiologyPolicy.supportsInversion("0.5.39", null));
    }

    @Test void preservesNativeInversionAndTracksLiveForm() {
        for (boolean supported : new boolean[]{false, true}) {
            for (boolean lich : new boolean[]{false, true}) {
                assertTrue(LichPhysiologyPolicy.inverted(true, supported, lich));
                assertEquals(supported && lich, LichPhysiologyPolicy.inverted(false, supported, lich));
            }
        }
    }
}
