package io.github.heatwaveqc.tyr.progression;
import io.github.heatwaveqc.tyr.progression.runtime.curios.CurioSlotRuntime;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
class CurioSpellbookCapacityTest {
    @Test void acquisitionAndTwoRanks() {
        assertEquals(0, CurioSlotRuntime.spellbookCapacity(false,0));
        assertEquals(0, CurioSlotRuntime.spellbookCapacity(false,2));
        assertEquals(1, CurioSlotRuntime.spellbookCapacity(true,0));
        assertEquals(2, CurioSlotRuntime.spellbookCapacity(true,1));
        assertEquals(3, CurioSlotRuntime.spellbookCapacity(true,2));
        assertEquals(3, CurioSlotRuntime.spellbookCapacity(true,100));
        assertEquals(1, CurioSlotRuntime.spellbookCapacity(true,-1));
    }
}
