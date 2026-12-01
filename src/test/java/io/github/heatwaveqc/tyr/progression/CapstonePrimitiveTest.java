package io.github.heatwaveqc.tyr.progression;
import io.github.heatwaveqc.tyr.progression.foundation.*;
import java.util.Set;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class CapstonePrimitiveTest {
    @Test void exactCompletionNotXpOrDifferentBoss(){
        String k=RewardReceiptCondition.key("tyr_progression:mxp","tyr_progression:boss","boss:draconicevolution:draconic_guardian");
        assertFalse(RewardReceiptCondition.earned(Set.of(),k));
        assertFalse(RewardReceiptCondition.earned(Set.of("tyr_progression:mxp|tyr_progression:boss|boss:minecraft:ender_dragon"),k));
        assertTrue(RewardReceiptCondition.earned(Set.of(k),k));
        assertThrows(IllegalArgumentException.class,()->RewardReceiptCondition.key("bad","tyr_progression:boss","x"));
    }
    @Test void rescueBoundsAndPersistentCooldown(){
        assertEquals(10,LethalRescuePolicy.health(40,.25));
        assertEquals(1,LethalRescuePolicy.health(2,.25));
        assertEquals(0,LethalRescuePolicy.health(40,Double.NaN));
        assertFalse(LethalRescuePolicy.ready(1199,1200));
        assertTrue(LethalRescuePolicy.ready(1200,1200));
    }
}
