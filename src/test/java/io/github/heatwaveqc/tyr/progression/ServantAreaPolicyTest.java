package io.github.heatwaveqc.tyr.progression;

import io.github.heatwaveqc.tyr.progression.foundation.ServantAreaPolicy;
import io.github.heatwaveqc.tyr.progression.foundation.ServantAreaPolicy.Kind;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ServantAreaPolicyTest {
    private static final String IRON="io.redspace.ironsspellbooks.entity.spells.";
    @Test void areaProvenanceIsSeparateFromSpellOwnership(){
        assertEquals(Kind.AREA,ServantAreaPolicy.classify(true,false,false,null));
        assertEquals(Kind.AREA,ServantAreaPolicy.classify(false,true,false,null));
        assertEquals(Kind.DIRECT,ServantAreaPolicy.classify(false,false,true,IRON+"firebolt.FireboltProjectile"));
        assertEquals(Kind.DIRECT,ServantAreaPolicy.classify(false,false,true,IRON+"fireball.SmallMagicFireball"));
        for(String cls:new String[]{"fireball.MagicFireball","black_hole.BlackHole","poison_cloud.PoisonCloud"}){
            assertEquals(Kind.SPELL_AREA,ServantAreaPolicy.classify(false,false,true,IRON+cls));
            assertEquals(Kind.DIRECT,ServantAreaPolicy.classify(false,false,false,IRON+cls));
            assertEquals(Kind.DIRECT,ServantAreaPolicy.classify(false,false,true,IRON+cls+"Other"));
        }
        assertFalse(Kind.AREA.spell());
        assertTrue(Kind.SPELL_AREA.spell());
        assertFalse(Kind.DIRECT.area());
    }
    @Test void allRanksReduceDamageWithoutReplacingOrdinaryResistance(){
        for(int rank=1;rank<=5;rank++)
            assertEquals(70*(1-rank*.1),ServantAreaPolicy.reduce(70,rank*.1),.001);
        assertEquals(35,ServantAreaPolicy.reduce(70,99),.001);
        assertEquals(70,ServantAreaPolicy.reduce(70,Double.NaN),.001);
        assertEquals(70,ServantAreaPolicy.reduce(70,0),.001);
    }
    @Test void automaticSchemaAndIndependentFreeEntitlement(){
        String base="""
            {"schema":1,"rank_xp":[0,10],"skills":[{"id":"test:bulwark","base_cost":1,"max_rank":5,
              "effects":[{"type":"lich_servant_area_resistance","per_rank":0.1,"target":"*"}]}]}
            """;
        java.util.function.Consumer<String> parse=raw->TestPaths.read("test:bulwark",
            com.google.gson.JsonParser.parseString(raw).getAsJsonObject());
        assertDoesNotThrow(()->parse.accept(base));
        assertThrows(IllegalArgumentException.class,()->parse.accept(base.replace("0.1","0.6")));
        assertThrows(IllegalArgumentException.class,()->parse.accept(base.replace("\"effects\":[","\"activation\":{\"mode\":\"toggle\"},\"effects\":[")));
        String free=base.replace("lich_servant_area_resistance","lich_servant_own_area_immunity")
            .replace("\"base_cost\":1","\"base_cost\":0").replace("\"max_rank\":5","\"max_rank\":1").replace("0.1","1")
            .replace("\"rank_xp\":[0,10]","\"rank_xp\":[0,10],\"milestones\":[{\"id\":\"test:deed\",\"criteria\":[{\"event\":\"external\",\"target\":\"test:done\",\"count\":1}]}]")
            .replace("\"effects\":[","\"auto_achievements\":[\"test:deed\"],\"effects\":[");
        assertDoesNotThrow(()->parse.accept(free));
        assertThrows(IllegalArgumentException.class,()->parse.accept(free.replace("\"per_rank\":1","\"per_rank\":0.5")));
    }
}
