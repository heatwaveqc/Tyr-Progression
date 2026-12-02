package io.github.heatwaveqc.tmm.transformations.dracolich;

import static org.junit.jupiter.api.Assertions.*;
import io.github.heatwaveqc.tmm.transformations.network.DracolichVisualState;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class DracolichAppearancePolicyTest {
    private boolean eligible(boolean dragon, boolean goety, boolean forbidden, boolean verified) {
        return DracolichAppearancePolicy.eligible(dragon, goety, forbidden, verified,
                "dragonsurvival:cave_dragon", "dragonsurvival:center", "dragonsurvival:dragon_model");
    }

    @AfterEach void clean() { DracolichVisualState.clear(); }

    @Test void bothLegitimateProvidersWorkButOrdinaryAndConflictingFormsDoNot() {
        assertTrue(eligible(true, true, false, true));
        assertTrue(eligible(true, false, true, true));
        assertFalse(eligible(true, false, false, true));
        assertFalse(eligible(true, true, true, true));
        assertFalse(eligible(false, true, false, true));
        assertFalse(eligible(true, true, false, false));
    }

    @Test void supportsAllFifteenNativeSpeciesBodyCombinationsOnly() {
        String model = "dragonsurvival:dragon_model";
        for (String species : new String[]{"cave_dragon", "sea_dragon", "forest_dragon"}) {
            for (String body : new String[]{"center", "east", "north", "south", "west"}) {
                String speciesId = "dragonsurvival:" + species;
                String bodyId = "dragonsurvival:" + body;
                assertTrue(DracolichAppearancePolicy.supports(speciesId, bodyId, model));
                assertFalse(DracolichAppearancePolicy.supports(speciesId, bodyId, "addon:custom_dragon"));
            }
            assertFalse(DracolichAppearancePolicy.supports("dragonsurvival:" + species, "addon:custom_body", model));
        }
        assertFalse(DracolichAppearancePolicy.supports("addon:custom_species", "dragonsurvival:center", model));
        assertFalse(DracolichAppearancePolicy.supports(null, "dragonsurvival:center", model));
        assertFalse(DracolichAppearancePolicy.supports("dragonsurvival:cave_dragon", null, model));
        assertFalse(DracolichAppearancePolicy.supports("dragonsurvival:cave_dragon", "dragonsurvival:center", null));
    }

    @Test void replicatedStateIsIndependentAndCureAndDisconnectRemoveIt() {
        UUID first = UUID.randomUUID(), second = UUID.randomUUID();
        DracolichVisualState.apply(first, true);
        assertTrue(DracolichVisualState.active(first));
        assertFalse(DracolichVisualState.active(second));
        DracolichVisualState.apply(second, true);
        DracolichVisualState.apply(first, false);
        assertFalse(DracolichVisualState.active(first));
        assertTrue(DracolichVisualState.active(second));
        DracolichVisualState.clear();
        assertFalse(DracolichVisualState.active(second));
    }
}
