package io.github.heatwaveqc.tyr.progression;
import io.github.heatwaveqc.tyr.progression.data.MechanicalSpec;
import io.github.heatwaveqc.tyr.progression.foundation.ServantResurrectionPolicy;
import io.github.heatwaveqc.tyr.progression.foundation.LethalRescuePolicy;
import io.github.heatwaveqc.tyr.progression.model.Definition;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class ServantResurrectionPolicyTest {
    private Definition.Effect effect(double chance){
        return new Definition.Effect("lich_servant_resurrection","","add_value","*","","",chance,0,false,false,Map.of());
    }
    @Test void schemaAndChanceBounds(){
        assertTrue(MechanicalSpec.known("lich_servant_resurrection"));
        assertDoesNotThrow(()->MechanicalSpec.validate(effect(.1)));
        for(double invalid:new double[]{0,-1,.51,Double.NaN,Double.POSITIVE_INFINITY})
            assertThrows(IllegalArgumentException.class,()->MechanicalSpec.validate(effect(invalid)));
        for(int rank=1;rank<=5;rank++){
            double chance=rank*.1;
            assertTrue(ServantResurrectionPolicy.roll(chance,Math.nextDown(chance)));
            assertFalse(ServantResurrectionPolicy.roll(chance,chance));
        }
        assertFalse(ServantResurrectionPolicy.roll(0,0));
        assertFalse(ServantResurrectionPolicy.roll(Double.NaN,0));
        assertFalse(ServantResurrectionPolicy.roll(1,.5));
        assertFalse(ServantResurrectionPolicy.roll(.5,-.1));
    }
    @Test void repeatAttemptsDoNotConsumeAQuotaAndRestoreHalfHealth(){
        for(int i=0;i<8;i++)assertTrue(ServantResurrectionPolicy.roll(.5,.49));
        assertFalse(ServantResurrectionPolicy.roll(.5,.5));
        assertEquals(20,LethalRescuePolicy.health(40,.5));
        assertEquals(1,LethalRescuePolicy.health(1,.5));
        assertEquals(0,LethalRescuePolicy.health(Double.NaN,.5));
    }
}
