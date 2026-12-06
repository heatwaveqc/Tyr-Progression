package io.github.heatwaveqc.tyr.progression;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.heatwaveqc.tyr.progression.data.ChallengeHudSpec;
import io.github.heatwaveqc.tyr.progression.data.PotionEnrollmentTrigger;
import io.github.heatwaveqc.tyr.progression.data.ObservedTrialSpec;
import io.github.heatwaveqc.tyr.progression.compat.physiology.NativeCompatibilityDeclarations;
import io.github.heatwaveqc.tyr.progression.compat.physiology.NativePhysiologyPolicy.Form;
import org.junit.jupiter.api.Test;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;

final class SexyDemonPathTest {
    private static final String PREFIX = "/data/tyr_progression/";
    private static JsonObject load(String path) throws Exception {
        try (var stream = SexyDemonPathTest.class.getResourceAsStream(PREFIX + path)) {
            assertNotNull(stream, path);
            return JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    @Test void installedTreeParsesWithExactlyOneHundredPaidRanksAndTenFreeEntitlements() throws Exception {
        var raw = load("tyr_progression/paths/sexy_demon.json");
        var path = TestPaths.read("tyr_progression:sexy_demon", raw);
        var authoredSkills=new HashSet<String>();
        for(var row:raw.getAsJsonArray("skills"))assertTrue(authoredSkills.add(row.getAsJsonObject().get("id").getAsString()));
        assertEquals(authoredSkills,path.skills().stream().map(s->s.id()).collect(java.util.stream.Collectors.toSet()));
        var authoredMilestones=new HashSet<String>();
        for(var row:raw.getAsJsonArray("milestones"))assertTrue(authoredMilestones.add(row.getAsJsonObject().get("id").getAsString()));
        assertEquals(authoredMilestones,path.milestones().stream().map(m->m.id()).collect(java.util.stream.Collectors.toSet()));
        assertEquals(3, ObservedTrialSpec.parse(raw, path).size());
        assertEquals(1, ChallengeHudSpec.parse(raw, path).size());
        var ids = new HashSet<String>();
        int paid = 0, free = 0;
        for (var skill : path.skills()) {
            assertTrue(ids.add(skill.id()));
            assertFalse(skill.effects().isEmpty(), skill.id());
            assertEquals(0, skill.stepCost(), skill.id());
            if (skill.baseCost() == 0) {
                free++;
                assertEquals(1, skill.maxRank());
            } else {
                assertEquals(1, skill.baseCost(), skill.id());
                paid += skill.maxRank();
            }
        }
        assertEquals(100, paid);
        assertEquals(10, free);
        assertEquals(Set.of(Form.CAVE_DRAGON), NativeCompatibilityDeclarations.read(raw));
    }

    @Test void initiationRequiresCompletedInfestationDrinkInNetherOnly() throws Exception {
        var raw = load("tyr_progression/paths/sexy_demon.json");
        var spec = PotionEnrollmentTrigger.parse(raw);
        assertNotNull(spec);
        assertFalse(raw.has("entity_offering"));
        assertEquals("tyr_progression:sexy_demon_initiation", spec.completionEvent());
        assertEquals("minecraft:the_nether", spec.requiredDimension());
        assertTrue(spec.requiredEffect().isEmpty());
        assertTrue(spec.requiredAdvancement().isEmpty());
        assertTrue(spec.clearEffects().isEmpty(), "Preserve native Infested effect");
        assertTrue(spec.matches("minecraft:potion", "minecraft:infested", false, false, "minecraft:the_nether"));
        assertFalse(spec.matches("minecraft:potion", "minecraft:infested", true, true, "minecraft:overworld"));
        assertFalse(spec.matches("minecraft:potion", "minecraft:infested", true, true, "minecraft:the_end"));
        assertFalse(spec.matches("minecraft:potion", "minecraft:infested", true, true));
        assertFalse(spec.matches("minecraft:splash_potion", "minecraft:infested", true, true, "minecraft:the_nether"));
        assertFalse(spec.matches("minecraft:lingering_potion", "minecraft:infested", true, true, "minecraft:the_nether"));
        assertFalse(spec.matches("minecraft:potion", "minecraft:poison", true, true, "minecraft:the_nether"));
    }

    @Test void affinityBudgetMatchesApprovedEndpointsWithoutDuplicateAffinities() throws Exception {
        var raw = load("tyr_progression/paths/sexy_demon.json");
        int ranks = 0;
        double favored = 0, opposed = 0, neutral = 0;
        for (var e : raw.getAsJsonArray("skills")) {
            var skill = e.getAsJsonObject();
            for (var effect : skill.getAsJsonArray("effects")) {
                var fx = effect.getAsJsonObject();
                if (!fx.get("type").getAsString().equals("magic_affinity_potency")) continue;
                int n = skill.get("max_rank").getAsInt();
                ranks += n;
                var p = fx.getAsJsonObject("params");
                assertEquals("tyr_progression:magic/demonic,tyr_progression:magic/fire", p.get("favorable_tags").getAsString());
                assertEquals("tyr_progression:magic/holy,tyr_progression:magic/nature", p.get("opposed_tags").getAsString());
                favored += n * fx.get("per_rank").getAsDouble();
                opposed += n * p.get("opposed_per_rank").getAsDouble();
                neutral += n * p.get("neutral_per_rank").getAsDouble();
            }
        }
        assertEquals(30, ranks);
        assertEquals(2.0, 1 + favored, 1e-9);
        assertEquals(0.25, 1 + opposed, 1e-9);
        assertEquals(1.25, 1 + neutral, 1e-9);
    }

    @Test void allPathOwnedTagsAreBundled() throws Exception {
        for (String name : new String[]{"charm", "tame"}) {
            var tag = load("tags/entity_type/sexy_demon_" + name + ".json");
            assertEquals(2, tag.getAsJsonArray("values").size());
            assertFalse(tag.get("replace").getAsBoolean());
        }
        var foods = load("tags/item/sexy_demon_food.json");
        assertFalse(foods.get("replace").getAsBoolean());
        for (var value : foods.getAsJsonArray("values"))
            assertFalse(value.getAsJsonObject().get("required").getAsBoolean());
    }
}
