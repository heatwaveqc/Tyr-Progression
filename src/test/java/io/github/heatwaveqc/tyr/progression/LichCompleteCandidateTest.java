package io.github.heatwaveqc.tyr.progression;
import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** Preserves the authored draft and verifies the actual bundled Path. */
class LichCompleteCandidateTest {
    @Test void ordinaryPreservedAndAscendantPaidBudgetIsGated() throws Exception {
        Path root=Path.of(System.getProperty("tyr.progression.test.root","."));
        Path dir=root.resolve("design/tree-drafts");
        var ordinary=JsonParser.parseString(Files.readString(dir.resolve("lich-ordinary-candidate.json"))).getAsJsonObject();
        var full=JsonParser.parseString(Files.readString(dir.resolve("lich-complete-candidate.json"))).getAsJsonObject();
        var existing=ordinary.getAsJsonArray("skills");
        var all=full.getAsJsonArray("skills");
        var ids=new HashSet<String>();
        var lanes=new HashMap<String,Integer>();
        int regular=0,ascendant=0;
        for(int i=0;i<all.size();i++){
            var s=all.get(i).getAsJsonObject();
            assertTrue(ids.add(s.get("id").getAsString()));
            int cost=s.get("base_cost").getAsInt(),rank=s.get("max_rank").getAsInt();
            if(i<existing.size()){assertEquals(existing.get(i),s);if(cost==1)regular+=rank;}
            else{
                assertEquals("tyr_progression:archlich",s.getAsJsonObject("eligibility").get("id").getAsString());
                if(cost==1){ascendant+=rank;lanes.merge(s.get("lane").getAsString(),rank,Integer::sum);}
                else{assertEquals(0,cost);assertEquals(1,rank);}
            }
        }
        assertEquals(100,regular);assertEquals(100,ascendant);
        assertFalse(ids.contains("tyr_progression:lich/deaths_reprieve"));
        var retribution=all.asList().stream().map(x->x.getAsJsonObject())
            .filter(x->x.get("id").getAsString().equals("tyr_progression:lich/deaths_retribution"))
            .findFirst().orElseThrow();
        assertEquals(5,retribution.get("max_rank").getAsInt());
        var effect=retribution.getAsJsonArray("effects").get(0).getAsJsonObject();
        assertEquals("archlich_death_retribution",effect.get("type").getAsString());
        assertEquals(.8,effect.get("per_rank").getAsDouble(),1e-9);
        assertEquals(120,effect.getAsJsonObject("params").get("duration_ticks_per_rank").getAsInt());
        assertEquals(Map.of("Soul Dominion",25,"Undead Dominion",25,"Black Apotheosis",25,"Immortality",25),lanes);
        var deed=full.getAsJsonArray("milestones").asList().stream().map(x->x.getAsJsonObject())
            .filter(x->x.get("id").getAsString().endsWith("/death_knows_no_borders_deed")).findFirst().orElseThrow();
        assertEquals(0,deed.get("points").getAsInt());
        assertEquals(0,deed.get("xp").getAsInt());
        try(var stream=getClass().getResourceAsStream("/data/tyr_progression/tyr_progression/paths/lich.json")){
            assertNotNull(stream,"The complete Lich Path must be shipped");
            var shipped=JsonParser.parseReader(new java.io.InputStreamReader(stream,java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
            var expected=full.deepCopy();
            expected.addProperty("description","One Lich Path: ordinary Lich mastery (100 paid ranks); genuine dual native non-dragon Archlich unlocks 100 additional paid ranks.");
            assertEquals(expected,shipped,"No accidental changes to approved authored nodes");
            var parsed=TestPaths.read("tyr_progression:lich",shipped);
            assertEquals(ids,parsed.skills().stream().map(s->s.id()).collect(java.util.stream.Collectors.toSet()));
            assertEquals(200,parsed.skills().stream().mapToInt(s->s.baseCost()*s.maxRank()).sum());
            assertEquals(7,parsed.skills().stream().filter(s->s.baseCost()==0).count());
            assertEquals(4,parsed.milestones().size());
            var trials=io.github.heatwaveqc.tyr.progression.data.ObservedTrialSpec.parse(shipped,parsed);
            assertEquals(1,trials.size());
            var manasteel=trials.getFirst();
            assertEquals("tyr_progression:lich/manasteel_deed",manasteel.milestone());
            assertEquals("armor_set",manasteel.kind());
            assertEquals("*",manasteel.dimension());
            assertEquals(1,manasteel.ticks());
            assertEquals(Map.of("head","botania:manasteel_helmet","chest","botania:manasteel_chestplate",
                "legs","botania:manasteel_leggings","feet","botania:manasteel_boots"),manasteel.armor());
            assertTrue(parsed.milestones().stream().filter(x->x.id().equals(manasteel.milestone())).findFirst().orElseThrow().strictOrder());
            assertEquals(Set.of(io.github.heatwaveqc.tyr.progression.compat.physiology.NativePhysiologyPolicy.Form.GOETY_LICH,
                io.github.heatwaveqc.tyr.progression.compat.physiology.NativePhysiologyPolicy.Form.FORBIDDEN_MAGIC_LICH,
                io.github.heatwaveqc.tyr.progression.compat.physiology.NativePhysiologyPolicy.Form.CAVE_DRAGON,
                io.github.heatwaveqc.tyr.progression.compat.physiology.NativePhysiologyPolicy.Form.FOREST_DRAGON,
                io.github.heatwaveqc.tyr.progression.compat.physiology.NativePhysiologyPolicy.Form.SEA_DRAGON),
                io.github.heatwaveqc.tyr.progression.compat.physiology.NativeCompatibilityDeclarations.read(shipped));
        }
    }
}
