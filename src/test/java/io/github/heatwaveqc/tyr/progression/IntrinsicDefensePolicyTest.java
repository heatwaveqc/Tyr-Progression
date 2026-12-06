package io.github.heatwaveqc.tyr.progression;

import com.google.gson.JsonParser;
import io.github.heatwaveqc.tyr.progression.data.PathJson;
import io.github.heatwaveqc.tyr.progression.foundation.IntrinsicDefensePolicy;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class IntrinsicDefensePolicyTest {
    @Test void onlyExactPositiveAdditiveDefaultIsOffset(){
        assertEquals(-8,IntrinsicDefensePolicy.offset(8,8,8,true));
        assertEquals(0,IntrinsicDefensePolicy.offset(8,8,8,false));
        assertEquals(0,IntrinsicDefensePolicy.offset(8,10,10,true));
        assertEquals(0,IntrinsicDefensePolicy.offset(8,8,10,true));
        assertEquals(0,IntrinsicDefensePolicy.offset(-8,-8,-8,true));
        assertEquals(0,IntrinsicDefensePolicy.offset(Double.NaN,8,8,true));
        assertEquals(34,30+20+4+IntrinsicDefensePolicy.offset(20,20,20,true));
    }
    @Test void passiveEntitlementIsRegisteredInActualParser(){
        String json="""
            {"schema":1,"rank_xp":[0],"skills":[{"id":"fixture:body","max_rank":1,
             "base_cost":0,"auto_ranks":[1],"effects":[{"type":"intrinsic_defense","per_rank":1}]}]}
            """;
        var path=PathJson.read("fixture:path",JsonParser.parseString(json).getAsJsonObject());
        assertEquals(IntrinsicDefensePolicy.TYPE,path.skills().getFirst().effects().getFirst().type());
        assertThrows(IllegalArgumentException.class,()->PathJson.read("fixture:path",
            JsonParser.parseString(json.replace("\"per_rank\":1","\"per_rank\":2")).getAsJsonObject()));
    }
}
