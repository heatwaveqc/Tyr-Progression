package io.github.heatwaveqc.tyr.progression;
import io.github.heatwaveqc.tyr.progression.foundation.SoulHarvestPolicy;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class SoulHarvestPolicyTest {
    @Test void collectionRequiresAllNineAtFiveEach(){
        var counts=new HashMap<String,Integer>();
        assertEquals(9,SoulHarvestPolicy.SPIRITS.size());
        SoulHarvestPolicy.SPIRITS.forEach(id->counts.put(id,5));
        assertTrue(SoulHarvestPolicy.collection(counts));
        counts.put("malum:umbral_spirit",4);assertFalse(SoulHarvestPolicy.collection(counts));
        counts.remove("malum:umbral_spirit");assertFalse(SoulHarvestPolicy.collection(counts));
    }
    @Test void exactFistAndSpellModesNeverBorrowEachOther(){
        var fist=Map.of("attack_mode","fist");
        var spells=Map.of("attack_mode","spell","spells","goety:killing_focus,goety:leeching_focus");
        assertTrue(SoulHarvestPolicy.matches(fist,true,null));
        assertFalse(SoulHarvestPolicy.matches(fist,false,"goety:killing_focus"));
        assertTrue(SoulHarvestPolicy.matches(spells,false,"goety:leeching_focus"));
        assertFalse(SoulHarvestPolicy.matches(spells,true,null));
        assertFalse(SoulHarvestPolicy.matches(spells,false,"goety:zombie_focus"));
        assertNull(SoulHarvestPolicy.nativeSpell("unknown.Spell"));
        assertEquals("goety:killing_focus",SoulHarvestPolicy.nativeSpell("com.Polarice3.Goety.common.magic.spells.necromancy.KillingSpell"));
        assertNull(SoulHarvestPolicy.nativeSpell("com.Polarice3.Goety.common.magic.spells.necromancy.KillingSpellExtension"));
    }
    @Test void schemaRequiresExplicitAttackAndOwnedToggle(){
        String base="""
            {"schema":1,"rank_xp":[0,10],"milestones":[{"id":"test:deed","criteria":[{"event":"external","target":"test:done","count":1}]}],
             "skills":[{"id":"test:harvest","base_cost":0,"max_rank":1,"auto_achievements":["test:deed"],
               "effects":[{"type":"malum_soul_harvest","per_rank":1,"params":{"attack_mode":"fist"}}]}]}
            """;
        java.util.function.Consumer<String> parse=raw->TestPaths.read("test:harvest",
            com.google.gson.JsonParser.parseString(raw).getAsJsonObject());
        assertDoesNotThrow(()->parse.accept(base));
        assertThrows(IllegalArgumentException.class,()->parse.accept(base.replace("malum_soul_harvest","eidolon_soul_harvest")));
        String toggle=base.replace("malum_soul_harvest","eidolon_soul_harvest").replace("\"effects\":[","\"activation\":{\"mode\":\"toggle\"},\"effects\":[");
        assertDoesNotThrow(()->parse.accept(toggle));
        assertThrows(IllegalArgumentException.class,()->parse.accept(base.replace("\"fist\"","\"spell\"")));
        assertThrows(IllegalArgumentException.class,()->parse.accept(base.replace("\"fist\"","\"spell\",\"spells\":\"goety:zombie_focus\"")));
    }
}
