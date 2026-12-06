package io.github.heatwaveqc.tyr.progression.foundation;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class LavaTreasurePolicyTest {
    @Test void addsFortyPercentagePointsAndPreservesRelativeNonTreasureWeights(){
        int[] weights={10,5,85};
        assertEquals(1,LavaTreasurePolicy.choose(weights,1,.4,.4499));
        assertEquals(0,LavaTreasurePolicy.choose(weights,1,.4,.45));
        assertEquals(0,LavaTreasurePolicy.choose(weights,1,.4,.5078));
        assertEquals(2,LavaTreasurePolicy.choose(weights,1,.4,.508));
        assertEquals(2,LavaTreasurePolicy.choose(weights,1,.4,.9999));
        assertEquals(-1,LavaTreasurePolicy.choose(new int[]{10,0,85},1,.4,0));
        assertEquals(1,LavaTreasurePolicy.choose(new int[]{1,99,0},1,.4,.9999));
    }
    @Test void exactThreeUnconditionalCategoryReferencesOnly(){
        String json="""
            {"rolls":1,"entries":[{"type":"minecraft:loot_table","value":"fixture:fish"},
            {"type":"minecraft:loot_table","value":"fixture:treasure"},{"type":"minecraft:loot_table","value":"fixture:junk"}]}
            """;
        assertEquals(java.util.List.of("fish","treasure","junk"),LavaTreasurePolicy.categories(JsonParser.parseString(json).getAsJsonObject(),"fixture:"));
        assertTrue(LavaTreasurePolicy.categories(JsonParser.parseString(json.replace("fixture:junk","fixture:rare")).getAsJsonObject(),"fixture:").isEmpty());
        assertTrue(LavaTreasurePolicy.categories(JsonParser.parseString(json.replace("\"rolls\":1","\"rolls\":2")).getAsJsonObject(),"fixture:").isEmpty());
    }
}
