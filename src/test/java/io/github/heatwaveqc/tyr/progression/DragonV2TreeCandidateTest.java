package io.github.heatwaveqc.tyr.progression;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.heatwaveqc.tyr.progression.data.PathJson;
import io.github.heatwaveqc.tyr.progression.data.Eligibility;
import io.github.heatwaveqc.tyr.progression.data.MagicAffinityEffect;
import io.github.heatwaveqc.tyr.progression.compat.physiology.NativeCompatibilityDeclarations;
import java.nio.file.Files;
import java.util.List;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** Exercise complete V2 candidate data through the live schema before promotion. */
class DragonV2TreeCandidateTest {
    private static final String DIR="design/tree-drafts/dragon-v2-runtime-candidates/";
    private static final String NS="tyr_progression:";
    @Test void allSpeciesParseWithExactPaidAndFreeBudgets() throws Exception {
        for(String species:List.of("cave","sea","forest")){
            var raw=JsonParser.parseString(Files.readString(TestFiles.source(DIR+species+"_dragon.json"))).getAsJsonObject();
            String pathId=NS+species+"_dragon";
            var tree=PathJson.read(pathId,TestPaths.project(raw));
            assertEquals(17,tree.skills().size());
            assertEquals("dragonsurvival:"+species+"_dragon",raw.getAsJsonObject("eligibility").get("id").getAsString());
            assertDoesNotThrow(()->Eligibility.parse(raw.get("eligibility")));
            assertEquals(3,NativeCompatibilityDeclarations.read(raw).size());
            var milestones=new HashSet<String>();
            for(var m:raw.getAsJsonArray("milestones")){
                var j=m.getAsJsonObject();
                assertEquals(0,j.get("xp").getAsInt());
                assertEquals(0,j.get("points").getAsInt());
                assertTrue(milestones.add(j.get("id").getAsString()));
            }
            int paid=0,points=0,free=0,entitlements=0;
            var lanePoints=new java.util.HashMap<String,Integer>();
            var groups=new HashSet<String>();
            for(var element:raw.getAsJsonArray("skills")){
                var skill=element.getAsJsonObject();
                var parsed=tree.skill(skill.get("id").getAsString());
                assertNotNull(parsed);
                if(skill.has("auto_achievements")){
                    free++;
                    var achievements=skill.getAsJsonArray("auto_achievements");
                    assertEquals(parsed.maxRank(),achievements.size());
                    entitlements+=achievements.size();
                    for(var a:achievements)assertTrue(milestones.contains(a.getAsString()));
                    for(int n=0;n<parsed.maxRank();n++)assertEquals(0,parsed.price(n));
                }else{
                    paid++;
                    for(int n=0;n<parsed.maxRank();n++){assertEquals(1,parsed.price(n));points+=parsed.price(n);}
                    lanePoints.merge(skill.get("lane").getAsString(),parsed.maxRank(),Integer::sum);
                }
                for(var e:skill.getAsJsonArray("effects")){
                    var fx=e.getAsJsonObject();
                    if(fx.has("when"))assertDoesNotThrow(()->Eligibility.parse(fx.get("when")));
                }
                for(var fx:parsed.effects()){
                    assertFalse(Set.of("magic_resource_recovery","magic_cost_discount","magic_cooldown_reduction","magic_cast_time_reduction").contains(fx.type()));
                    if(fx.type().equals("magic_affinity_potency")){
                        var spec=MagicAffinityEffect.read(fx);
                        assertTrue(spec.exactActionsOnly());
                        assertEquals(.1,spec.favoredRate(),1e-9);
                        groups.add(spec.maximumGroup());
                    }
                }
            }
            assertEquals(14,paid);
            assertEquals(100,points);
            assertEquals(3,free);
            assertEquals(species.equals("sea")?5:3,entitlements);
            assertEquals(List.of(10,20,20,50),lanePoints.values().stream().sorted().toList());
            assertEquals(Set.of(NS+species+"/elemental_specialization"),groups);
            var vitality=tree.skill(NS+species+"/draconic_vitality");
            assertEquals(500,40+vitality.maxRank()*vitality.effects().getFirst().amountPerRank(),1e-9);
            var talons=tree.skill(NS+species+"/draconic_talons").effects().getFirst();
            assertEquals("#minecraft:mineable/"+Map.of("cave","pickaxe","sea","shovel","forest","axe").get(species),talons.selector());
            if(raw.has("mastery_completion"))assertDoesNotThrow(()->Eligibility.parse(raw.getAsJsonObject("mastery_completion").get("when")));
        }
    }
}
