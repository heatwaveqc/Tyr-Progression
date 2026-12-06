package io.github.heatwaveqc.tyr.progression;

import io.github.heatwaveqc.tyr.progression.data.schema.SpecializedSchemas;
import io.github.heatwaveqc.tyr.progression.foundation.HealthModifierPolicy;
import io.github.heatwaveqc.tyr.progression.foundation.MagicSkillMath;
import io.github.heatwaveqc.tyr.progression.model.Definition;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class LichServantHealthContractTest {
    private static Definition.Effect effect(double amount,String weapon){
        return new Definition.Effect("lich_servant_health","","add_multiplied_total","*",weapon,"",
            amount,0,false,false,Map.of());
    }
    @Test void optionalServantHealthSchemaIsRegisteredAndBounded(){
        assertTrue(SpecializedSchemas.known("lich_servant_health"));
        assertDoesNotThrow(()->SpecializedSchemas.validate(effect(.1,"")));
        assertThrows(IllegalArgumentException.class,()->SpecializedSchemas.validate(effect(-.1,"")));
        assertThrows(IllegalArgumentException.class,()->SpecializedSchemas.validate(effect(1.01,"")));
        assertThrows(IllegalArgumentException.class,()->SpecializedSchemas.validate(effect(Double.NaN,"")));
        assertThrows(IllegalArgumentException.class,()->SpecializedSchemas.validate(effect(.1,"minecraft:stick")));
    }
    @Test void approvedRankContributionAndNoFreeHealOnReconciliation(){
        for(int rank=0;rank<=10;rank++)
            assertEquals(rank/10.0,MagicSkillMath.cap(rank*.1,1),1e-9);
        assertEquals(1,MagicSkillMath.cap(2,1));
        assertEquals(0,MagicSkillMath.cap(Double.NaN,1));
        assertEquals(12f,HealthModifierPolicy.clamp(12f,40f));
        assertEquals(20f,HealthModifierPolicy.clamp(35f,20f));
        assertEquals(20f,HealthModifierPolicy.clamp(20f,40f));
    }
}
