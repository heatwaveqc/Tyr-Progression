package io.github.heatwaveqc.tyr.progression;

import io.github.heatwaveqc.tyr.progression.foundation.RootsResourceMath;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RootsResourceMathTest {
    @Test void nativePulseAndRankFiveDoNotMintOnPurchase(){
        assertEquals(new RootsResourceMath.Plan(40,21,false),RootsResourceMath.regen(40,20,21,0,0,0));
        assertEquals(new RootsResourceMath.Plan(80,22,true),RootsResourceMath.regen(40,20,21,0,1,1));
        assertEquals(new RootsResourceMath.Plan(80,24,true),RootsResourceMath.regen(80,22,23,80,1,1));
        assertEquals(new RootsResourceMath.Plan(48,21.2f,true),RootsResourceMath.regen(40,20,21,0,.2,.2));
    }
    @Test void stackedRanksClampAndRespecRestoresNative(){
        assertEquals(new RootsResourceMath.Plan(120,120,true),RootsResourceMath.regen(120,119,120,120,2,2));
        assertEquals(new RootsResourceMath.Plan(40,40,false),RootsResourceMath.regen(80,70,71,80,0,0));
        assertEquals(new RootsResourceMath.Plan(40,40,false),RootsResourceMath.regen(40,40,41,0,0,0));
    }
    @Test void foreignCapAndNegativeOrInvalidInputsFailClosed(){
        assertNull(RootsResourceMath.regen(60,20,21,0,1,1));
        assertNull(RootsResourceMath.regen(80,20,19,80,1,1));
        assertNull(RootsResourceMath.regen(40,Float.NaN,21,0,1,1));
    }
}
