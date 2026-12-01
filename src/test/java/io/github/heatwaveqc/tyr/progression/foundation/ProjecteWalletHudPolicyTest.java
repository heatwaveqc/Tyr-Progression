package io.github.heatwaveqc.tyr.progression.foundation;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ProjecteWalletHudPolicyTest {
    @Test void walletRemainsHiddenUntilStone() {
        assertTrue(ProjecteWalletHudPolicy.hide("projectexpansion", "emc_display", false));
        assertFalse(ProjecteWalletHudPolicy.hide("projectexpansion", "emc_display", true));
    }

    @Test void unrelatedLayersNeverSuppressed() {
        for (boolean stone : new boolean[]{false, true}) {
            assertFalse(ProjecteWalletHudPolicy.hide("projecte", "emc_display", stone));
            assertFalse(ProjecteWalletHudPolicy.hide("projectexpansion", "machine_balance", stone));
            assertFalse(ProjecteWalletHudPolicy.hide("minecraft", "hotbar", stone));
            assertFalse(ProjecteWalletHudPolicy.hide("tyr_progression", "challenge_hud", stone));
        }
    }
}
