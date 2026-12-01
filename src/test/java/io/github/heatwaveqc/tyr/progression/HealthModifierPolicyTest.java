package io.github.heatwaveqc.tyr.progression;

import io.github.heatwaveqc.tyr.progression.foundation.HealthModifierPolicy;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class HealthModifierPolicyTest {
    @Test void preservesExactHealthWithoutHealingAtUnchangedOrIncreasedMaximum() {
        assertEquals(40f,HealthModifierPolicy.clamp(40f,40f));
        assertEquals(32f,HealthModifierPolicy.clamp(32f,40f));
        assertEquals(8f,HealthModifierPolicy.clamp(8f,40f));
        assertEquals(20f,HealthModifierPolicy.clamp(20f,40f));
        assertEquals(32.5f,HealthModifierPolicy.clamp(32.5f,60f));
        assertEquals(0f,HealthModifierPolicy.clamp(0f,40f));
    }

    @Test void lostEligibilityCapsHealthWithoutRefillingOrRestoringLostHearts() {
        assertEquals(20f,HealthModifierPolicy.clamp(40f,20f));
        assertEquals(8f,HealthModifierPolicy.clamp(8f,20f));
        assertEquals(20f,HealthModifierPolicy.clamp(20f,40f));
    }

    @Test void onlyDedicatedSkillHealthFamilyIsOwned() {
        String path = HealthModifierPolicy.path("tyr_progression/monk/tyr_progression/classic/vitality/0");
        assertTrue(HealthModifierPolicy.owns("tyr_progression",path));
        assertFalse(HealthModifierPolicy.owns("dragonsurvival",path));
        assertFalse(HealthModifierPolicy.owns("apotheosis","health"));
        assertFalse(HealthModifierPolicy.owns("minecraft","effect.health_boost"));
        assertFalse(HealthModifierPolicy.owns("tyr_progression","mutation/minecraft/health_boost"));
        assertFalse(HealthModifierPolicy.owns("tyr_progression","skill_health_other/test"));
    }
}
