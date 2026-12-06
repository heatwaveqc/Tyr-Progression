package io.github.heatwaveqc.tyr.progression;

import io.github.heatwaveqc.tyr.progression.foundation.RescueHealthPolicy;
import io.github.heatwaveqc.tyr.progression.foundation.LichSkillMath;
import io.github.heatwaveqc.tyr.progression.data.MechanicalSpec;
import io.github.heatwaveqc.tyr.progression.model.Definition;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RescueHealthPolicyTest {
    @Test void everyRankFillsAProportionOfActualMissingHealth(){
        for(float maximum:new float[]{20,40,125,1000}){
            for(float nativeFraction:new float[]{.1f,.5f,1f}){
                float restored=maximum*nativeFraction;
                for(int rank=0;rank<=5;rank++){
                    assertEquals(restored+(maximum-restored)*rank/5f,
                        RescueHealthPolicy.target(restored,maximum,rank*.2),.0002f);
                }
                assertEquals(maximum,RescueHealthPolicy.target(restored,maximum,1));
            }
        }
    }
    @Test void invalidAndUnsuccessfulRescuesCannotProduceHealth(){
        assertEquals(0f,RescueHealthPolicy.target(0,20,1));
        assertEquals(-1f,RescueHealthPolicy.target(-1,20,1));
        assertEquals(2f,RescueHealthPolicy.target(2,20,Double.NaN));
        assertEquals(2f,RescueHealthPolicy.target(2,20,Double.POSITIVE_INFINITY));
        assertEquals(2f,RescueHealthPolicy.target(2,20,-1));
        assertEquals(2f,RescueHealthPolicy.target(2,Float.NaN,1));
        assertEquals(20f,RescueHealthPolicy.target(2,20,10));
        assertEquals(20f,RescueHealthPolicy.target(20,20,1));
        assertTrue(LichSkillMath.rescue(false,true,true,true,2));
        assertFalse(LichSkillMath.rescue(false,true,false,true,2));
        assertFalse(LichSkillMath.rescue(false,true,true,false,2));
        assertFalse(LichSkillMath.rescue(false,false,true,true,2));
        assertFalse(LichSkillMath.rescue(true,true,true,true,2));
        assertFalse(LichSkillMath.rescue(false,true,true,true,0));
    }
    @Test void effectRegisteredAndConfigurable(){
        var effect=new Definition.Effect("archlich_rescue_missing_health","","add_value","","","",.2,0,false,false,Map.of());
        assertDoesNotThrow(()->MechanicalSpec.validate(effect));
        var bad=new Definition.Effect("archlich_rescue_missing_health","","add_value","","","",1.01,0,false,false,Map.of());
        assertThrows(IllegalArgumentException.class,()->MechanicalSpec.validate(bad));
    }
}
