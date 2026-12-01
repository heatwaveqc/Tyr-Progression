package io.github.heatwaveqc.tyr.progression;
import io.github.heatwaveqc.tyr.progression.foundation.CurioCapacityMath;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
class CurioSpellbookCapacityTest {
    @Test void acquisitionAndTwoRanks() {
        assertEquals(0, CurioCapacityMath.spellbookCapacity(false,0));
        assertEquals(0, CurioCapacityMath.spellbookCapacity(false,2));
        assertEquals(1, CurioCapacityMath.spellbookCapacity(true,0));
        assertEquals(2, CurioCapacityMath.spellbookCapacity(true,1));
        assertEquals(3, CurioCapacityMath.spellbookCapacity(true,2));
        assertEquals(3, CurioCapacityMath.spellbookCapacity(true,100));
        assertEquals(1, CurioCapacityMath.spellbookCapacity(true,-1));
    }
}
