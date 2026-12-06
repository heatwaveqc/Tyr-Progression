package io.github.heatwaveqc.tyr.progression;

import io.github.heatwaveqc.tyr.progression.foundation.PhylacteryRescuePlan;
import static io.github.heatwaveqc.tyr.progression.foundation.PhylacteryRescuePlan.Charge.*;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PhylacteryRescuePlanTest {
    private static PhylacteryRescuePlan.Anchor anchor(String dimension,long pos,long time,boolean lesser,boolean loaded){
        return new PhylacteryRescuePlan.Anchor(dimension,pos,time,lesser?LESSER:GREATER,loaded);
    }
    @Test void deedCountsDistinctChargedDimensionsNotAnchorsOrLoadedChunks(){
        var a=anchor("minecraft:overworld",1,1,true,false);
        var b=anchor("minecraft:overworld",2,2,false,true);
        var c=anchor("minecraft:the_nether",1,3,true,false);
        var d=anchor("minecraft:the_end",1,4,false,true);
        var e=anchor("example:a",1,5,true,false);
        var f=anchor("example:b",1,6,true,false);
        assertFalse(new PhylacteryRescuePlan.Snapshot("example:local",Set.of(),List.of(a,b,c,d,e)).deedReady(5));
        assertTrue(new PhylacteryRescuePlan.Snapshot("example:local",Set.of(),List.of(a,b,c,d,e,f)).deedReady(5));
        assertFalse(new PhylacteryRescuePlan.Snapshot("example:local",Set.of(),List.of(a)).deedReady(0));
    }
    @Test void greaterThenArcaThenLesserRegardlessOfDimension(){
        assertEquals(List.of(PhylacteryRescuePlan.Stage.GREATER,PhylacteryRescuePlan.Stage.ARCA,
            PhylacteryRescuePlan.Stage.LESSER),PhylacteryRescuePlan.priority());
        var localLesser=anchor("minecraft:overworld",1,9,true,true);
        var remoteGreater=anchor("minecraft:the_end",1,1,false,true);
        var plan=new PhylacteryRescuePlan.Snapshot("minecraft:overworld",Set.of(LESSER),List.of(localLesser,remoteGreater));
        assertEquals(List.of(remoteGreater),plan.candidates(GREATER,true));
        assertTrue(plan.candidates(GREATER,false).isEmpty());
        assertEquals(List.of(localLesser),plan.candidates(LESSER,false));
    }
    @Test void localPriorityOnlyWithinChargeType(){
        var local=anchor("minecraft:overworld",2,1,false,true);
        var remote=anchor("minecraft:the_end",1,9,false,true);
        assertEquals(List.of(local),new PhylacteryRescuePlan.Snapshot("minecraft:overworld",Set.of(GREATER),List.of(local,remote)).candidates(GREATER,true));
        assertTrue(new PhylacteryRescuePlan.Snapshot("minecraft:overworld",Set.of(GREATER),List.of(remote)).candidates(GREATER,true).isEmpty());
        assertEquals(List.of(remote),new PhylacteryRescuePlan.Snapshot("minecraft:overworld",Set.of(LESSER),List.of(remote)).candidates(GREATER,true));
    }
    @Test void remotePlanRetainsTypeAndRevalidationRequirement(){
        var older=anchor("example:a",1,1,false,true);
        var lesser=anchor("example:b",2,2,true,false);
        var newest=anchor("example:a",3,2,false,true);
        var plan=new PhylacteryRescuePlan.Snapshot("example:local",Set.of(),List.of(older,lesser,newest));
        assertEquals(List.of(newest,older),plan.candidates(GREATER,true));
        assertEquals(List.of(lesser),plan.candidates(LESSER,true));
        assertFalse(lesser.loadedConfirmed());
    }
}
