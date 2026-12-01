package io.github.heatwaveqc.tyr.progression.runtime;

import com.google.gson.JsonParser;
import io.github.heatwaveqc.tyr.progression.core.ProgressionMath;
import io.github.heatwaveqc.tyr.progression.data.PathJson;
import io.github.heatwaveqc.tyr.progression.model.Definition;
import io.github.heatwaveqc.tyr.progression.state.Track;
import net.minecraft.server.level.ServerPlayer;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** Test-only extension: no shipping Path, production registration or native world action. */
class CapabilityExtensionTest {
    private static final String ID = "fixture:counting_tick";
    private record Config(int increment) {}

    private static final class CountingCapability implements EffectHandlers.Capability<Config> {
        private final List<Integer> observed;
        private CountingCapability(List<Integer> observed) { this.observed = observed; }

        @Override public Config decode(Definition.Effect effect) {
            int increment = Integer.parseInt(effect.params().getOrDefault("increment", "0"));
            if (increment < 1 || increment > 20)
                throw new IllegalArgumentException("increment must be in [1,20]");
            return new Config(increment);
        }

        @Override public EffectHandlers.Handler bind(Config config) {
            return new EffectHandlers.Handler() {
                @Override public void tick(ServerPlayer player, Definition.Effect effect, int rank) {
                    observed.add(config.increment() * rank);
                }
            };
        }
    }

    private static String path(String type, String increment) {
        return """
            {"schema":1,"rank_xp":[0,10],"skills":[
              {"id":"fixture:count","max_rank":2,"effects":[
                {"type":"%s","params":{"increment":"%s"}}]}]}
            """.formatted(type, increment);
    }

    private static Definition.Path read(EffectHandlers.Registry registry, String json) {
        return PathJson.read("fixture:path", JsonParser.parseString(json).getAsJsonObject(), registry);
    }

    private static List<EffectRuntime.Active> active(Definition.Path path, Track track) {
        var skill = path.skills().getFirst();
        var effect = skill.effects().getFirst();
        int rank = ProgressionMath.effectRank(path, track, skill, effect);
        return rank < 1 ? List.of() : List.of(new EffectRuntime.Active("fixture/count", effect.atRank(rank), rank));
    }

    private static void tick(EffectHandlers.Registry registry, List<EffectRuntime.Active> active) {
        // The fixture deliberately does not touch Minecraft state. The same registry
        // dispatch loop is used by the real ServerPlayer event entry point.
        registry.dispatch(active, (handler, effect, rank) -> handler.tick(null, effect, rank));
    }

    @Test void newCapabilityParsesAndExecutesThroughExistingContract() {
        var observed = new ArrayList<Integer>();
        var registry = new EffectHandlers.Registry();
        registry.registerCapability(ID, new CountingCapability(observed));
        var path = read(registry, path(ID, "3"));
        assertTrue(observed.isEmpty(), "configuration validation must not execute behavior");
        var owner = Track.empty().joinedAtRankOne(0).withSkill("fixture:count", 2, 0);
        var other = Track.empty().joinedAtRankOne(0).withSkill("fixture:count", 1, 0);
        tick(registry, active(path, owner));
        tick(registry, active(path, other));
        tick(registry, active(path, owner));
        assertEquals(List.of(6, 3, 6), observed);
    }

    @Test void unownedAndDepartedTracksDoNotDispatch() {
        var observed = new ArrayList<Integer>();
        var registry = new EffectHandlers.Registry();
        registry.registerCapability(ID, new CountingCapability(observed));
        var path = read(registry, path(ID, "4"));
        tick(registry, active(path, Track.empty().joinedAtRankOne(0)));
        tick(registry, active(path, new Track(false, 0, 1, 0, Map.of("fixture:count", 2), List.of(), Map.of())));
        assertTrue(observed.isEmpty());
    }

    @Test void invalidAndUnknownConfigurationsFailAtParseTime() {
        var registry = new EffectHandlers.Registry();
        registry.registerCapability(ID, new CountingCapability(new ArrayList<>()));
        for (String bad : List.of("0", "21", "not-a-number"))
            assertThrows(IllegalArgumentException.class, () -> read(registry, path(ID, bad)));
        assertThrows(IllegalArgumentException.class, () -> read(registry, path("fixture:unknown", "3")));
        assertThrows(IllegalArgumentException.class, () -> read(new EffectHandlers.Registry(), path(ID, "3")));
        assertFalse(EffectHandlers.known(ID), "fixture registration must not leak into the live registry");
    }

    @Test void duplicateAndInvalidRegistrationCannotReplaceOriginal() {
        var observed = new ArrayList<Integer>();
        var registry = new EffectHandlers.Registry();
        registry.registerCapability(ID, new CountingCapability(observed));
        assertThrows(IllegalArgumentException.class,
            () -> registry.registerCapability(ID, new CountingCapability(new ArrayList<>())));
        assertThrows(IllegalArgumentException.class, () -> registry.register(ID, new EffectHandlers.Handler() {}));
        assertThrows(IllegalArgumentException.class, () -> registry.register("attribute", new EffectHandlers.Handler() {}));
        assertThrows(IllegalArgumentException.class, () -> registry.register("invalid name", new EffectHandlers.Handler() {}));
        assertThrows(NullPointerException.class, () -> registry.register("fixture:null", null));
        var path = read(registry, path(ID, "3"));
        tick(registry, active(path, Track.empty().joinedAtRankOne(0).withSkill("fixture:count", 1, 0)));
        assertEquals(List.of(3), observed);
    }

    @Test void legacyHandlerAndDispatchOrderArePreserved() {
        var observed = new ArrayList<Integer>();
        var registry = new EffectHandlers.Registry();
        registry.registerCapability(ID, new CountingCapability(observed));
        registry.register("fixture:legacy", new EffectHandlers.Handler() {
            @Override public void tick(ServerPlayer player, Definition.Effect effect, int rank) {
                observed.add(-rank);
            }
        });
        var first = read(registry, path(ID, "3")).skills().getFirst().effects().getFirst();
        var legacy = read(registry, path("fixture:legacy", "1")).skills().getFirst().effects().getFirst();
        tick(registry, List.of(new EffectRuntime.Active("a", first, 2),
            new EffectRuntime.Active("b", legacy, 1), new EffectRuntime.Active("c", first, 0),
            new EffectRuntime.Active("d", first, 1)));
        assertEquals(List.of(6, -1, 3), observed);
    }

    @Test void rankSchedulesRequireExplicitCapabilityOptIn() {
        var registry = new EffectHandlers.Registry();
        registry.registerCapability(ID, new CountingCapability(new ArrayList<>()));
        var scheduled = path(ID, "3").replace("\"params\"", "\"rank_values\":[2,6],\"params\"");
        assertThrows(IllegalArgumentException.class, () -> read(registry, scheduled));
        registry.registerCapability("fixture:scheduled", new EffectHandlers.Capability<Double>() {
            @Override public Double decode(Definition.Effect effect) {
                double value = effect.amountPerRank();
                if (value < 1 || value > 4) throw new IllegalArgumentException("bad amount");
                return value;
            }
            @Override public EffectHandlers.Handler bind(Double config) { return new EffectHandlers.Handler() {}; }
            @Override public boolean supportsRankValues() { return true; }
        });
        var valid = scheduled.replace(ID, "fixture:scheduled");
        assertEquals(List.of(2.0, 6.0), read(registry, valid).skills().getFirst().effects().getFirst().rankValues());
        assertThrows(IllegalArgumentException.class, () -> read(registry, valid.replace("[2,6]", "[2,10]")));
    }
}
