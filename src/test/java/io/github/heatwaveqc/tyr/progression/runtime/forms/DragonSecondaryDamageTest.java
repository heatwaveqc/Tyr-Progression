package io.github.heatwaveqc.tyr.progression.runtime.forms;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class DragonSecondaryDamageTest {
    @Test void approvedRankCurveScalesOnlyPositiveDamage(){
        for(int rank=0;rank<=10;rank++)
            assertEquals(10*(1+.2*rank),DragonSecondaryDamage.scale(10,.2*rank),1e-5);
        assertEquals(0,DragonSecondaryDamage.scale(0,2));
        assertEquals(-1,DragonSecondaryDamage.scale(-1,2));
        assertEquals(10,DragonSecondaryDamage.scale(10,Double.NaN));
        assertEquals(100,DragonSecondaryDamage.scale(10,99));
        assertEquals(Float.MAX_VALUE,DragonSecondaryDamage.scale(Float.MAX_VALUE,2));
    }
    @Test void exactBlastScopeIsolatedAcrossTargetsNestedBlastsAndExceptions(){
        Object world=new Object(),otherWorld=new Object(),source=new Object(),otherSource=new Object();
        assertEquals(0,DragonSecondaryDamage.scoped(world,source));
        DragonSecondaryDamage.around(world,source,2,()->{
            assertEquals(2,DragonSecondaryDamage.scoped(world,source));
            assertEquals(0,DragonSecondaryDamage.scoped(otherWorld,source));
            assertEquals(0,DragonSecondaryDamage.scoped(world,otherSource));
            assertThrows(IllegalStateException.class,()->DragonSecondaryDamage.around(world,otherSource,0,()->{
                assertEquals(0,DragonSecondaryDamage.scoped(world,source));
                assertEquals(0,DragonSecondaryDamage.scoped(world,otherSource));
                throw new IllegalStateException("cancelled nested call");
            }));
            assertEquals(2,DragonSecondaryDamage.scoped(world,source));
            assertEquals(30,DragonSecondaryDamage.scale(10,DragonSecondaryDamage.scoped(world,source)));
            return null;
        });
        assertEquals(0,DragonSecondaryDamage.scoped(world,source));
    }
}
