package io.github.heatwaveqc.tyr.progression;

import io.github.heatwaveqc.tyr.progression.foundation.GraveMagiPolicy;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class GraveMagiPolicyTest {
    @Test void independentDeadlineAndRollback() {
        assertTrue(GraveMagiPolicy.ready(100,0));
        long next = GraveMagiPolicy.deadline(100);
        assertEquals(200,next);
        assertFalse(GraveMagiPolicy.ready(199,next));
        assertTrue(GraveMagiPolicy.ready(200,next));
        assertTrue(GraveMagiPolicy.ready(20,next));
        assertEquals(Long.MAX_VALUE,GraveMagiPolicy.deadline(Long.MAX_VALUE-1));
    }
    @Test void whitelistAndRange() {
        assertEquals(GraveMagiPolicy.Spell.SOUL_BOLT,GraveMagiPolicy.spell(false));
        assertEquals(GraveMagiPolicy.Spell.ICE_SPIKE,GraveMagiPolicy.spell(true));
        assertTrue(GraveMagiPolicy.inRange(256));
        assertFalse(GraveMagiPolicy.inRange(257));
        assertFalse(GraveMagiPolicy.inRange(0));
        assertFalse(GraveMagiPolicy.inRange(Double.NaN));
    }
    @Test void nativeDamageOnlyAndBoundedPotency() {
        assertFalse(GraveMagiPolicy.active(0));
        assertFalse(GraveMagiPolicy.active(Double.POSITIVE_INFINITY));
        assertEquals(6f,GraveMagiPolicy.damage(5,.2),.001f);
        assertEquals(10f,GraveMagiPolicy.damage(5,9),.001f);
        assertEquals(5f,GraveMagiPolicy.damage(5,Double.NaN),.001f);
        assertEquals(0f,GraveMagiPolicy.damage(0,.2),.001f);
    }
}
