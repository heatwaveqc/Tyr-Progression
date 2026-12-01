package io.github.heatwaveqc.tyr.progression.core;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class DamageMultiplierPolicyTest {
    @Test void fullReductionCancelsRatherThanBecomingAZeroHit() {
        assertTrue(DamageMultiplierPolicy.immune(DamageMultiplierPolicy.factor(1,1)));
        assertTrue(DamageMultiplierPolicy.immune(DamageMultiplierPolicy.factor(.25,4)));
        assertTrue(DamageMultiplierPolicy.immune(DamageMultiplierPolicy.factor(.6,2)));
    }
    @Test void partialReductionsAndNeutralFactorRemainNativeHits() {
        assertEquals(.75,DamageMultiplierPolicy.factor(.25,1));
        assertEquals(1,DamageMultiplierPolicy.factor(0,1));
        assertFalse(DamageMultiplierPolicy.immune(.75*.5));
        assertFalse(DamageMultiplierPolicy.immune(Double.MIN_VALUE));
    }
    @Test void fullImmunityDominatesOtherMatchingReductions() {
        assertTrue(DamageMultiplierPolicy.immune(
            DamageMultiplierPolicy.factor(.2,1)*DamageMultiplierPolicy.factor(1,1)));
        assertFalse(DamageMultiplierPolicy.immune(
            DamageMultiplierPolicy.factor(.2,1)*DamageMultiplierPolicy.factor(.3,1)));
    }
}
