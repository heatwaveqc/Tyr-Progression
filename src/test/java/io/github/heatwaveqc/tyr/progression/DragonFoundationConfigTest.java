package io.github.heatwaveqc.tyr.progression;

import com.google.gson.JsonParser;
import io.github.heatwaveqc.tyr.progression.data.PathJson;
import io.github.heatwaveqc.tyr.progression.foundation.Condition;
import io.github.heatwaveqc.tyr.progression.foundation.EffectIndex;
import io.github.heatwaveqc.tyr.progression.foundation.EffectResolution;
import io.github.heatwaveqc.tyr.progression.foundation.LiveRankGate;
import io.github.heatwaveqc.tyr.progression.model.Definition;
import io.github.heatwaveqc.tyr.progression.state.Track;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** Nonshipping V2 foundation fixture: source-level coverage, not native provider acceptance. */
class DragonFoundationConfigTest {
    private static final String NS="tyr_progression:";
    private static final String VITALITY=NS+"draconic_vitality";
    private static final Map<String,String> SPECIALTIES=Map.of(
        "cave","pickaxe","sea","shovel","forest","axe");
    private static Definition.Path path(String species){
        // Partial mana and potency provider coverage is intentional in this fixture.
        // Do not publish a 50-point tree or treat these providers as the full design.
        var source=JsonParser.parseString("""
            {"schema":1,"rank_xp":[0],"points_per_rank":0,
             "eligibility":{"type":"dragon_species","id":"dragonsurvival:%s_dragon"},
             "skills":[
              {"id":"tyr_progression:draconic_reservoir","max_rank":10,"effects":[
               {"type":"magic_resource_capacity","target":"mahoutsukai:personal_mana","per_rank":1},
               {"type":"magic_resource_capacity","target":"rootsclassic:terra","per_rank":1}]},
              {"id":"tyr_progression:draconic_potency","max_rank":10,"effects":[
               {"type":"magic_personal_spell_potency","target":"irons_spellbooks","per_rank":0.2},
               {"type":"magic_personal_spell_potency","target":"ars_nouveau","per_rank":0.2}]},
              {"id":"tyr_progression:ancient_power","max_rank":10,"effects":[
               {"type":"attribute","attribute":"dragonsurvival:dragon_ability_damage","per_rank":0.2}]},
              {"id":"tyr_progression:draconic_vitality","max_rank":5,"live_rank_when":[
               {"type":"dragon_growth","comparison":">=","value":10},
               {"type":"dragon_growth","comparison":">=","value":25},
               {"type":"dragon_growth","comparison":">=","value":40},
               {"type":"dragon_growth","comparison":">=","value":50},
               {"type":"dragon_growth","comparison":">=","value":60}],"effects":[
               {"type":"attribute","attribute":"minecraft:generic.max_health","per_rank":92}]},
              {"id":"tyr_progression:draconic_scales","max_rank":5,"effects":[
               {"type":"attribute","attribute":"minecraft:generic.armor","per_rank":2}]},
              {"id":"tyr_progression:draconic_claws","max_rank":5,"effects":[
               {"type":"melee_bonus","damage_tag":"minecraft:player_attack","per_rank":2,
                "params":{"native_attack":"dragon_form_melee"}}]},
              {"id":"tyr_progression:draconic_talons","max_rank":5,"effects":[
               {"type":"break_speed_flat","target":"#minecraft:mineable/%s","per_rank":2,
                "params":{"native_mining":"dragon_claw"}}]}
             ]}
            """.formatted(species,SPECIALTIES.get(species))).getAsJsonObject();
        return PathJson.read(NS+species+"_dragon",source);
    }
    @Test void allThreeFoundationShapesHaveSevenSkillsAndFiftyOnePointRanks(){
        for(String species:SPECIALTIES.keySet()){
            var path=path(species);
            assertEquals(7,path.skills().size());
            int total=0;
            for(var skill:path.skills()){
                assertTrue(skill.autoRanks().isEmpty());
                for(int owned=0;owned<skill.maxRank();owned++){
                    assertEquals(1,skill.price(owned));
                    total+=skill.price(owned);
                }
            }
            assertEquals(50,total);
            var talons=path.skill(NS+"draconic_talons").effects().getFirst();
            assertEquals("#minecraft:mineable/"+SPECIALTIES.get(species),talons.selector());
            assertEquals("dragon_claw",talons.params().get("native_mining"));
            assertEquals("dragon_form_melee",path.skill(NS+"draconic_claws").effects().getFirst().params().get("native_attack"));
            assertEquals(500,40+path.skill(VITALITY).maxRank()*path.skill(VITALITY).effects().getFirst().amountPerRank(),1e-9);
            assertFalse(path.skills().stream().flatMap(skill->skill.effects().stream())
                .anyMatch(e->Set.of("magic_resource_recovery","magic_cost_discount","magic_cooldown_reduction").contains(e.type())));
        }
    }
    private static final List<Condition<Double>> GATES=List.of(10,25,40,50,60).stream()
        .<Condition<Double>>map(n->growth->growth==null?Condition.Result.UNAVAILABLE:
            growth>=n?Condition.Result.PASS:Condition.Result.FAIL).toList();
    private record Occurrence(String id,Definition.Effect effect,int rank){}
    private static final class Live implements EffectResolution.Live {
        final Map<String,Track> tracks;
        String species;
        Double growth=60.0;
        Live(Map<String,Track> tracks,String species){this.tracks=tracks;this.species=species;}
        public Track track(String path){return tracks.getOrDefault(path,Track.empty());}
        public boolean pathEligible(String path){return path.equals(NS+species+"_dragon");}
        public int effectiveRank(String path,String skill,int owned){
            return skill.equals(VITALITY)?LiveRankGate.prefix(GATES,growth,owned):owned;
        }
        public boolean hasActivation(String path,String skill){return false;}
        public boolean activationActive(String path,String skill){return false;}
        public boolean effectEligible(String path,String skill,int index){return true;}
        public boolean sprinting(){return false;}
        public boolean sneaking(){return false;}
        public boolean emptyHand(){return true;}
        public boolean unarmored(){return true;}
    }
    @Test void sharedResolverSuspendsWrongFormAndClampsVitalityWithoutErasingPaidRanks(){
        var paths=new java.util.HashMap<String,Definition.Path>();
        var tracks=new java.util.HashMap<String,Track>();
        for(String species:SPECIALTIES.keySet()){
            var path=path(species);
            paths.put(path.id(),path);
            var paid=Track.empty().joinedAtRankOne(50);
            int points=50;
            for(var skill:path.skills()){
                points-=skill.maxRank();
                paid=paid.withSkill(skill.id(),skill.maxRank(),points);
            }
            tracks.put(path.id(),paid);
        }
        var index=EffectIndex.build(paths,type->null);
        var live=new Live(Map.copyOf(tracks),"cave");
        for(String species:SPECIALTIES.keySet()){
            live.species=species;
            live.growth=60.0;
            var full=EffectResolution.resolve(index.all(),live,Occurrence::new);
            assertFalse(full.isEmpty());
            assertTrue(full.stream().allMatch(o->o.id().startsWith("tyr_progression/"+species+"_dragon/")));
            assertEquals(460,hp(full),1e-9);
            live.growth=25.0;
            assertEquals(184,hp(EffectResolution.resolve(index.all(),live,Occurrence::new)),1e-9);
            live.growth=null;
            assertEquals(0,hp(EffectResolution.resolve(index.all(),live,Occurrence::new)),1e-9);
            live.species="human";
            assertTrue(EffectResolution.resolve(index.all(),live,Occurrence::new).isEmpty());
            live.species=species;
            live.growth=60.0;
            assertEquals(460,hp(EffectResolution.resolve(index.all(),live,Occurrence::new)),1e-9);
            assertEquals(5,tracks.get(NS+species+"_dragon").skillRank(VITALITY));
            assertEquals(0,tracks.get(NS+species+"_dragon").points());
        }
    }
    private static double hp(List<Occurrence> effects){
        return effects.stream().filter(o->o.effect().attribute().equals("minecraft:generic.max_health"))
            .mapToDouble(o->o.effect().amountPerRank()*o.rank()).sum();
    }
}
