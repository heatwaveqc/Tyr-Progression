package io.github.heatwaveqc.tyr.progression.foundation;

import com.google.gson.JsonParser;
import io.github.heatwaveqc.tyr.progression.data.PathJson;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class GildedLivelihoodPolicyTest {
    @Test void onlyNewNativeTimersAreShortened(){
        assertEquals(80,GildedLivelihoodPolicy.wait(0,100,.2));
        assertEquals(99,GildedLivelihoodPolicy.wait(100,99,.2));
        assertEquals(0,GildedLivelihoodPolicy.wait(1,0,.2));
        assertEquals(1,GildedLivelihoodPolicy.wait(0,1,.2));
    }
    @Test void saturationUsesTheoreticalPointsAndVanillaCap(){
        assertEquals(5.6f,GildedLivelihoodPolicy.saturation(20,5,4,.15),.00001f);
        assertEquals(10f,GildedLivelihoodPolicy.saturation(10,9.8f,4,.15),.00001f);
        assertEquals(5f,GildedLivelihoodPolicy.saturation(20,5,0,.15));
    }
    @Test void oneWearNeverRepairsOrRollsOnZero(){
        assertEquals(0,GildedLivelihoodPolicy.rodWear(1,.2,.199));
        assertEquals(1,GildedLivelihoodPolicy.rodWear(2,.2,0));
        assertEquals(1,GildedLivelihoodPolicy.rodWear(1,.2,.2));
        assertEquals(0,GildedLivelihoodPolicy.rodWear(0,.2,0));
    }
    private static void parse(String fx){
        PathJson.read("fixture:livelihood",JsonParser.parseString("{\"schema\":1,\"rank_xp\":[0,10],\"skills\":[{\"id\":\"fixture:skill\",\"max_rank\":2,\"effects\":["+fx+"]}]}").getAsJsonObject());
    }
    @Test void newEffectsParseAndRejectUnsafeRates(){
        assertDoesNotThrow(()->parse("{\"type\":\"gold_food_heal\",\"per_rank\":0.5}"));
        assertDoesNotThrow(()->parse("{\"type\":\"nether_food_saturation\",\"per_rank\":0.05}"));
        assertDoesNotThrow(()->parse("{\"type\":\"lava_bite_speed\",\"per_rank\":0.04}"));
        assertThrows(IllegalArgumentException.class,()->parse("{\"type\":\"lava_rod_conservation\",\"per_rank\":1.1}"));
    }
}
