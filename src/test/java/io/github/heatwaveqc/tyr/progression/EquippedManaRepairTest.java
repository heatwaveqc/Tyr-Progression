package io.github.heatwaveqc.tyr.progression;

import com.google.gson.JsonParser;
import io.github.heatwaveqc.tyr.progression.data.PathJson;
import io.github.heatwaveqc.tyr.progression.foundation.EquippedManaRepairPolicy;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class EquippedManaRepairTest {
    @Test void nativeMembershipPreservedAndAllExtensionGatesRequired(){
        for(int mask=0;mask<128;mask++){
            boolean tagged=(mask&1)!=0,version=(mask&2)!=0,player=(mask&4)!=0,
                durable=(mask&8)!=0,equipped=(mask&16)!=0,nativeSelfRepair=(mask&32)!=0,grant=(mask&64)!=0;
            assertEquals(tagged || (version&&player&&durable&&equipped&&!nativeSelfRepair&&grant),
                EquippedManaRepairPolicy.eligible(tagged,version,player,durable,equipped,nativeSelfRepair,grant));
        }
    }
    @Test void equipmentMustBeExactStackNotEqualCopy(){
        String hand=new String("equal"),copy=new String("equal");
        assertEquals(hand,copy);
        assertTrue(EquippedManaRepairPolicy.equipped(hand,List.of(hand)));
        assertFalse(EquippedManaRepairPolicy.equipped(copy,List.of(hand)));
        assertFalse(EquippedManaRepairPolicy.equipped(hand,List.of(copy)));
        assertFalse(EquippedManaRepairPolicy.equipped(null,List.of(hand)));
    }
    private static String fixture(String effect){
        return """
            {"schema":1,"rank_xp":[0,10],"milestones":[{"id":"fixture:deed","criteria":[
              {"event":"external","target":"fixture:earned","count":1}],"xp":0,"points":0}],
              "skills":[{"id":"fixture:gift","max_rank":1,"base_cost":0,"auto_ranks":[1],
              "effects":[%s]}]}
            """.formatted(effect);
    }
    @Test void actualParserAcceptsUnrelatedPathMilestoneEntitlementAndRejectsMalformed(){
        String effect="""
            {"type":"equipped_mana_repair","target":"*","per_rank":1,"params":{"requires_milestone":"fixture:deed"}}
            """;
        var path=PathJson.read("fixture:path",JsonParser.parseString(fixture(effect)).getAsJsonObject());
        assertEquals("fixture:deed",path.skills().getFirst().effects().getFirst().params().get("requires_milestone"));
        assertEquals(EquippedManaRepairPolicy.TYPE,path.skills().getFirst().effects().getFirst().type());
        for(String invalid:List.of(effect.replace("\"per_rank\":1","\"per_rank\":2"),
            effect.replace("\"target\":\"*\"","\"target\":\"bad\""),
            effect.replace("\"requires_milestone\"","\"typo\"")))
            assertThrows(IllegalArgumentException.class,()->PathJson.read("fixture:path",JsonParser.parseString(fixture(invalid)).getAsJsonObject()));
    }
}
