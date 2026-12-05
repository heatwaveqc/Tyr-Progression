package io.github.heatwaveqc.tyr.progression;

import io.github.heatwaveqc.tyr.progression.mxp.hooks.AnsProviderCompatibility;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AnsProviderCompatibilityTest {
    @Test void exactCandidateTupleOnly() {
        assertTrue(AnsProviderCompatibility.targetGroup("3.4.3","5.14.0","1.21.1-3.16.4","1.21.1-2.4.0"));
        assertFalse(AnsProviderCompatibility.targetGroup("3.3.5","5.14.0","1.21.1-3.16.4","1.21.1-2.4.0"));
        assertFalse(AnsProviderCompatibility.targetGroup("3.4.3","5.13.5","1.21.1-3.16.4","1.21.1-2.4.0"));
        assertFalse(AnsProviderCompatibility.targetGroup("3.4.3","5.14.0","1.21.1-3.16.3","1.21.1-2.4.0"));
        assertFalse(AnsProviderCompatibility.targetGroup("3.4.3","5.14.0","1.21.1-3.16.4","1.21.1-2.3.0"));
        assertFalse(AnsProviderCompatibility.targetGroup("3.4.3","5.14.0","1.21.1-3.16.4",null));
        assertFalse(AnsProviderCompatibility.targetGroup("3.4.4","5.14.0","1.21.1-3.16.4","1.21.1-2.4.0"));
    }
}
