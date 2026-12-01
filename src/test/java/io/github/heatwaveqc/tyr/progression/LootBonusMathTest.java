package io.github.heatwaveqc.tyr.progression;

import static org.junit.jupiter.api.Assertions.assertEquals;
import io.github.heatwaveqc.tyr.progression.runtime.LootBonusMath;
import org.junit.jupiter.api.Test;

class LootBonusMathTest {
    @Test void monksOnlyGetFortuneOnRealEmptyHandInFortuneMode() {
        assertEquals(1, LootBonusMath.monkFortune(1, 0, true, true));
        assertEquals(4, LootBonusMath.monkFortune(1, 3, true, true));
        assertEquals(4, LootBonusMath.monkFortune(1, 100, true, true));
        assertEquals(0, LootBonusMath.monkFortune(0, 3, true, true));
        assertEquals(0, LootBonusMath.monkFortune(1, 3, false, true)); // Silk
        assertEquals(0, LootBonusMath.monkFortune(1, 3, true, false)); // tool
    }

    @Test void nativeFortuneIsNotAddedTwiceAndDoesNotReevaluateEntitlement() {
        assertEquals(3,LootBonusMath.fortuneFormulaLevel(3,true,true,()->{
            throw new AssertionError("materialized Fortune must not invoke legacy formula bonus");
        }));
    }

    @Test void unrelatedEnchantmentFormulaIsUnchanged() {
        assertEquals(2,LootBonusMath.fortuneFormulaLevel(2,false,false,()->{
            throw new AssertionError("non-Fortune formula must not invoke Fortune bonus");
        }));
    }

    @Test void legacyFallbackKeepsNativePlusConfiguredFortune() {
        assertEquals(5,LootBonusMath.fortuneFormulaLevel(2,true,false,()->3));
        assertEquals(0,LootBonusMath.fortuneFormulaLevel(0,true,false,()->0));
    }

    @Test void huntersOnlyGetBonusForJoinedSpecialtyAndValidKill() {
        assertEquals(1, LootBonusMath.favoredLooting(true, true, true));
        assertEquals(0, LootBonusMath.favoredLooting(false, true, true));
        assertEquals(0, LootBonusMath.favoredLooting(true, false, true));
        assertEquals(0, LootBonusMath.favoredLooting(true, true, false));
    }
}
