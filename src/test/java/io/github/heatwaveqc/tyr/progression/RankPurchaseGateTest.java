package io.github.heatwaveqc.tyr.progression;
import com.google.gson.JsonParser;
import io.github.heatwaveqc.tyr.progression.data.RankPurchaseSpec;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class RankPurchaseGateTest {
    @Test void absentAndValidSchedules(){
        assertTrue(RankPurchaseSpec.gates(JsonParser.parseString("{}").getAsJsonObject(),3).isEmpty());
        var j=JsonParser.parseString("""
            {"rank_purchase_when":[{"label":"Foundation","when":{"type":"always"}},{"label":"Mastery","when":{"type":"not","condition":{"type":"always"}}}]}
            """).getAsJsonObject();
        var gates=RankPurchaseSpec.gates(j,2);
        assertEquals("always",gates.get(0).when().getAsJsonObject().get("type").getAsString());
        assertEquals("Mastery",gates.get(1).label());
        assertThrows(IllegalArgumentException.class,()->RankPurchaseSpec.gates(j,3));
        j.addProperty("auto_ranks",1);
        assertThrows(IllegalArgumentException.class,()->RankPurchaseSpec.gates(j,2));
    }
    @Test void alternativeCriterionIsNamespacedAndBounded(){
        var j=JsonParser.parseString("""
            {"advancement_criterion_grants":[{"advancement":"apotheosis:progression/frontier","criterion":"tyr_progression_mastery","when":{"type":"always"}}]}
            """).getAsJsonObject();
        assertEquals(1,RankPurchaseSpec.grants(j).size());
        j.getAsJsonArray("advancement_criterion_grants").get(0).getAsJsonObject().addProperty("criterion","kill_wither");
        assertThrows(IllegalArgumentException.class,()->RankPurchaseSpec.grants(j));
    }
}
