package io.github.heatwaveqc.tyr.progression.foundation;

import com.google.gson.JsonParser;
import io.github.heatwaveqc.tyr.progression.data.PathJson;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PiglinBarterPolicyTest {
    @Test void shortenActualWaitAndKeepNativeMinimum(){
        assertEquals(120,PiglinBarterPolicy.shortened(120,0));
        assertEquals(114,PiglinBarterPolicy.shortened(120,.05));
        assertEquals(90,PiglinBarterPolicy.shortened(120,.25));
        assertEquals(1,PiglinBarterPolicy.shortened(1,1));
        assertEquals(Long.MAX_VALUE,PiglinBarterPolicy.shortened(Long.MAX_VALUE,.25));
    }
    @Test void paidBatchMustMatchAcceptedCurrency(){
        assertTrue(PiglinBarterPolicy.accepted(4,4,true,true));
        assertFalse(PiglinBarterPolicy.accepted(0,4,true,true));
        assertFalse(PiglinBarterPolicy.accepted(1,4,true,true));
        assertFalse(PiglinBarterPolicy.accepted(4,4,false,true));
        assertFalse(PiglinBarterPolicy.accepted(4,4,true,false));
    }
    @Test void bulkResponsesNeverGetRepeatedAttempts(){
        var success=new PiglinBarterPolicy.RewardAttempt();
        assertFalse(success.claim(false,.12,0));assertFalse(success.attempted());
        assertTrue(success.claim(true,.12,.119));assertTrue(success.attempted());
        assertFalse(success.claim(true,.12,0));
        var failure=new PiglinBarterPolicy.RewardAttempt();
        assertFalse(failure.claim(true,.12,.12));assertTrue(failure.attempted());
        assertFalse(failure.claim(true,.12,0));
    }
    private static void parse(String fx){
        PathJson.read("fixture:barter",JsonParser.parseString("{\"schema\":1,\"rank_xp\":[0,10],\"skills\":[{\"id\":\"fixture:skill\",\"max_rank\":2,\"effects\":["+fx+"]}]}").getAsJsonObject());
    }
    @Test void validateScopedCommonRewards(){
        assertDoesNotThrow(()->parse("{\"type\":\"piglin_barter_common_bonus\",\"target\":\"#fixture:common\",\"per_rank\":0.03}"));
        assertThrows(IllegalArgumentException.class,()->parse("{\"type\":\"piglin_barter_common_bonus\",\"target\":\"*\",\"per_rank\":0.03}"));
        assertThrows(IllegalArgumentException.class,()->parse("{\"type\":\"piglin_barter_speed\",\"per_rank\":-0.01}"));
        assertDoesNotThrow(()->parse("{\"type\":\"piglin_warband\",\"per_rank\":0.01}"));
    }
}
