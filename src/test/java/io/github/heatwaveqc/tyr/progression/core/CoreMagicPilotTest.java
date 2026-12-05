package io.github.heatwaveqc.tyr.progression.core;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** Protect the five magic fundamentals and Expanded Library without changing either contract. */
class CoreMagicPilotTest {
    @Test void sourceBackedCoreFundamentalsArePlayableAndCostOnePerRank() throws Exception {
        String path = "/data/tyr_progression/tyr_progression/paths/core.json";
        try (var raw = CoreMagicPilotTest.class.getResourceAsStream(path)) {
            assertNotNull(raw, "Core datapack must be bundled with the Progression jar");
            var parsed = JsonParser.parseReader(
                    new InputStreamReader(raw, StandardCharsets.UTF_8)).getAsJsonObject();
            assertEquals("automatic", parsed.get("enrollment").getAsString());
            assertEquals("tyr_progression:mxp", parsed.get("xp_channel").getAsString());
            var allSkills = parsed.getAsJsonArray("skills");
            var skills = new com.google.gson.JsonArray();
            for (var entry : allSkills) {
                var id = entry.getAsJsonObject().get("id").getAsString();
                if (id.startsWith("tyr_progression:tmm_magic_") || id.equals("tyr_progression:expanded_library"))
                    skills.add(entry);
            }
            assertEquals(6, skills.size(), "Five existing magic fundamentals plus Expanded Library");
            var ids = new HashSet<String>();
            for (var el : skills) {
                JsonObject skill = el.getAsJsonObject();
                String id = skill.get("id").getAsString();
                assertTrue(id.startsWith("tyr_progression:"), id);
                assertTrue(ids.add(id), "Duplicate Core skill: " + id);
                if (id.equals("tyr_progression:expanded_library")) {
                    assertEquals(2, skill.get("max_rank").getAsInt());
                    assertEquals(1, skill.get("required_rank").getAsInt());
                    assertEquals("tyr_progression:mxp", skill.get("xp_channel").getAsString());
                    assertEquals(2, skill.getAsJsonArray("rank_costs").size());
                    for (var cost : skill.getAsJsonArray("rank_costs")) assertEquals(1, cost.getAsInt());
                    assertEquals("tyr_progression:first_spellbook", skill.getAsJsonArray("requires_milestones").get(0).getAsString());
                    var effect = skill.getAsJsonArray("effects").get(0).getAsJsonObject();
                    assertEquals("curio_slot_capacity", effect.get("type").getAsString());
                    assertEquals(1, effect.get("per_rank").getAsInt());
                    assertEquals("spellbook", effect.getAsJsonObject("params").get("slot").getAsString());
                    continue;
                }
                int ranks=id.equals("tyr_progression:tmm_magic_quickening")?10:5;
                assertEquals(ranks, skill.get("max_rank").getAsInt());
                assertEquals(1, skill.get("required_rank").getAsInt());
                assertEquals("tyr_progression:mxp", skill.get("xp_channel").getAsString());
                var costs = skill.getAsJsonArray("rank_costs");
                assertEquals(ranks, costs.size());
                for (var cost : costs) assertEquals(1, cost.getAsInt());
                assertFalse(skill.getAsJsonArray("effects").isEmpty());
                for (var fxEl : skill.getAsJsonArray("effects")) {
                    var fx = fxEl.getAsJsonObject();
                    assertTrue(java.util.Set.of("attribute","magic_potency","magic_resource_capacity","magic_resource_recovery","magic_cast_time_reduction","magic_cooldown_reduction").contains(fx.get("type").getAsString()));
                    assertEquals(ranks, fx.getAsJsonArray("rank_values").size());
                }
            }
            assertTrue(ids.contains("tyr_progression:tmm_magic_reservoir_1"));
            assertTrue(ids.contains("tyr_progression:tmm_magic_wellspring_1"));
            assertTrue(ids.contains("tyr_progression:tmm_magic_thrift_1"));
            assertTrue(ids.contains("tyr_progression:tmm_magic_potency_1"));
            assertTrue(ids.contains("tyr_progression:expanded_library"));
            var expected=java.util.Map.ofEntries(
                java.util.Map.entry("ars_nouveau:ars_nouveau.perk.max_mana",100d),
                java.util.Map.entry("irons_spellbooks:max_mana",100d),
                java.util.Map.entry("psi:total_psi",5000d),
                java.util.Map.entry("ars_nouveau:ars_nouveau.perk.mana_regen",2.5d),
                java.util.Map.entry("irons_spellbooks:mana_regen",1d),
                java.util.Map.entry("psi:regen",25d),
                java.util.Map.entry("forbidden_arcanus:generic.aureal_regeneration",2.5d),
                java.util.Map.entry("goety:soul_discount",.3d),
                java.util.Map.entry("neovitae:sigil_cost_reduction",30d),
                java.util.Map.entry("ars_nouveau:ars_nouveau.perk.spell_damage",5d),
                java.util.Map.entry("irons_spellbooks:spell_power",1d),
                java.util.Map.entry("goety:spell_potency",100d),
                java.util.Map.entry("magic_potency/eidolon_repraised:frost",1d),
                java.util.Map.entry("magic_resource_capacity/mahoutsukai:personal_mana",1d),
                java.util.Map.entry("magic_resource_recovery/mahoutsukai:personal_mana",1d),
                java.util.Map.entry("magic_resource_capacity/rootsclassic:terra",1d),
                java.util.Map.entry("magic_resource_recovery/rootsclassic:terra",1d),
                java.util.Map.entry("magic_resource_capacity/witchery:player_blood",1d),
                java.util.Map.entry("magic_resource_recovery/witchery:player_blood",1d),
                java.util.Map.entry("irons_spellbooks:cast_time_reduction",.5d),
                java.util.Map.entry("irons_spellbooks:cooldown_reduction",.5d),
                java.util.Map.entry("goety:casting_speed",.5d),
                java.util.Map.entry("goety:cooldown_discount",.5d),
                java.util.Map.entry("ars_conflux:cast_time_reduction",.5d),
                java.util.Map.entry("ars_conflux:cooldown_reduction",.5d),
                java.util.Map.entry("magic_cooldown_reduction/primalmagick:spell",.5d),
                java.util.Map.entry("magic_cooldown_reduction/scriptor:personal_spell",.5d),
                java.util.Map.entry("magic_cooldown_reduction/scriptor:artifact_spell",.5d),
                java.util.Map.entry("magic_cast_time_reduction/voidscape:spell_tome",.5d),
                java.util.Map.entry("magic_cooldown_reduction/voidscape:spell_tome",.5d),
                java.util.Map.entry("magic_cooldown_reduction/hexcasting:packaged_hex",.5d));
            var seen=new HashSet<String>();
            for(var el:skills)for(var fxEl:el.getAsJsonObject().getAsJsonArray("effects")){
                if(el.getAsJsonObject().get("id").getAsString().equals("tyr_progression:expanded_library"))continue;
                var fx=fxEl.getAsJsonObject();
                String binding=fx.has("attribute")?fx.get("attribute").getAsString():fx.get("type").getAsString()+"/"+fx.get("target").getAsString();
                assertTrue(seen.add(binding),binding);
                assertNotNull(expected.get(binding),binding);
                int ranks=el.getAsJsonObject().get("max_rank").getAsInt();
                for(int n=1;n<=ranks;n++)
                    assertEquals(expected.get(binding)*n/ranks,fx.getAsJsonArray("rank_values").get(n-1).getAsDouble(),1e-9,binding);
            }
            assertEquals(expected.keySet(),seen);
            assertTrue(ids.contains("tyr_progression:tmm_magic_quickening"));
        }
    }

    @Test void expandedCoreCandidateUsesRealSchemaAndOnePointRanks() throws Exception {
        String path = "/data/tyr_progression/tyr_progression/paths/core.json";
        try (var raw = CoreMagicPilotTest.class.getResourceAsStream(path)) {
            assertNotNull(raw);
            var parsed = JsonParser.parseReader(new InputStreamReader(raw, StandardCharsets.UTF_8)).getAsJsonObject();
            var definition = io.github.heatwaveqc.tyr.progression.data.PathJson.read("tyr_progression:core", parsed);
            assertEquals(15, definition.skills().size());
            var expected = java.util.Map.ofEntries(
                java.util.Map.entry("core_health_boost", 5),
                java.util.Map.entry("core_block_reach", 2),
                java.util.Map.entry("core_attack_damage", 3),
                java.util.Map.entry("core_sneaking_speed", 7),
                java.util.Map.entry("core_speed_boost", 3),
                java.util.Map.entry("core_swim_speed", 5),
                java.util.Map.entry("core_excavation", 6),
                java.util.Map.entry("core_metabolism", 3),
                java.util.Map.entry("core_wisdom", 3));
            var reference = java.util.Map.of(
                "core_health_boost", 20d, "core_block_reach", 4.5d,
                "core_attack_damage", 1d, "core_sneaking_speed", .3d,
                "core_speed_boost", .1d, "core_swim_speed", 1d,
                "core_excavation", 1d, "core_metabolism", 1d, "core_wisdom", 1d);
            var mastery = java.util.Map.of(
                "core_health_boost", 1d, "core_block_reach", .5d,
                "core_attack_damage", 1d, "core_sneaking_speed", 1.5d,
                "core_speed_boost", 1d, "core_swim_speed", 1d,
                "core_excavation", 1.5d, "core_metabolism", 1d, "core_wisdom", 1d);
            int points = 0;
            var seen = new HashSet<String>();
            for (var entry : parsed.getAsJsonArray("skills")) {
                var skill = entry.getAsJsonObject();
                String id = skill.get("id").getAsString().substring("tyr_progression:".length());
                assertTrue(seen.add(id), id);
                int ranks = skill.get("max_rank").getAsInt();
                assertEquals(ranks, skill.getAsJsonArray("rank_costs").size());
                for (var cost : skill.getAsJsonArray("rank_costs")) {
                    assertEquals(1, cost.getAsInt(), id);
                    points += cost.getAsInt();
                }
                assertEquals("tyr_progression:mxp", skill.get("xp_channel").getAsString());
                if (!id.startsWith("core_")) continue;
                assertEquals(expected.get(id).intValue(), ranks, id);
                assertEquals(1, skill.getAsJsonArray("effects").size(), id);
                double perRank = skill.getAsJsonArray("effects").get(0).getAsJsonObject().get("per_rank").getAsDouble();
                double fraction = perRank / reference.get(id);
                assertTrue(fraction >= .2 - 1e-9, id + " must give at least 20% of reference per rank");
                assertEquals(mastery.get(id).doubleValue(), fraction * ranks, 1e-9, id);
            }
            assertTrue(seen.containsAll(expected.keySet()));
            assertEquals(69, points, "Do not silently advertise a completed 100-point tree");
        }
    }
}
