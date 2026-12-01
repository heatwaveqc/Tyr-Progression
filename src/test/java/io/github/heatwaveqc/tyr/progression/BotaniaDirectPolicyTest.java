package io.github.heatwaveqc.tyr.progression;
import io.github.heatwaveqc.tyr.progression.foundation.BotaniaDirectPolicy;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class BotaniaDirectPolicyTest {
    @Test void onlyAuditedRodsAndActualCompletion(){
        for(String id:new String[]{"dirt_rod","cobble_rod","skydirt_rod","water_rod","tornado_rod","fire_rod","rainbow_rod","smelt_rod","terraform_rod","missile_rod"}){
            assertTrue(BotaniaDirectPolicy.accepted("botania:"+id,true));
            assertFalse(BotaniaDirectPolicy.accepted("botania:"+id,false));
        }
        for(String id:new String[]{"botania:mana_tablet","botania:mana_ring","botania:manasteel_pick","botania:divining_rod","botania:exchange_rod","botania:gravity_rod","botania:mana_spreader","extrabotany:missile_rod"})
            assertFalse(BotaniaDirectPolicy.accepted(id,true));
        assertFalse(BotaniaDirectPolicy.accepted(null,true));
        assertTrue(BotaniaDirectPolicy.activation(false,true));
        assertFalse(BotaniaDirectPolicy.activation(true,true));
        assertFalse(BotaniaDirectPolicy.activation(true,false));
        assertFalse(BotaniaDirectPolicy.activation(false,false));
    }
}
