package io.github.heatwaveqc.tyr.progression;
import io.github.heatwaveqc.tyr.progression.foundation.PhysicalCombatWeight;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PhysicalCombatWeightTest {
    private static BigDecimal n(String v){return new BigDecimal(v);}
    private static void eq(String v,BigDecimal actual){assertEquals(0,n(v).compareTo(actual));}
    @Test void physicalFightUsesLowestObservedWeight(){
        var a=PhysicalCombatWeight.hit(null,true,"a",n("3"));
        var b=PhysicalCombatWeight.hit(a,false,"a",n("1.5"));
        var c=PhysicalCombatWeight.hit(b,false,"a",n("3"));
        eq("1.5",c.rewardMultiplier("a"));
        eq("1",c.rewardMultiplier("b"));
    }
    @Test void unobservedOrMixedCombatCannotMultiplyWholeKill(){
        var a=PhysicalCombatWeight.hit(null,true,"a",n("3"));
        for(var invalid:new PhysicalCombatWeight[]{
            PhysicalCombatWeight.hit(null,false,"a",n("3")),
            PhysicalCombatWeight.hit(a,false,"",n("1")),
            PhysicalCombatWeight.hit(a,false,"b",n("3")),
            PhysicalCombatWeight.hit(null,true,"a",n("4")),
            PhysicalCombatWeight.invalid()
        }){
            eq("1",invalid.rewardMultiplier("a"));
            eq("1",PhysicalCombatWeight.hit(invalid,false,"a",n("3")).rewardMultiplier("a"));
        }
    }
}
