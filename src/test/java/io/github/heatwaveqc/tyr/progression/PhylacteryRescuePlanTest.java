package io.github.heatwaveqc.tyr.progression;

import io.github.heatwaveqc.tyr.progression.foundation.PhylacteryRescuePlan;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PhylacteryRescuePlanTest {
    private static PhylacteryRescuePlan.Anchor anchor(String dimension,long pos,long time,boolean lesser,boolean loaded){
        return new PhylacteryRescuePlan.Anchor(dimension,pos,time,
            lesser?PhylacteryRescuePlan.Charge.LESSER:PhylacteryRescuePlan.Charge.GREATER,loaded);
    }
    @Test void deedCountsDistinctChargedDimensionsNotAnchorsOrLoadedChunks(){
        var a=anchor("minecraft:overworld",1,1,true,false);
        var b=anchor("minecraft:overworld",2,2,false,true);
        var c=anchor("minecraft:the_nether",1,3,true,false);
        var d=anchor("minecraft:the_end",1,4,false,true);
        var e=anchor("example:a",1,5,true,false);
        var f=anchor("example:b",1,6,true,false);
        assertFalse(new PhylacteryRescuePlan.Snapshot("example:local",false,List.of(a,b,c,d,e)).deedReady(5));
        assertTrue(new PhylacteryRescuePlan.Snapshot("example:local",false,List.of(a,b,c,d,e,f)).deedReady(5));
        assertFalse(new PhylacteryRescuePlan.Snapshot("example:local",false,List.of(a)).deedReady(0));
    }
    @Test void localNativePriorityEvenWhenLocalRecordFailedValidation(){
        var remote=anchor("minecraft:the_end",1,9,true,true);
        var local=anchor("minecraft:overworld",2,1,true,true);
        assertTrue(new PhylacteryRescuePlan.Snapshot("minecraft:overworld",true,List.of(remote)).remoteCandidates().isEmpty());
        assertTrue(new PhylacteryRescuePlan.Snapshot("minecraft:overworld",false,List.of(local,remote)).remoteCandidates().isEmpty());
        assertEquals(List.of(remote),new PhylacteryRescuePlan.Snapshot("minecraft:overworld",false,List.of(remote)).remoteCandidates());
    }
    @Test void remotePlanRetainsTypeAndRevalidationRequirement(){
        var older=anchor("example:a",1,1,false,true);
        var sameTime=anchor("example:b",2,2,true,false);
        var newest=anchor("example:a",3,2,false,true);
        var plan=new PhylacteryRescuePlan.Snapshot("example:local",false,List.of(older,sameTime,newest));
        assertEquals(List.of(newest,sameTime,older),plan.remoteCandidates());
        assertEquals(PhylacteryRescuePlan.Charge.GREATER,plan.remoteCandidates().getFirst().charge());
        assertFalse(sameTime.loadedConfirmed());
    }
}
