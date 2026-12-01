package io.github.heatwaveqc.tyr.progression;
import io.github.heatwaveqc.tyr.progression.foundation.PhysicalMasteryMath;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class VirtualProtectionProviderTest {
    @Test void pinnedProviderRetainsPenetrationBuffer(){
        assertEquals(48,PhysicalMasteryMath.earnedProtection(48,true));
        assertEquals(48,PhysicalMasteryMath.earnedProtection(100,true));
        assertEquals(20,PhysicalMasteryMath.earnedProtection(48,false));
        assertEquals(0,PhysicalMasteryMath.earnedProtection(Double.NaN,true));
        assertEquals(51f,PhysicalMasteryMath.protection(3,PhysicalMasteryMath.earnedProtection(48,true)));
        // Native pinned rule: shred then flat pierce then cap, witness only.
        assertEquals(.25,1-Math.min(.85,(48*.75-6)*.025),1e-9);
        assertEquals(.65,1-Math.min(.85,(20*.75-1)*.025),1e-9);
    }
}
