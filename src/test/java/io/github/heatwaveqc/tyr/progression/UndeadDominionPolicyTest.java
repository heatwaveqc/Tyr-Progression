package io.github.heatwaveqc.tyr.progression;
import io.github.heatwaveqc.tyr.progression.data.MechanicalSpec;
import io.github.heatwaveqc.tyr.progression.foundation.UndeadDominionPolicy;
import io.github.heatwaveqc.tyr.progression.model.Definition;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class UndeadDominionPolicyTest {
    private Definition.Effect effect(double amount,String weapon){
        return new Definition.Effect("lich_servant_looting","","add_value","*",weapon,"",amount,0,false,false,Map.of());
    }
    @Test void registeredSchemaAndIntegerRanks(){
        assertTrue(MechanicalSpec.known("lich_servant_looting"));
        assertDoesNotThrow(()->MechanicalSpec.validate(effect(1,"")));
        for(double invalid:new double[]{0,-1,.5,6,Double.NaN,Double.POSITIVE_INFINITY})
            assertThrows(IllegalArgumentException.class,()->MechanicalSpec.validate(effect(invalid,"")));
        assertThrows(IllegalArgumentException.class,()->MechanicalSpec.validate(effect(1,"minecraft:stick")));
    }
    @Test void addsFiveVirtualLevelsAtMostAndPreservesNative(){
        for(int rank=0;rank<=5;rank++){
            assertEquals(rank,UndeadDominionPolicy.looting(rank));
            assertEquals(3+rank,UndeadDominionPolicy.addLooting(3,rank));
        }
        assertEquals(5,UndeadDominionPolicy.looting(99));
        assertEquals(0,UndeadDominionPolicy.looting(Double.NaN));
        assertEquals(0,UndeadDominionPolicy.looting(-2));
        assertEquals(Integer.MAX_VALUE,UndeadDominionPolicy.addLooting(Integer.MAX_VALUE,5));
    }
}
