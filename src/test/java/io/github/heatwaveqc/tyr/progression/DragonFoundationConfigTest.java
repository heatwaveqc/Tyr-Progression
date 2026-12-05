package io.github.heatwaveqc.tyr.progression;

import com.google.gson.JsonObject;
import io.github.heatwaveqc.tyr.progression.data.PathJson;
import io.github.heatwaveqc.tyr.progression.foundation.Condition;
import io.github.heatwaveqc.tyr.progression.foundation.EffectIndex;
import io.github.heatwaveqc.tyr.progression.foundation.EffectResolution;
import io.github.heatwaveqc.tyr.progression.foundation.LiveRankGate;
import io.github.heatwaveqc.tyr.progression.model.Definition;
import io.github.heatwaveqc.tyr.progression.state.Track;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** One purchased foundation track across species, exercised through the real effect resolver.
 * Native observations are synthetic here; provider acceptance remains separate. */
class DragonFoundationConfigTest {
    private static final String NS=DragonV2TreeCandidateTest.NS;
    private static final String PATH=DragonV2TreeCandidateTest.PATH;
    private static final String FOUNDATION=NS+"foundation/";
    private static final String VITALITY=FOUNDATION+"draconic_vitality";
    private static final String TALONS=FOUNDATION+"draconic_talons";
    private static final List<String> SPECIES=DragonV2TreeCandidateTest.SPECIES;
    private static final Map<String,String> SPECIALTIES=Map.of("cave","pickaxe","sea","shovel","forest","axe");
    private static final List<Condition<Double>> GATES=List.of(10,25,40,50,60).stream()
        .<Condition<Double>>map(n->growth->growth==null?Condition.Result.UNAVAILABLE:
            growth>=n?Condition.Result.PASS:Condition.Result.FAIL).toList();
    private record Occurrence(String id,Definition.Effect effect,int rank){}
    private static final class Live implements EffectResolution.Live {
        final Track paid;
        final Map<String,JsonObject> skills;
        String species;
        Double growth=60.0;
        Live(Track paid,Map<String,JsonObject> skills){this.paid=paid;this.skills=skills;}
        public Track track(String path){return PATH.equals(path)?paid:Track.empty();}
        public boolean pathEligible(String path){return PATH.equals(path)&&SPECIES.contains(species);}
        public int effectiveRank(String path,String skill,int owned){
            return skill.equals(VITALITY)?LiveRankGate.prefix(GATES,growth,owned):owned;
        }
        public boolean hasActivation(String path,String skill){return false;}
        public boolean activationActive(String path,String skill){return false;}
        public boolean effectEligible(String path,String skill,int index){
            var raw=skills.get(skill);
            if(raw.has("eligibility")&&!matches(raw.getAsJsonObject("eligibility")))return false;
            var effect=raw.getAsJsonArray("effects").get(index).getAsJsonObject();
            // Test the exact species selectors, not unrelated environment conditions.
            return !effect.has("when")||!"dragon_species".equals(effect.getAsJsonObject("when").get("type").getAsString())
                ||matches(effect.getAsJsonObject("when"));
        }
        private boolean matches(JsonObject gate){
            return gate.get("id").getAsString().equals("dragonsurvival:"+species+"_dragon");
        }
        public boolean sprinting(){return false;}
        public boolean sneaking(){return false;}
        public boolean emptyHand(){return true;}
        public boolean unarmored(){return true;}
    }
    @Test void samePaidFoundationSurvivesSpeciesChangeAndOnlyCurrentSpecialtyApplies() throws Exception {
        var raw=DragonV2TreeCandidateTest.read();
        var path=PathJson.read(PATH,TestPaths.project(raw));
        var skillData=new java.util.HashMap<String,JsonObject>();
        for(var row:raw.getAsJsonArray("skills")){
            var skill=row.getAsJsonObject();skillData.put(skill.get("id").getAsString(),skill);
        }
        var paid=Track.empty().joinedAtRankOne(200);
        int points=200;
        for(var skill:path.skills()){
            if(skillData.get(skill.id()).has("auto_achievements"))continue;
            points-=skill.maxRank();
            paid=paid.withSkill(skill.id(),skill.maxRank(),points);
        }
        var index=EffectIndex.build(Map.of(PATH,path),type->null);
        var live=new Live(paid,Map.copyOf(skillData));
        for(String species:SPECIES){
            live.species=species;
            live.growth=60.0;
            var full=EffectResolution.resolve(index.all(),live,Occurrence::new);
            assertFalse(full.isEmpty());
            String foundationPrefix="tyr_progression/dragon/tyr_progression/foundation/";
            String branchPrefix="tyr_progression/dragon/tyr_progression/"+species+"/";
            assertTrue(full.stream().allMatch(o->o.id().startsWith(foundationPrefix)||o.id().startsWith(branchPrefix)));
            assertEquals(460,hp(full),1e-9);
            var talons=full.stream().filter(o->o.effect().type().equals("break_speed_flat")).toList();
            assertEquals(1,talons.size());
            assertEquals("#minecraft:mineable/"+SPECIALTIES.get(species),talons.getFirst().effect().selector());
            assertEquals(10,talons.getFirst().effect().amountPerRank()*talons.getFirst().rank(),1e-9);
            live.growth=25.0;
            assertEquals(184,hp(EffectResolution.resolve(index.all(),live,Occurrence::new)),1e-9);
            live.growth=null;
            assertEquals(0,hp(EffectResolution.resolve(index.all(),live,Occurrence::new)),1e-9);
            live.species="human";
            assertTrue(EffectResolution.resolve(index.all(),live,Occurrence::new).isEmpty());
            live.species=species;
            live.growth=60.0;
            assertEquals(460,hp(EffectResolution.resolve(index.all(),live,Occurrence::new)),1e-9);
            assertEquals(5,paid.skillRank(VITALITY));
            assertEquals(5,paid.skillRank(TALONS));
            assertEquals(0,paid.points());
        }
    }
    private static double hp(List<Occurrence> effects){
        return effects.stream().filter(o->o.effect().attribute().equals("minecraft:generic.max_health"))
            .mapToDouble(o->o.effect().amountPerRank()*o.rank()).sum();
    }
}
