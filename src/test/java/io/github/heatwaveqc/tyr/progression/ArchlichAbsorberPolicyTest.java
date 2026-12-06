package io.github.heatwaveqc.tyr.progression;

import io.github.heatwaveqc.tyr.progression.foundation.ArchlichAbsorberPolicy;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ArchlichAbsorberPolicyTest {
    @Test void nativeSpeedAndFiveExtraSteps(){
        assertEquals(1,ArchlichAbsorberPolicy.steps(0));
        for(int rank=1;rank<=5;rank++)assertEquals(1+rank,ArchlichAbsorberPolicy.steps(rank));
        assertEquals(6,ArchlichAbsorberPolicy.steps(100));
        assertEquals(1,ArchlichAbsorberPolicy.steps(Double.NaN));
        assertEquals(1,ArchlichAbsorberPolicy.steps(-1));
    }
    @Test void sacrificedItemYieldIsBounded(){
        assertEquals(25,ArchlichAbsorberPolicy.itemYield(25,0));
        assertEquals(30,ArchlichAbsorberPolicy.itemYield(25,.2));
        assertEquals(50,ArchlichAbsorberPolicy.itemYield(25,1));
        assertEquals(50,ArchlichAbsorberPolicy.itemYield(25,10));
        assertEquals(0,ArchlichAbsorberPolicy.itemYield(0,1));
        assertEquals(-1,ArchlichAbsorberPolicy.itemYield(-1,1));
        assertEquals(25,ArchlichAbsorberPolicy.itemYield(25,Double.NaN));
        assertEquals(Integer.MAX_VALUE,ArchlichAbsorberPolicy.itemYield(Integer.MAX_VALUE,1));
    }
}
