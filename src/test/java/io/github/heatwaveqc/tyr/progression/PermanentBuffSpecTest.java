package io.github.heatwaveqc.tyr.progression;

import io.github.heatwaveqc.tyr.progression.data.PathJson;
import io.github.heatwaveqc.tyr.progression.data.PermanentBuffSpec;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PermanentBuffSpecTest {
    private static io.github.heatwaveqc.tyr.progression.model.Definition.Effect parse(String fx){
        return PathJson.read("test:buffs",JsonParser.parseString(
            "{\"schema\":1,\"rank_xp\":[0],\"skills\":[{\"id\":\"test:ability\",\"effects\":["+fx+"]}]}"
        ).getAsJsonObject()).skills().getFirst().effects().getFirst();
    }
    @Test void configuredVanillaAndOptionalModEffectsUseSameHandler(){
        var vanilla=parse("{\"type\":\"permanent_buff\",\"params\":{\"effect\":\"minecraft:speed\",\"amplifier\":1}}");
        var modded=parse("{\"type\":\"permanent_buff\",\"per_rank\":1,\"params\":{\"effect\":\"examplemod:ward\",\"amplifier\":0}}");
        assertEquals(1,PermanentBuffSpec.amplifier(vanilla,1));
        assertEquals(0,PermanentBuffSpec.amplifier(modded,1));
        assertEquals(2,PermanentBuffSpec.amplifier(modded,3));
        assertEquals(9,PermanentBuffSpec.amplifier(modded,100));
        assertEquals(-1,PermanentBuffSpec.amplifier(modded,0));
    }
    @Test void rejectsMalformedOrTimedGrants(){
        for(String fx:new String[]{
            "{\"type\":\"permanent_buff\"}",
            "{\"type\":\"permanent_buff\",\"params\":{\"effect\":\"invalid\"}}",
            "{\"type\":\"permanent_buff\",\"params\":{\"effect\":\"minecraft:speed\",\"amplifier\":10}}",
            "{\"type\":\"permanent_buff\",\"params\":{\"effect\":\"minecraft:speed\",\"duration_ticks\":20}}",
            "{\"type\":\"permanent_buff\",\"per_rank\":-1,\"params\":{\"effect\":\"minecraft:speed\"}}"})assertThrows(IllegalArgumentException.class,()->parse(fx));
    }
}
