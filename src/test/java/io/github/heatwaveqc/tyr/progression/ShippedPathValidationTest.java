package io.github.heatwaveqc.tyr.progression;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.heatwaveqc.tyr.progression.data.ChannelConfig;
import io.github.heatwaveqc.tyr.progression.data.ExperienceEconomyConfig;
import io.github.heatwaveqc.tyr.progression.data.HarvestGeneration;
import io.github.heatwaveqc.tyr.progression.data.MagicCatalog;
import io.github.heatwaveqc.tyr.progression.data.PathJson;
import io.github.heatwaveqc.tyr.progression.model.Definition;
import io.github.heatwaveqc.tyr.progression.model.XpChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** Offline coverage of every shipped Path using the production parsers and
 * the existing deterministic vanilla harvest survey, not a second schema. */
class ShippedPathValidationTest {
    private static Map<String,JsonObject> readCatalog(Path data, String category) throws Exception {
        var result = new HashMap<String,JsonObject>();
        try (var files = Files.walk(data)) {
            for (var path : files.filter(Files::isRegularFile).sorted().toList()) {
                var rel = data.relativize(path);
                if (rel.getNameCount() < 4 || !rel.getName(1).toString().equals("tyr_progression")
                    || !rel.getName(2).toString().equals(category) || !path.toString().endsWith(".json")) continue;
                var name = rel.subpath(3,rel.getNameCount()).toString().replace('\\','/');
                String id = rel.getName(0) + ":" + name.substring(0,name.length()-5);
                var doc = JsonParser.parseString(Files.readString(path)).getAsJsonObject();
                assertNull(result.put(id,doc),"Duplicate resource " + id);
            }
        }
        return result;
    }

    @Test void shippedPathsParseAndBindAgainstShippedCatalogs() throws Exception {
        Path data = TestFiles.processed("data");
        var paths = readCatalog(data,"paths");
        assertFalse(paths.isEmpty(),"No shipped Path resources");
        assertEquals(readCatalog(TestFiles.source("src/main/resources/data"),"paths"),paths,
            "Processed paths must match the complete source inventory and content");
        var experience = readCatalog(data,"experience_systems");
        var economy = ExperienceEconomyConfig.read(JsonParser.parseString(Files.readString(
            data.resolve("tyr_progression/tyr_progression/economy.json"))).getAsJsonObject());
        var magic = MagicCatalog.read(JsonParser.parseString(Files.readString(
            data.resolve("tyr_progression/tyr_progression/magic_stats.json"))).getAsJsonObject());
        var systems = new HashMap<>(ChannelConfig.definitions(experience,1.02));
        for (var entry : economy.systems().entrySet())
            systems.putIfAbsent(entry.getKey(), XpChannel.generic(entry.getKey(),
                economy.growth(entry.getKey()),entry.getKey(),"Points"));
        var raw = new HashMap<String,JsonObject>();
        var definitions = new HashMap<String,Definition.Path>();
        for (var entry : paths.entrySet()) {
            var id=entry.getKey();
            var expanded=HarvestGeneration.expand(id,entry.getValue(),(i,b)->ClassicMonkCandidateTest.vanillaSurvey()).path();
            raw.put(id,expanded);
            definitions.put(id,PathJson.read(id,ChannelConfig.treeInput(MagicCatalog.expand(expanded,magic),systems)));
        }
        assertEquals(paths.keySet(),definitions.keySet());
        ChannelConfig.bind(systems,definitions,raw);
        ExperienceEconomyConfig.validateReferences(economy,definitions,experience.keySet());
    }
}
