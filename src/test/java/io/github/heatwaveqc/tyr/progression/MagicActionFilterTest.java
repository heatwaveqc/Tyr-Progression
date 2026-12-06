package io.github.heatwaveqc.tyr.progression;

import io.github.heatwaveqc.tyr.progression.data.MagicActionFilter;
import io.github.heatwaveqc.tyr.progression.data.MechanicalSpec;
import io.github.heatwaveqc.tyr.progression.foundation.MagicSkillMath;
import io.github.heatwaveqc.tyr.progression.mxp.core.AnsThriftMath;
import io.github.heatwaveqc.tyr.progression.model.Definition;
import java.util.Map;
import java.util.Set;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MagicActionFilterTest {
    private static final String DARK="tyr_progression:magic/demonic",BLOOD="tyr_progression:magic/blood",
        HOLY="tyr_progression:magic/holy",NEUTRAL="tyr_progression:magic/arcane";
    private static Definition.Effect effect(String type,Map<String,String> params){
        return new Definition.Effect(type,"","add_value","irons_spellbooks:spell","","",.06,0,false,false,params);
    }
    @Test void exactPositiveAndConflictPolicyKeepsLegacyUnchanged(){
        for(String type:List.of("magic_cost_discount","magic_cast_time_reduction","magic_cooldown_reduction")){
            var scoped=effect(type,Map.of("required_affinities",DARK+","+BLOOD,"excluded_affinities",HOLY));
            assertDoesNotThrow(()->MechanicalSpec.validate(scoped));
            assertTrue(MagicActionFilter.matches(scoped,Set.of(DARK,BLOOD)));
            assertTrue(MagicActionFilter.matches(scoped,Set.of(BLOOD,NEUTRAL)));
            assertFalse(MagicActionFilter.matches(scoped,Set.of(DARK,HOLY)));
            assertFalse(MagicActionFilter.matches(scoped,Set.of(HOLY)));
            assertFalse(MagicActionFilter.matches(scoped,Set.of(NEUTRAL)));
            assertFalse(MagicActionFilter.matches(scoped,Set.of()));
            assertTrue(MagicActionFilter.matches(effect(type,Map.of()),Set.of()));
        }
    }
    @Test void goetyNativeCostAdapterIsReachableThroughSchema(){
        var params=Map.of("required_affinities",DARK,"excluded_affinities",HOLY);
        for(String selector:List.of("goety:spell","goety:unknown")){
            var fx=new Definition.Effect("magic_cost_discount","","add_value",selector,"","",.06,0,false,false,params);
            if(selector.equals("goety:spell")) {
                assertDoesNotThrow(()->MechanicalSpec.validate(fx));
                assertTrue(MagicActionFilter.matches(fx,Set.of(DARK)));
                assertFalse(MagicActionFilter.matches(fx,Set.of(DARK,HOLY)));
            } else assertThrows(IllegalArgumentException.class,()->MechanicalSpec.validate(fx));
        }
    }
    @Test void malformedFiltersRejected(){
        for(var p:List.of(Map.of("excluded_affinities",HOLY),Map.of("required_affinities",""),
            Map.of("required_affinities",DARK+","+DARK),Map.of("required_affinities","*"),
            Map.of("required_affinities",DARK,"excluded_affinities",DARK)))
            assertThrows(IllegalArgumentException.class,()->MechanicalSpec.validate(effect("magic_cost_discount",p)));
        assertThrows(IllegalArgumentException.class,()->MechanicalSpec.validate(effect("magic_resource_capacity",Map.of("required_affinities",DARK))));
    }
    @Test void paidCostAndTimerFloorsPreserveNativeUnits(){
        for(int rank=0;rank<=10;rank++){
            double rate=.06*rank;
            assertEquals(100-6*rank,Math.round(100*AnsThriftMath.factor(rate)));
            assertEquals(1,MagicSkillMath.reduce(1,rate,.95));
            assertEquals(0,MagicSkillMath.reduce(0,rate,.95));
        }
        assertEquals(10,MagicSkillMath.reduce(100,.9,.95));
        assertEquals(25,MagicSkillMath.reduce(100,.75,.95));
        assertEquals(5,MagicSkillMath.reduce(100,1.25,.95));
    }
}
