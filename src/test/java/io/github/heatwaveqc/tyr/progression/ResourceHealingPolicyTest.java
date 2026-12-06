package io.github.heatwaveqc.tyr.progression;

import io.github.heatwaveqc.tyr.progression.foundation.ResourceHealingPolicy;
import io.github.heatwaveqc.tyr.progression.model.Definition;
import io.github.heatwaveqc.tyr.progression.data.MechanicalSpec;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ResourceHealingPolicyTest {
    private static Definition.Effect effect(String provider,double rank,Map<String,String> params){
        return new Definition.Effect(ResourceHealingPolicy.TYPE,"","add_value",provider,"","",rank,0,false,false,params);
    }
    @Test void configurableProviderRateIntervalAndCost(){
        var iron=effect("irons_spellbooks:mana",.5,Map.of("cost_per_hp","10"));
        assertDoesNotThrow(()->MechanicalSpec.validate(iron));
        var s=ResourceHealingPolicy.read(iron);
        assertEquals("irons_spellbooks:mana",s.provider());
        assertEquals(10,s.costPerHp());
        assertEquals(20,s.intervalTicks());
        for(int rank=1;rank<=10;rank++)
            assertEquals(rank*.5,ResourceHealingPolicy.pulse(rank*.5,s.intervalTicks(),s.maximumRate()));
        var alternate=ResourceHealingPolicy.read(effect("psi:personal",2,Map.of(
            "cost_per_hp","20","interval_ticks","10","max_hp_per_second","3")));
        assertEquals("psi:personal",alternate.provider());
        assertEquals(1.5,ResourceHealingPolicy.pulse(10,alternate.intervalTicks(),alternate.maximumRate()));
        assertThrows(IllegalArgumentException.class,()->ResourceHealingPolicy.read(effect("*",1,Map.of("cost_per_hp","1"))));
        assertThrows(IllegalArgumentException.class,()->ResourceHealingPolicy.read(effect("psi:personal",1,Map.of())));
        assertThrows(IllegalArgumentException.class,()->ResourceHealingPolicy.read(effect("psi:personal",1,Map.of("cost_per_hp","0"))));
        assertThrows(IllegalArgumentException.class,()->ResourceHealingPolicy.read(effect("psi:personal",1,Map.of("cost_per_hp","1","interval_ticks","0"))));
    }
    @Test void fullHealthPartialFundsAndNativeQuantization(){
        assertEquals(20f,ResourceHealingPolicy.target(20,20,5));
        assertEquals(20f,ResourceHealingPolicy.target(19,20,5));
        assertEquals(0,ResourceHealingPolicy.request(0,10,100,0));
        assertEquals(50,ResourceHealingPolicy.request(5,10,100,0));
        assertEquals(3,ResourceHealingPolicy.request(5,10,3,1));
        assertEquals(2,ResourceHealingPolicy.request(.29,10,100,1));
        assertEquals(0,ResourceHealingPolicy.request(.01,10,100,1));
        assertEquals(.3,ResourceHealingPolicy.fundedHp(5,3,10),1e-12);
        assertEquals(0,ResourceHealingPolicy.fundedHp(5,0,10));
        assertEquals(5,ResourceHealingPolicy.fundedHp(5,1000,10));
        float target=ResourceHealingPolicy.target(10,20,.3);
        assertTrue(target>=10&&((double)target-10)<=.3);
        assertEquals(0f,ResourceHealingPolicy.target(0,20,5));
    }
}
