package io.github.heatwaveqc.tyr.progression;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.heatwaveqc.tyr.progression.data.*;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.HashSet;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** The shipping tree must extend, rather than regress, the accepted Classic baseline. */
class UnlimitedMonkRecoveryTest {
    private static final String MONK="tyr_progression:monk";
    private static final String GRADUATION="tyr_progression:classic/unlimited_unlocked";
    private static JsonObject read(String path) throws Exception {
        return JsonParser.parseString(Files.readString(TestFiles.source(path))).getAsJsonObject();
    }
    @Test void recoveredRuntimeTreeParsesWithoutReplacingClassicOrInventingRanks() throws Exception {
        var live=read("src/main/resources/data/tyr_progression/tyr_progression/paths/monk.json");
        var classic=read("design/tree-drafts/classic-monk-v1/monk.json");
        var donor=read("design/migration-inputs/tmm-874/design/tree-drafts/unlimited-monk-v1/martial-candidate.json");
        var projection=live.deepCopy();
        var liveSkills=live.getAsJsonArray("skills");
        var liveMilestones=live.getAsJsonArray("milestones");
        assertEquals(116,liveSkills.size());
        assertEquals(24,liveMilestones.size());
        for(int i=0;i<classic.getAsJsonArray("skills").size();i++)
            assertEquals(classic.getAsJsonArray("skills").get(i),liveSkills.get(i));
        for(int i=0;i<classic.getAsJsonArray("milestones").size();i++)
            assertEquals(classic.getAsJsonArray("milestones").get(i),liveMilestones.get(i));
        projection.add("skills",classic.get("skills"));
        projection.add("milestones",classic.get("milestones"));
        projection.remove("advancement_criterion_grants");
        assertEquals(classic,projection);
        assertEquals(donor.get("advancement_criterion_grants"),live.get("advancement_criterion_grants"));
        var authored=new HashMap<String,JsonObject>();
        for(var e:donor.getAsJsonArray("skills")){
            var s=e.getAsJsonObject();
            authored.put(s.get("id").getAsString(),s);
        }
        var expanded=HarvestGeneration.expand(MONK,live,(i,b)->ClassicMonkCandidateTest.vanillaSurvey());
        var path=PathJson.read(MONK,TestPaths.project(expanded.path()));
        ChallengeHudSpec.parse(expanded.path(),path);
        ObservedTrialSpec.parse(expanded.path(),path);
        TimedEnrollment.parse(expanded.path());
        assertEquals(4,RankPurchaseSpec.grants(live).size());
        int purchased=0;
        var choices=new HashMap<String,Integer>();
        var ids=new HashSet<String>();
        for(var e:liveSkills){
            var s=e.getAsJsonObject();
            String id=s.get("id").getAsString();
            assertTrue(ids.add(id));
            assertNotNull(path.skill(id));
            PresentationSpec.parse(s);
            if(s.get("phase").getAsString().equals("unlimited")){
                assertEquals(authored.get(id),s,"Do not silently change donor balance or gates");
                if(s.get("base_cost").getAsInt()>0){
                    assertTrue(s.getAsJsonArray("requires_milestones").asList().stream()
                        .anyMatch(m->m.getAsString().equals(GRADUATION)));
                    assertEquals(s.get("max_rank").getAsInt(),RankPurchaseSpec.gates(s,s.get("max_rank").getAsInt()).size());
                }
            }
            if(s.get("base_cost").getAsInt()==0)continue;
            assertEquals(1,s.get("base_cost").getAsInt());
            assertEquals(0,s.get("step_cost").getAsInt());
            int ranks=s.get("max_rank").getAsInt();
            if(s.has("choice_group"))choices.merge(s.get("choice_group").getAsString(),ranks,Math::max);
            else purchased+=ranks;
        }
        assertEquals(1,choices.size());
        assertEquals(1001,purchased+choices.values().stream().mapToInt(Integer::intValue).sum());
    }
}
