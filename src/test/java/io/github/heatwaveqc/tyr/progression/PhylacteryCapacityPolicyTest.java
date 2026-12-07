package io.github.heatwaveqc.tyr.progression;

import io.github.heatwaveqc.tyr.progression.foundation.PhylacteryCapacityPolicy;
import io.github.heatwaveqc.tyr.progression.data.MechanicalSpec;
import io.github.heatwaveqc.tyr.progression.model.Definition;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PhylacteryCapacityPolicyTest {
    @Test void eachRankPreservesNativeLevelAndPendantAllowance(){
        for(int nativeLimit=1;nativeLimit<=4;nativeLimit++)
            for(int rank=0;rank<=5;rank++){
                assertEquals(nativeLimit+rank,PhylacteryCapacityPolicy.allowance(nativeLimit,rank,true));
                assertEquals(nativeLimit,PhylacteryCapacityPolicy.allowance(nativeLimit,rank,false));
            }
        assertEquals(8,PhylacteryCapacityPolicy.allowance(3,5,true));
        assertEquals(9,PhylacteryCapacityPolicy.allowance(4,5,true));
    }
    @Test void failsClosedAndPreservesNativeDisabledAndLargeLimits(){
        assertEquals(0,PhylacteryCapacityPolicy.allowance(0,5,true));
        assertEquals(-1,PhylacteryCapacityPolicy.allowance(-1,5,true));
        assertEquals(3,PhylacteryCapacityPolicy.allowance(3,Double.NaN,true));
        assertEquals(3,PhylacteryCapacityPolicy.allowance(3,Double.POSITIVE_INFINITY,true));
        assertEquals(3,PhylacteryCapacityPolicy.allowance(3,-5,true));
        assertEquals(4,PhylacteryCapacityPolicy.allowance(3,1.99,true));
        assertEquals(8,PhylacteryCapacityPolicy.allowance(3,999,true));
        assertEquals(Integer.MAX_VALUE,PhylacteryCapacityPolicy.allowance(Integer.MAX_VALUE-1,5,true));
    }
    @Test void onlyAuditedPairAdmitted(){
        assertTrue(PhylacteryCapacityPolicy.supported("0.5.39","0.5.37"));
        assertTrue(PhylacteryCapacityPolicy.supported("0.5.39+mc1.21.1","0.5.37+mc1.21.1"));
        assertTrue(PhylacteryCapacityPolicy.supported("0.5.42","0.5.42"));
        assertTrue(PhylacteryCapacityPolicy.supported("0.5.42+mc1.21.1","0.5.42+mc1.21.1"));
        assertFalse(PhylacteryCapacityPolicy.supported("0.5.42","0.5.37"));
        assertFalse(PhylacteryCapacityPolicy.supported("0.5.39","0.5.42"));
        assertFalse(PhylacteryCapacityPolicy.supported("0.5.43","0.5.43"));
        assertFalse(PhylacteryCapacityPolicy.supported("0.5.42","0.5.42+mc1.21.4"));
        assertFalse(PhylacteryCapacityPolicy.supported("0.5.39","0.5.37+mc26.1.2"));
        assertFalse(PhylacteryCapacityPolicy.supported(null,null));
    }
    @Test void declarativeEffectIsRegisteredAndBounded(){
        var effect=new Definition.Effect("archlich_phylactery_capacity","","add_value","","","",1,0,false,false,Map.of());
        assertDoesNotThrow(()->MechanicalSpec.validate(effect));
        var bad=new Definition.Effect("archlich_phylactery_capacity","","add_value","","","",6,0,false,false,Map.of());
        assertThrows(IllegalArgumentException.class,()->MechanicalSpec.validate(bad));
    }
}
