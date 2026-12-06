package io.github.heatwaveqc.tyr.progression;

import io.github.heatwaveqc.tyr.progression.foundation.DeathRetributionPolicy;
import io.github.heatwaveqc.tyr.progression.data.MechanicalSpec;
import io.github.heatwaveqc.tyr.progression.model.Definition;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class DeathRetributionPolicyTest {
    @Test void allFiveRanksAndExactExpiry(){
        for(int rank=1;rank<=5;rank++){
            var benefit=DeathRetributionPolicy.benefit(rank,120,.8);
            assertEquals(rank*120,benefit.ticks());
            assertEquals(rank*.8,benefit.bonus(),1e-9);
            var w=DeathRetributionPolicy.start(1000,benefit);
            assertTrue(DeathRetributionPolicy.active(w,1000,benefit));
            assertEquals((float)(10*(1+rank*.8)),DeathRetributionPolicy.damage(10,w,1000,benefit),.0001f);
            assertTrue(DeathRetributionPolicy.active(w,w.until()-1,benefit));
            assertFalse(DeathRetributionPolicy.active(w,w.until(),benefit));
            assertEquals(10f,DeathRetributionPolicy.damage(10,w,w.until(),benefit));
        }
    }
    @Test void persistedDeadlineRefreshesNotStacksAndRejectsRollback(){
        var b=DeathRetributionPolicy.benefit(5,120,.8);
        var first=DeathRetributionPolicy.start(1000,b);
        var loaded=DeathRetributionPolicy.Window.decode(first.encode());
        assertEquals(first,loaded);
        var tiny=DeathRetributionPolicy.start(1000,DeathRetributionPolicy.benefit(1,120,1e-8));
        assertTrue(tiny.encode().matches("[a-z0-9_./-]+"));
        assertEquals(tiny,DeathRetributionPolicy.Window.decode(tiny.encode()));
        assertFalse(loaded.active(999));assertTrue(loaded.active(1599));assertFalse(loaded.active(1600));
        var refresh=DeathRetributionPolicy.start(1200,b);
        assertEquals(1800,refresh.until());assertEquals(4,refresh.bonus());
        assertEquals(50f,DeathRetributionPolicy.damage(10,refresh,1200,b));
        assertFalse(DeathRetributionPolicy.Window.decode("1000/99999999/4").active(1000));
        assertFalse(DeathRetributionPolicy.Window.decode("1000/1600/NaN").active(1000));
        assertFalse(DeathRetributionPolicy.Window.decode("bad").active(1000));
    }
    @Test void liveEntitlementAndNumericalBounds(){
        var b=DeathRetributionPolicy.benefit(5,120,.8);
        var w=DeathRetributionPolicy.start(10,b);
        var one=DeathRetributionPolicy.benefit(1,120,.8);
        assertEquals(18f,DeathRetributionPolicy.damage(10,w,10,one),.0001f);
        assertFalse(DeathRetributionPolicy.active(w,130,one));
        assertFalse(DeathRetributionPolicy.active(w,10,DeathRetributionPolicy.benefit(0,120,.8)));
        assertEquals(Float.MAX_VALUE,DeathRetributionPolicy.damage(Float.MAX_VALUE,w,10,b));
        assertEquals(0f,DeathRetributionPolicy.damage(0,w,10,b));
        assertEquals(1200,DeathRetributionPolicy.benefit(Integer.MAX_VALUE,1200,4).ticks());
    }
    private static Definition.Effect effect(double bonus,Map<String,String> params){
        return new Definition.Effect("archlich_death_retribution","","add_value","","","",bonus,0,false,false,params);
    }
    @Test void strictSchema(){
        assertDoesNotThrow(()->MechanicalSpec.validate(effect(.8,Map.of("duration_ticks_per_rank","120"))));
        assertThrows(IllegalArgumentException.class,()->MechanicalSpec.validate(effect(0,Map.of())));
        assertThrows(IllegalArgumentException.class,()->MechanicalSpec.validate(effect(4.01,Map.of())));
        assertThrows(IllegalArgumentException.class,()->MechanicalSpec.validate(effect(.8,Map.of("duration_ticks_per_rank","0"))));
        assertThrows(IllegalArgumentException.class,()->MechanicalSpec.validate(effect(.8,Map.of("cooldown","1"))));
    }
}
