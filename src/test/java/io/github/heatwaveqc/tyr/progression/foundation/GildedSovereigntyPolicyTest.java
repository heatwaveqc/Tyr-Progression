package io.github.heatwaveqc.tyr.progression.foundation;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class GildedSovereigntyPolicyTest {
    @Test void strongerBonusesAndBounds(){
        assertEquals(15,GildedSovereigntyPolicy.bonus(10,1.5));
        assertEquals(.5,GildedSovereigntyPolicy.factor(.5));
        assertEquals(0,GildedSovereigntyPolicy.factor(1));
        assertEquals(10f,GildedSovereigntyPolicy.healing(4,1.5));
        assertEquals(0,GildedSovereigntyPolicy.bonus(-1,1.5));
        assertEquals(8f,GildedLivelihoodPolicy.saturation(20,2,4,1.5),.00001f);
    }
    @Test void rocketBonusRequiresMatchingRecordedCrossbowOwner(){
        var owner=new java.util.UUID(0,1);
        var other=new java.util.UUID(0,2);
        assertEquals(15,GildedSovereigntyPolicy.crossbowRocketBonus(10,1.5,owner,owner));
        assertEquals(0,GildedSovereigntyPolicy.crossbowRocketBonus(10,1.5,null,owner));
        assertEquals(0,GildedSovereigntyPolicy.crossbowRocketBonus(10,1.5,owner,other));
        assertEquals(0,GildedSovereigntyPolicy.crossbowRocketBonus(10,0,owner,owner));
        assertEquals(0,GildedSovereigntyPolicy.crossbowRocketBonus(0,1.5,owner,owner));
    }
    @Test void royalAuthorityDefendsAgainstNonGildedPlayers(){
        assertTrue(GildedSovereigntyPolicy.royalTarget(true,false,true,false));
        assertFalse(GildedSovereigntyPolicy.royalTarget(true,true,true,false));
        assertFalse(GildedSovereigntyPolicy.royalTarget(true,false,false,false));
        assertTrue(GildedSovereigntyPolicy.royalTarget(false,false,false,true));
        assertFalse(GildedSovereigntyPolicy.royalTarget(false,false,false,false));
    }
    @Test void explodingStopsOnFirstFailureAndRespectsBudget(){
        double[] samples={.1,.2,.49,.5,.1};int[] i={0};
        assertEquals(3,PiglinBarterPolicy.exploding(.5,64,()->samples[i[0]++]));
        assertEquals(4,i[0]);
        assertEquals(0,PiglinBarterPolicy.exploding(.5,64,()->.5));
        assertEquals(64,PiglinBarterPolicy.exploding(.5,1000,()->0));
        assertEquals(2,PiglinBarterPolicy.exploding(.5,2,()->0));
    }
}
