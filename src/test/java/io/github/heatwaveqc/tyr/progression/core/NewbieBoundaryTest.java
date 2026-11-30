package io.github.heatwaveqc.tyr.progression.core;

import io.github.heatwaveqc.tyr.progression.data.TimedEnrollment;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class NewbieBoundaryTest {
    @Test void stageAndDestinationAreIndependentOfOrigin(){
        var denied=NewbieBoundary.DEFAULT_DENIED_DIMENSIONS;
        assertFalse(NewbieBoundary.mayTravel(true,"minecraft:overworld","minecraft:the_nether",denied));
        assertFalse(NewbieBoundary.mayTravel(true,"minecraft:overworld","minecraft:the_end",denied));
        assertFalse(NewbieBoundary.mayTravel(true,"example:world","minecraft:the_end",denied));
        assertTrue(NewbieBoundary.mayTravel(false,"minecraft:overworld","minecraft:the_end",denied));
        assertTrue(NewbieBoundary.mayTravel(true,"minecraft:overworld","example:world",denied));
        assertTrue(NewbieBoundary.mayTravel(true,"minecraft:the_nether","minecraft:overworld",denied));
        assertTrue(NewbieBoundary.mayTravel(true,"minecraft:the_nether","minecraft:the_nether",denied));
        assertFalse(NewbieBoundary.mayEnter(true,"minecraft:the_nether",denied));
    }
    @Test void optionalDimensionsAreDeclarativeAndOverworldIsSafe(){
        assertFalse(NewbieBoundary.mayEnter(true,"example:world",List.of("example:world")));
        assertTrue(NewbieBoundary.mayEnter(false,"example:world",List.of("example:world")));
        assertTrue(NewbieBoundary.mayEnter(true,"minecraft:the_end",List.of()));
        assertTrue(NewbieBoundary.mayEnter(true,"minecraft:overworld",List.of("minecraft:overworld")));
        assertTrue(NewbieBoundary.validDeniedDimension("example:world"));
        assertFalse(NewbieBoundary.validDeniedDimension("minecraft:overworld"));
        assertFalse(NewbieBoundary.validDeniedDimension("bad id"));
        assertFalse(NewbieBoundary.validDeniedDimension(null));
    }
    @Test void onlyGraduatedRealEligiblePlayersMayInitiate(){
        assertTrue(NewbieBoundary.mayInitiate(false,false,false,true,false));
        assertFalse(NewbieBoundary.mayInitiate(true,false,false,true,false));
        assertFalse(NewbieBoundary.mayInitiate(false,true,false,true,false));
        assertFalse(NewbieBoundary.mayInitiate(false,false,true,true,false));
        assertFalse(NewbieBoundary.mayInitiate(false,false,false,false,false));
        assertFalse(NewbieBoundary.mayInitiate(false,false,false,true,true));
    }
    @Test void preGraduationMeditationCannotCountTowardFreshRite(){
        for(int window:List.of(1,2)){
            int ticks=0;
            for(int i=0;i<199;i++)ticks=TimedEnrollment.nextTicks(window,ticks,window,
                NewbieBoundary.mayInitiate(true,false,false,true,false));
            assertEquals(0,ticks);
            for(int i=0;i<199;i++)ticks=TimedEnrollment.nextTicks(window,ticks,window,
                NewbieBoundary.mayInitiate(false,false,false,true,false));
            assertEquals(199,ticks);
            assertEquals(200,TimedEnrollment.nextTicks(window,ticks,window,true));
        }
    }
}
