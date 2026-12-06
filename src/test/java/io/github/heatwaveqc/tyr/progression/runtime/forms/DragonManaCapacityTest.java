package io.github.heatwaveqc.tyr.progression.runtime.forms;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** Native learned mana is counted once; foreign gear and transient XP are not a reference. */
class DragonManaCapacityTest {
    @Test void nativeMagicRankAndPurchasedRateRemainIndependent(){
        assertEquals(0,DragonManaCapacity.bonusForRank(10,0),1e-9);
        assertEquals(10,DragonManaCapacity.bonusForRank(0,10),1e-9);
        assertEquals(60,DragonManaCapacity.bonusForRank(5,10),1e-9);
        assertEquals(110,DragonManaCapacity.bonusForRank(10,10),1e-9);
        assertEquals(22,DragonManaCapacity.bonusForRank(10,2),1e-9);
        assertEquals(132,DragonManaCapacity.bonusForRank(10,100),1e-9);
    }
    @Test void unsupportedOrInvalidReferenceDoesNotGrantMana(){
        assertEquals(0,DragonManaCapacity.bonusForRank(-1,10),1e-9);
        assertEquals(0,DragonManaCapacity.bonusForRank(11,10),1e-9);
        assertEquals(0,DragonManaCapacity.bonusForRank(10,Double.NaN),1e-9);
        assertEquals(0,DragonManaCapacity.bonusForRank(10,-1),1e-9);
    }
}
