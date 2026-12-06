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

/** Exercise the one shared Dragon candidate through the live schema before promotion. */
class DragonV2TreeCandidateTest {
    private static final String DIR="design/tree-drafts/dragon-v2-runtime-candidates/";
    static final String NS="tyr_progression:";
    static final String PATH=NS+"dragon";
    static final List<String> SPECIES=List.of("cave","sea","forest");
    static JsonObject read() throws Exception {
        return JsonParser.parseString(Files.readString(TestFiles.source(DIR+"dragon.json"))).getAsJsonObject();
    }
    @Test void sharedFoundationAndThreeSpeciesParseWithExactPaidAndFreeBudgets() throws Exception {
        var raw=read();
        // Packaged definition must remain the exact reviewed candidate.
        assertEquals(raw,JsonParser.parseString(Files.readString(TestFiles.source(
            "src/main/resources/data/tyr_progression/tyr_progression/paths/dragon.json"))).getAsJsonObject());
        var tree=PathJson.read(PATH,TestPaths.project(raw));
        var authoredSkills=new HashSet<String>();
        for(var row:raw.getAsJsonArray("skills"))assertTrue(authoredSkills.add(row.getAsJsonObject().get("id").getAsString()));
        assertEquals(authoredSkills,tree.skills().stream().map(s->s.id()).collect(java.util.stream.Collectors.toSet()));
        assertDoesNotThrow(()->Eligibility.parse(raw.get("eligibility")));
        var forms=raw.getAsJsonObject("eligibility").getAsJsonArray("conditions");
        assertEquals(SPECIES.size(),forms.size());
        for(int i=0;i<SPECIES.size();i++)assertEquals("dragonsurvival:"+SPECIES.get(i)+"_dragon",forms.get(i).getAsJsonObject().get("id").getAsString());
        assertEquals(5,NativeCompatibilityDeclarations.read(raw).size());
        var milestones=new HashSet<String>();
        for(var m:raw.getAsJsonArray("milestones")){
            var j=m.getAsJsonObject();
            assertEquals(0,j.get("xp").getAsInt());
            assertEquals(0,j.get("points").getAsInt());
            String id=j.get("id").getAsString();
            assertTrue(milestones.add(id));
            String branch=id.substring(NS.length(),id.indexOf('/'));
            assertEquals("dragonsurvival:"+branch+"_dragon",j.getAsJsonObject("eligibility").get("id").getAsString());
            assertDoesNotThrow(()->Eligibility.parse(j.get("eligibility")));
        }
        var paid=new java.util.HashMap<String,Integer>();
        var points=new java.util.HashMap<String,Integer>();
        var free=new java.util.HashMap<String,Integer>();
        var entitlements=new java.util.HashMap<String,Integer>();
        var groups=new HashSet<String>();
        for(var element:raw.getAsJsonArray("skills")){
            var skill=element.getAsJsonObject();
            String id=skill.get("id").getAsString();
            String branch=id.substring(NS.length(),id.indexOf('/'));
            var parsed=tree.skill(id);
            assertNotNull(parsed);
            if(branch.equals("foundation"))assertFalse(skill.has("eligibility"));
            else {
                assertTrue(SPECIES.contains(branch));
                assertEquals("dragonsurvival:"+branch+"_dragon",skill.getAsJsonObject("eligibility").get("id").getAsString());
                assertDoesNotThrow(()->Eligibility.parse(skill.get("eligibility")));
            }
            if(skill.has("auto_achievements")){
                free.merge(branch,1,Integer::sum);
                var achievements=skill.getAsJsonArray("auto_achievements");
                assertEquals(parsed.maxRank(),achievements.size());
                entitlements.merge(branch,achievements.size(),Integer::sum);
                for(var a:achievements){
                    assertTrue(milestones.contains(a.getAsString()));
                    assertTrue(a.getAsString().startsWith(NS+branch+"/"));
                }
                for(int n=0;n<parsed.maxRank();n++)assertEquals(0,parsed.price(n));
            }else{
                paid.merge(branch,1,Integer::sum);
                if(branch.equals("foundation"))assertFalse(skill.has("purchase_when"));
                else{
                    var gate=skill.getAsJsonObject("purchase_when");
                    assertDoesNotThrow(()->Eligibility.parse(gate));
                    assertEquals("not",gate.get("type").getAsString());
                    var other=gate.getAsJsonObject("condition").getAsJsonArray("conditions");
                    assertEquals(branch.equals("forest")?14:13,other.size());
                    var blocked=new HashSet<String>();
                    for(var c:other){
                        var g=c.getAsJsonObject();
                        String blockedId=g.get("id").getAsString();
                        assertTrue(blocked.add(blockedId));
                        assertFalse(blockedId.startsWith(NS+branch+"/"));
                        assertFalse(blockedId.startsWith(NS+"foundation/"));
                        assertEquals(PATH,g.get("path").getAsString());
                        assertEquals(1,g.get("minimum").getAsInt());
                    }
                }
                for(int n=0;n<parsed.maxRank();n++){
                    assertEquals(1,parsed.price(n));
                    points.merge(branch,parsed.price(n),Integer::sum);
                }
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
        assertEquals(Map.of("foundation",7,"cave",7,"sea",7,"forest",6),paid);
        assertEquals(Map.of("foundation",50,"cave",50,"sea",50,"forest",50),points);
        assertEquals(Map.of("cave",3,"sea",3,"forest",3),free);
        assertEquals(Map.of("cave",3,"sea",5,"forest",3),entitlements);
        assertEquals(Set.of(NS+"cave/elemental_specialization",NS+"sea/elemental_specialization",NS+"forest/elemental_specialization"),groups);
        var cornelia=raw.getAsJsonArray("milestones").asList().stream()
            .map(e->e.getAsJsonObject()).filter(m->m.get("id").getAsString().equals(NS+"sea/cornelia")).findFirst().orElseThrow();
        assertEquals("aquamirae:captain_cornelia",cornelia.getAsJsonArray("criteria").get(0).getAsJsonObject().get("target").getAsString());
        var bounty=tree.skill(NS+"forest/natures_bounty");
        assertEquals(Set.of("minecraft:wheat","minecraft:carrots","minecraft:potatoes","minecraft:beetroots",
            "minecraft:sweet_berry_bush","minecraft:cave_vines","minecraft:cave_vines_plant","#tyr_progression:dragon_supported_modded_crops"),
            bounty.effects().stream().filter(e->e.type().equals("harvest_yield")).map(e->e.selector()).collect(java.util.stream.Collectors.toSet()));
        for(var id:List.of("cave/mountain_bastion","sea/brine_scales","forest/living_bark"))
            assertEquals("#tyr_progression:dragon_physical",tree.skill(NS+id).effects().getFirst().damageTag());
        var verdant=tree.skill(NS+"forest/verdant_sorcery");
        assertNotNull(verdant);
        assertEquals(20,verdant.maxRank());
        assertNull(tree.skill(NS+"forest/fey_conduit"));
        var nature=MagicAffinityEffect.read(verdant.effects().getFirst());
        assertEquals(Set.of(NS+"magic/nature"),nature.favorable());
        assertTrue(nature.exactActionsOnly());
        var general=tree.skill(NS+"foundation/draconic_potency");
        var iron=general.effects().stream().filter(e->e.type().equals("magic_personal_spell_potency")&&e.selector().equals("irons_spellbooks")).findFirst().orElseThrow();
        var math=io.github.heatwaveqc.tyr.progression.foundation.MagicAffinityMath.combine(List.of(
            new io.github.heatwaveqc.tyr.progression.foundation.MagicAffinityMath.Contribution("",general.maxRank()*iron.amountPerRank()),
            new io.github.heatwaveqc.tyr.progression.foundation.MagicAffinityMath.Contribution(nature.maximumGroup(),verdant.maxRank()*nature.favoredRate())));
        assertEquals(4,math,1e-9);
        assertEquals(50,io.github.heatwaveqc.tyr.progression.foundation.MagicAffinityMath.apply(10,math),1e-9);
        var reservoir=tree.skill(NS+"foundation/draconic_reservoir");
        var nativeMana=reservoir.effects().stream().filter(e->e.selector().equals("dragonsurvival:personal_mana")).toList();
        assertEquals(1,nativeMana.size());
        assertEquals("magic_resource_capacity",nativeMana.getFirst().type());
        assertEquals(1,nativeMana.getFirst().amountPerRank(),1e-9);
        var vitality=tree.skill(NS+"foundation/draconic_vitality");
        assertEquals(500,40+vitality.maxRank()*vitality.effects().getFirst().amountPerRank(),1e-9);
        var talons=tree.skill(NS+"foundation/draconic_talons");
        assertEquals(3,talons.effects().size());
        assertEquals(Set.of("#minecraft:mineable/pickaxe","#minecraft:mineable/shovel","#minecraft:mineable/axe"),
            talons.effects().stream().map(e->e.selector()).collect(java.util.stream.Collectors.toSet()));
        assertDoesNotThrow(()->Eligibility.parse(raw.getAsJsonObject("mastery_completion").get("when")));
        // New branches are budget targets only: no incomplete paid hybrid/capstone nodes.
        int foundationPoints=points.get("foundation");
        assertEquals(100,foundationPoints+points.get("cave"));
        assertEquals(175,foundationPoints+points.get("cave")+points.get("sea")+25);
        assertEquals(300,points.values().stream().mapToInt(Integer::intValue).sum()+3*25+25);
    }
}
