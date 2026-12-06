package io.github.heatwaveqc.tyr.progression;

import com.google.gson.JsonParser;
import io.github.heatwaveqc.tyr.progression.core.*;
import io.github.heatwaveqc.tyr.progression.data.ObservedTrialSpec;
import io.github.heatwaveqc.tyr.progression.state.Track;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ObservedTrialSpecTest {
    private static final String JSON="""
      {"schema":1,"rank_xp":[0],"milestones":[
       {"id":"test:water","strict_order":true,"criteria":[{"event":"observed_trial","target":"test:water"}],
        "observed_trial":{"kind":"underwater","ticks":280}},
       {"id":"test:pet","strict_order":true,"after":["test:water"],"criteria":[{"event":"animal_petted_unique","target":"*","count":20}]},
       {"id":"test:arrow","strict_order":true,"after":["test:pet"],"criteria":[{"event":"arrow_dodged","target":"test:arrow","count":5}],
        "observed_trial":{"kind":"arrow_dodge","shooter":"minecraft:skeleton"}}
      ]}
      """;
    @Test void validatesObservedTrialMetadata(){
        var raw=JsonParser.parseString(JSON).getAsJsonObject();
        var path=TestPaths.read("test:path",raw);
        assertEquals(280,ObservedTrialSpec.parse(raw,path).getFirst().ticks());
        raw.getAsJsonArray("milestones").get(0).getAsJsonObject().remove("observed_trial");
        assertThrows(IllegalArgumentException.class,()->ObservedTrialSpec.parse(raw,path));
    }
    @Test void explicitAnyDimensionIsOptInForFireWalkOnly(){
        var raw=JsonParser.parseString(JSON).getAsJsonObject();
        var row=raw.getAsJsonArray("milestones").get(0).getAsJsonObject();
        var observed=row.getAsJsonObject("observed_trial");
        var path=TestPaths.read("test:path",raw);
        var defaultWater=ObservedTrialSpec.parse(raw,path).getFirst();
        assertTrue(defaultWater.matchesDimension("minecraft:overworld"));
        assertFalse(defaultWater.matchesDimension("minecraft:the_nether"));
        observed.addProperty("dimension","*");
        assertThrows(IllegalArgumentException.class,()->ObservedTrialSpec.parse(raw,path));
        observed.addProperty("kind","fire_walk");
        observed.remove("ticks");
        observed.addProperty("distance",10);
        var any=ObservedTrialSpec.parse(raw,path).getFirst();
        assertEquals(10.0,any.distance());
        assertTrue(any.matchesDimension("minecraft:overworld"));
        assertTrue(any.matchesDimension("minecraft:the_nether"));
        assertTrue(any.matchesDimension("example:realm"));
        observed.addProperty("dimension","minecraft:the_nether");
        var scoped=ObservedTrialSpec.parse(raw,path).getFirst();
        assertTrue(scoped.matchesDimension("minecraft:the_nether"));
        assertFalse(scoped.matchesDimension("minecraft:overworld"));
        observed.remove("dimension");
        assertFalse(ObservedTrialSpec.parse(raw,path).getFirst().matchesDimension("minecraft:the_nether"));
        observed.addProperty("dimension","not a valid dimension");
        assertThrows(IllegalArgumentException.class,()->ObservedTrialSpec.parse(raw,path));
    }

    @Test void elementalTrialsValidateTypedThresholds(){
        var raw=JsonParser.parseString(JSON).getAsJsonObject();
        var path=TestPaths.read("test:path",raw);
        var observed=raw.getAsJsonArray("milestones").get(0).getAsJsonObject().getAsJsonObject("observed_trial");
        observed.addProperty("kind","powder_snow");
        observed.addProperty("ticks",340);
        assertEquals(340,ObservedTrialSpec.parse(raw,path).getFirst().ticks());
        observed.addProperty("dimension","*");
        assertTrue(ObservedTrialSpec.parse(raw,path).getFirst().matchesDimension("example:realm"));
        observed.remove("dimension");
        observed.remove("ticks");
        assertThrows(IllegalArgumentException.class,()->ObservedTrialSpec.parse(raw,path));
        observed.addProperty("kind","night_lightning");
        assertThrows(IllegalArgumentException.class,()->ObservedTrialSpec.parse(raw,path));
        observed.addProperty("strikes",3);
        assertEquals(3,ObservedTrialSpec.parse(raw,path).getFirst().strikes());
        observed.addProperty("strikes",3.5);
        assertThrows(IllegalArgumentException.class,()->ObservedTrialSpec.parse(raw,path));
    }
    @Test void completeArmorSetRequiresAllFourExactSlotsAtOnce(){
        var raw=JsonParser.parseString(JSON).getAsJsonObject();
        var row=raw.getAsJsonArray("milestones").get(0).getAsJsonObject();
        var armor=JsonParser.parseString("""
            {"kind":"armor_set","armor":{"head":"botania:manasteel_helmet","chest":"botania:manasteel_chestplate",
             "legs":"botania:manasteel_leggings","feet":"botania:manasteel_boots"}}
            """).getAsJsonObject();
        row.add("observed_trial",armor);
        var path=TestPaths.read("test:path",raw);
        var spec=ObservedTrialSpec.parse(raw,path).getFirst();
        assertTrue(spec.matchesDimension("minecraft:the_nether"));
        assertTrue(spec.matchesArmor(spec.armor()));
        for(String slot:spec.armor().keySet()){
            var worn=new HashMap<>(spec.armor());
            worn.remove(slot);
            assertFalse(spec.matchesArmor(worn));
            worn.put(slot,"minecraft:diamond_boots");
            assertFalse(spec.matchesArmor(worn));
        }
        var wrong=new HashMap<>(spec.armor());
        wrong.put("head",wrong.get("feet"));
        assertFalse(spec.matchesArmor(wrong));
        armor.getAsJsonObject("armor").remove("feet");
        assertThrows(IllegalArgumentException.class,()->ObservedTrialSpec.parse(raw,path));
        armor.getAsJsonObject("armor").addProperty("feet","#c:boots");
        assertThrows(IllegalArgumentException.class,()->ObservedTrialSpec.parse(raw,path));
        armor.getAsJsonObject("armor").addProperty("feet","botania:manasteel_boots");
        armor.addProperty("ticks",2);
        assertThrows(IllegalArgumentException.class,()->ObservedTrialSpec.parse(raw,path));
    }
    @Test void lightningDeduplicatesAndResetsAtDawnAndTimeRewind(){
        var counter=new io.github.heatwaveqc.tyr.progression.data.NightStrikeCounter();
        UUID a=UUID.randomUUID(),b=UUID.randomUUID(),c=UUID.randomUUID();
        counter.strike(13000,a,3);counter.strike(13001,a,3);counter.strike(13002,b,3);
        assertFalse(counter.complete(13002,3));
        counter.strike(13003,c,3);assertTrue(counter.complete(13003,3));
        assertFalse(counter.complete(23000,3));
        counter.strike(37000,a,3);counter.strike(37001,b,3);
        assertFalse(counter.complete(37001,3));
        counter.strike(37002,c,3);assertTrue(counter.complete(37002,3));
        assertFalse(counter.complete(37000,3));
        counter.strike(38000,a,3);assertFalse(counter.complete(38000,3));
    }

    @Test void uniqueSubjectsArePersistentAndCannotPrecount(){
        var raw=JsonParser.parseString(JSON).getAsJsonObject();
        var path=TestPaths.read("test:path",raw);
        var track=Track.empty().joinedAtRankOne(0);
        UUID sheep=UUID.randomUUID();
        var pet=new Signal("animal_petted_unique","minecraft:sheep",Set.of(),sheep);
        assertEquals(track,ProgressionMath.collectMilestoneCriteria(path,track,pet));
        track=track.complete("test:water");
        var once=ProgressionMath.collectMilestoneCriteria(path,track,pet);
        assertEquals(1,once.criterionCount("test:pet/0"));
        assertEquals(once,ProgressionMath.collectMilestoneCriteria(path,once,pet));
        assertEquals(once,ProgressionMath.collectMilestoneCriteria(path,once,new Signal("animal_petted_unique","minecraft:sheep",Set.of())));
        var twice=ProgressionMath.collectMilestoneCriteria(path,once,new Signal("animal_petted_unique","minecraft:sheep",Set.of(),UUID.randomUUID()));
        assertEquals(2,twice.criterionCount("test:pet/0"));
    }
    @Test void resetClearsOnlyActiveArrowTrialAndDistinctReceipts(){
        var path=TestPaths.read("test:path",JsonParser.parseString(JSON).getAsJsonObject());
        var start=Track.empty().joinedAtRankOne(0).complete("test:water").complete("test:pet");
        var arrow=new Signal("arrow_dodged","test:arrow",Set.of(),UUID.randomUUID());
        var once=ProgressionMath.collectMilestoneCriteria(path,start,arrow);
        assertEquals(1,once.criterionCount("test:arrow/0"));
        assertEquals(start,ProgressionMath.resetCriterion(once,path.milestones().getLast(),0));
        assertEquals(once.complete("test:arrow"),ProgressionMath.resetCriterion(once.complete("test:arrow"),path.milestones().getLast(),0));
    }
}
