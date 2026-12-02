package io.github.heatwaveqc.tyr.progression.core;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class NightVisionProjectionTest {
    @Test void sourcesCombineWithoutPathSpecificLogic() {
        assertEquals(-1, NightVisionProjection.combine(false,-1));
        assertEquals(0, NightVisionProjection.combine(true,-1));
        assertEquals(2, NightVisionProjection.combine(false,2));
        assertEquals(2, NightVisionProjection.combine(true,2));
    }

    @Test void remainsUntilExplicitRevocationWithoutRenewal() {
        var projection=new NightVisionProjection<Object>();
        Object player=new Object();
        projection.accept(player,"overworld","overworld",0);
        for(int i=0;i<10000;i++)assertEquals(0,projection.amplifier(player,"overworld",true,false));
        projection.accept(player,"overworld","overworld",-1);
        assertEquals(-1,projection.amplifier(player,"overworld",true,false));
    }

    @Test void debuffsSuppressButDoNotRevokeEntitlement() {
        var projection=new NightVisionProjection<Object>();
        Object player=new Object();
        projection.accept(player,"overworld","overworld",2);
        assertEquals(-1,projection.amplifier(player,"overworld",true,true));
        assertEquals(-1,projection.amplifier(player,"overworld",false,false));
        assertEquals(2,projection.amplifier(player,"overworld",true,false));
    }

    @Test void lifecycleAndWrongOwnerFailClosed() {
        var projection=new NightVisionProjection<Object>();
        Object player=new Object(), replacement=new Object();
        projection.accept(player,"overworld","overworld",0);
        assertEquals(-1,projection.amplifier(replacement,"overworld",true,false));
        assertEquals(-1,projection.amplifier(player,"nether",true,false));
        projection.clear();
        assertEquals(-1,projection.amplifier(player,"overworld",true,false));
        projection.accept(replacement,"nether","nether",1);
        assertEquals(1,projection.amplifier(replacement,"nether",true,false));
        projection.accept(replacement,"nether","overworld",1);
        assertEquals(-1,projection.amplifier(replacement,"nether",true,false));
        projection.accept(replacement,"nether","nether",10);
        assertEquals(-1,projection.amplifier(replacement,"nether",true,false));
    }
}
