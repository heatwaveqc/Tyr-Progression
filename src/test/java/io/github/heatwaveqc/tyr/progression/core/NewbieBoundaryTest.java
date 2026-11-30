package io.github.heatwaveqc.tyr.progression.core;

import io.github.heatwaveqc.tyr.progression.data.TimedEnrollment;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class NewbieBoundaryTest {
    @Test void approvedUnifiedWhitelist(){
        var allowed=NewbieBoundary.DEFAULT_ALLOWED_DIMENSIONS;
        assertEquals(List.of("minecraft:overworld","aether:the_aether","the_bumblezone:the_bumblezone",
            "twilightforest:twilight_forest","theaurorian:the_aurorian",
            "eternal_starlight:starlight","unicornacademy:unicorn_island"),allowed);
        for(String destination:allowed)
            assertTrue(NewbieBoundary.mayTravel(true,"minecraft:overworld",destination,allowed));
        for(String destination:List.of("minecraft:the_nether","minecraft:the_end","deeperdarker:otherside",
                "wardentools:abyssdim","voidscape:void","neovitae:dungeon",
                "pastel:deeper_down","witchery:dream_world","example:future_dimension")){
            assertFalse(NewbieBoundary.mayTravel(true,"minecraft:overworld",destination,allowed));
            assertTrue(NewbieBoundary.mayTravel(false,"minecraft:overworld",destination,allowed));
        }
        assertFalse(NewbieBoundary.mayTravel(true,"the_bumblezone:the_bumblezone","minecraft:the_end",allowed));
        assertTrue(NewbieBoundary.mayTravel(true,"minecraft:the_nether","minecraft:overworld",allowed));
        assertTrue(NewbieBoundary.mayTravel(true,"minecraft:the_nether","minecraft:the_nether",allowed));
        assertFalse(NewbieBoundary.mayEnter(true,"minecraft:the_nether",allowed));
    }
    @Test void optionalDimensionsAreExplicitAndOverworldIsSafe(){
        assertTrue(NewbieBoundary.mayEnter(true,"example:world",List.of("example:world")));
        assertFalse(NewbieBoundary.mayEnter(true,"example:world",List.of()));
        assertFalse(NewbieBoundary.mayEnter(true,"minecraft:the_end",List.of()));
        assertTrue(NewbieBoundary.mayEnter(false,"example:world",List.of()));
        assertTrue(NewbieBoundary.mayEnter(true,"minecraft:overworld",List.of()));
        assertTrue(NewbieBoundary.validAllowedDimension("example:world"));
        assertTrue(NewbieBoundary.validAllowedDimension("minecraft:overworld"));
        assertFalse(NewbieBoundary.validAllowedDimension("bad id"));
        assertFalse(NewbieBoundary.validAllowedDimension(null));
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
