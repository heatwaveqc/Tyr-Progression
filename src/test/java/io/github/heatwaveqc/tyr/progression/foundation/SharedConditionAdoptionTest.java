package io.github.heatwaveqc.tyr.progression.foundation;

import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static io.github.heatwaveqc.tyr.progression.foundation.Condition.Result.*;

class SharedConditionAdoptionTest {
    @Test void legacyAndSharedAlgebraAgreeForEveryPair(){
        for(var a:Condition.Result.values())for(var b:Condition.Result.values()){
            Condition<Object> x=c->a,y=c->b;
            assertEquals(a,Condition.fromShared(x.shared()).evaluate(null));
            assertEquals(io.github.heatwaveqc.tyr.library.condition.Condition.and(List.of(x.shared(),y.shared())).evaluate(null).name(),Condition.and(List.of(x,y)).evaluate(null).name());
            assertEquals(io.github.heatwaveqc.tyr.library.condition.Condition.or(List.of(x.shared(),y.shared())).evaluate(null).name(),Condition.or(List.of(x,y)).evaluate(null).name());
            assertEquals(io.github.heatwaveqc.tyr.library.condition.Condition.not(x.shared()).evaluate(null).name(),Condition.not(x).evaluate(null).name());
        }
        assertEquals(UNAVAILABLE,Condition.not((Condition<Object>)c->UNAVAILABLE).evaluate(null));
    }
    @Test void comparisonFacadeRetainsKeysAndExactLong(){
        for(var op:Comparison.values())assertEquals(op,Comparison.fromKey(op.getKey()));
        assertTrue(Comparison.GREATER.test(Long.MAX_VALUE,Long.MAX_VALUE-1));
        assertFalse(Comparison.EQUAL.test(Double.NaN,Double.NaN));
    }
}
