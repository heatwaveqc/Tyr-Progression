package io.github.heatwaveqc.tyr.progression;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.heatwaveqc.tyr.progression.data.Eligibility;
import org.junit.jupiter.api.Test;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.stream.Collectors;
import static org.junit.jupiter.api.Assertions.*;

class ModernHunterPathTest {
    private static final String NS = "tyr_progression:";
    private static final String PATH = NS + "hunter";
    private static final String LICENSE = NS + "hunter_favored_enemy";
    private static final String STYLE = NS + "hunter_training_style";

    @Test void everyLegalStyleAndPreyCombinationHasExactlyOneHundredPaidRanks() throws Exception {
        try(var stream = getClass().getClassLoader().getResourceAsStream(
                "data/tyr_progression/tyr_progression/paths/hunter.json")) {
            assertNotNull(stream);
            var raw = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
            var path = TestPaths.read(PATH, raw);
            var byId = new HashMap<String, JsonObject>();
            for (var element : raw.getAsJsonArray("skills")) {
                var skill = element.getAsJsonObject();
                assertNull(byId.put(skill.get("id").getAsString(), skill), "duplicate skill");
                assertFalse(skill.getAsJsonArray("effects").isEmpty(), "empty skill");
                if (skill.has("eligibility")) assertDoesNotThrow(() -> Eligibility.parse(skill.get("eligibility")));
            }
            var licenses = path.skills().stream().filter(s -> LICENSE.equals(s.choiceGroup())).toList();
            var styles = path.skills().stream().filter(s -> STYLE.equals(s.choiceGroup())).toList();
            var paid = path.skills().stream().filter(s -> s.baseCost() > 0).toList();
            assertFalse(licenses.isEmpty());
            assertFalse(styles.isEmpty());
            for (var s : paid) {
                assertEquals(1, s.baseCost(), s.id());
                assertEquals(0, s.stepCost(), s.id());
            }
            var licenseIds = licenses.stream().map(s -> s.id()).collect(Collectors.toSet());
            var shared = paid.stream().filter(s -> !STYLE.equals(s.choiceGroup())
                && s.requiresSkills().stream().noneMatch(licenseIds::contains)).toList();
            assertEquals(62, shared.stream().mapToInt(s -> s.maxRank()).sum());
            for (var license : licenses) {
                assertEquals(0, license.baseCost());
                assertEquals(1, license.maxRank());
                var nodes = paid.stream().filter(s -> s.requiresSkills().contains(license.id())).toList();
                assertEquals(30, nodes.stream().mapToInt(s -> s.maxRank()).sum(), license.id());
                assertEquals(Set.of(8,10,12), nodes.stream().map(s -> s.maxRank()).collect(Collectors.toSet()));
                for (var node : nodes) {
                    assertEquals(List.of(license.id()), node.requiresSkills());
                    var gate = byId.get(node.id()).getAsJsonObject("eligibility");
                    assertEquals("skill_rank", gate.get("type").getAsString());
                    assertEquals(PATH, gate.get("path").getAsString());
                    assertEquals(license.id(), gate.get("id").getAsString());
                    assertEquals(1, gate.get("minimum").getAsInt());
                    for (var effect : node.effects()) assertEquals(license.effects().getFirst().selector(), effect.selector());
                }
                for (var style : styles) {
                    assertEquals(8, style.maxRank(), style.id());
                    assertEquals(100, shared.stream().mapToInt(s -> s.maxRank()).sum()
                        + style.maxRank() + nodes.stream().mapToInt(s -> s.maxRank()).sum());
                }
            }
            for (var node : paid) if (!shared.contains(node) && !styles.contains(node))
                assertEquals(1L, node.requiresSkills().stream().filter(licenseIds::contains).count(), node.id());
            var milestones = path.milestones().stream().map(m -> m.id()).collect(Collectors.toSet());
            for (var s : path.skills()) {
                var json = byId.get(s.id());
                if (!json.has("auto_achievements")) continue;
                assertEquals(0, s.baseCost(), s.id());
                assertEquals(0, s.stepCost(), s.id());
                for (var m : json.getAsJsonArray("auto_achievements"))
                    assertTrue(milestones.contains(m.getAsString()), s.id());
            }
            assertTrue(path.milestones().stream().allMatch(m -> m.xp() == 0 && m.points() == 0));
            assertDoesNotThrow(() -> Eligibility.parse(raw.getAsJsonObject("mastery_completion").get("when")));
        }
    }
}
