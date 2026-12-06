package io.github.heatwaveqc.tyr.progression;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** Design candidate invariants before dependent native capabilities land. */
class LichOrdinaryCandidateTest {
    private static final Path ROOT=Path.of(System.getProperty("tyr.progression.test.root","."));
    private static final Path CANDIDATE=ROOT.resolve("design/tree-drafts/lich-ordinary-candidate.json");
    @Test void exactlyOneHundredPaidPointsAndNoPrematureActivation() throws Exception {
        JsonObject raw=JsonParser.parseString(Files.readString(CANDIDATE)).getAsJsonObject();
        assertEquals("manual",raw.get("enrollment").getAsString());
        assertEquals("tyr_progression:mxp",raw.get("xp_channel").getAsString());
        assertEquals("tyr_progression:lich",raw.getAsJsonObject("eligibility").get("id").getAsString());
        Map<String,Integer> lanes=new HashMap<>();
        var ids=new HashSet<String>();
        int paid=0,free=0;
        for(var entry:raw.getAsJsonArray("skills")){
            var s=entry.getAsJsonObject();
            assertTrue(ids.add(s.get("id").getAsString()));
            int cost=s.get("base_cost").getAsInt(),rank=s.get("max_rank").getAsInt();
            assertFalse(s.getAsJsonArray("effects").isEmpty());
            if(cost==0){free++;assertEquals(1,rank);continue;}
            assertEquals(1,cost);assertEquals(0,s.get("step_cost").getAsInt());
            assertFalse(s.has("choice_group"));assertFalse(s.has("requires_skills"));
            lanes.merge(s.get("lane").getAsString(),rank,Integer::sum);paid++;
        }
        assertEquals(Map.of("Sorcery",40,"Necromancy",40,"Undeath",20),lanes);
        assertEquals(12,paid);assertEquals(5,free);
        assertEquals(3,raw.getAsJsonArray("milestones").size());
        var deed=raw.getAsJsonArray("milestones").get(0).getAsJsonObject();
        assertEquals(0,deed.get("points").getAsInt());assertEquals(0,deed.get("xp").getAsInt());
        assertEquals(4,deed.getAsJsonObject("observed_trial").getAsJsonObject("armor").size());
        var sight=java.util.stream.StreamSupport.stream(raw.getAsJsonArray("skills").spliterator(),false).map(v->v.getAsJsonObject())
            .filter(s->s.get("id").getAsString().equals("tyr_progression:lich/otherworld_sight")).findFirst().orElseThrow();
        assertEquals(0,sight.get("base_cost").getAsInt());
        assertEquals(2,sight.getAsJsonArray("effects").get(0).getAsJsonObject().get("tier").getAsInt());
        for(var node:raw.getAsJsonArray("skills"))for(var effect:node.getAsJsonObject().getAsJsonArray("effects"))
            assertNotEquals("otherworld_harvest",effect.getAsJsonObject().get("type").getAsString());
        assertFalse(Files.exists(ROOT.resolve("src/main/resources/data/tyr_progression/tyr_progression/paths/lich.json")),
            "Promotion requires replacing this inactive-candidate guard with strict bundled-path tests");
    }
}
