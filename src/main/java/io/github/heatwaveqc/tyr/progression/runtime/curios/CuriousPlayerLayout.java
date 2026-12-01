package io.github.heatwaveqc.tyr.progression.runtime.curios;

import io.github.heatwaveqc.tyr.progression.ProgressionMod;
import io.github.heatwaveqc.tyr.progression.foundation.CuriousSlotLayout;
import net.minecraft.nbt.CompoundTag;
import net.neoforged.fml.ModList;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.lang.reflect.Method;
import java.util.LinkedHashMap;
import java.util.Map;

/** Native player-definition projection candidate for Curios 9.5.1.
 * Not a login reset or a modifier reconciler. The future initialization hook
 * must establish fresh/migrated ownership BEFORE calling this method.
 * Currently deliberately unregistered: no live inventory migration is implied.
 */
public final class CuriousPlayerLayout {
    private CuriousPlayerLayout() {}

    private static final class Binding {
        static final Api API = load();
        static Api load() {
            if (!ModList.get().isLoaded("curios")) return null;
            try (var stream = CuriousPlayerLayout.class.getResourceAsStream("/tyr_progression/curious_slot_layout.json")) {
                if (stream == null) throw new IllegalStateException("Missing slot census");
                var census = CuriousSlotLayout.read(new InputStreamReader(stream, StandardCharsets.UTF_8));
                return new Api(census);
            } catch (Exception | LinkageError e) {
                ProgressionMod.LOGGER.error("Curious player layout projection unavailable", e);
                return null;
            }
        }
    }

    private static final class Api {
        final Map<String, CuriousSlotLayout.Entry> census;
        final Method write, read, identifier, size, order, visible;
        Api(Map<String, CuriousSlotLayout.Entry> census) throws ReflectiveOperationException {
            this.census = census;
            Class<?> type = Class.forName("top.theillusivec4.curios.api.type.ISlotType");
            Class<?> concrete = Class.forName("top.theillusivec4.curios.common.slottype.SlotType");
            write = type.getMethod("writeNbt");
            read = concrete.getMethod("from", CompoundTag.class);
            identifier = type.getMethod("getIdentifier");
            size = type.getMethod("getSize");
            order = type.getMethod("getOrder");
            visible = type.getMethod("useNativeGui");
        }
        CuriousSlotLayout.NativeSlot view(Object slot) throws ReflectiveOperationException {
            return new CuriousSlotLayout.NativeSlot((Integer) order.invoke(slot),
                (Integer) size.invoke(slot), (Boolean) visible.invoke(slot));
        }
    }

    /** All-or-nothing projection of actual slot definitions, preserving native
     * flags, validators, icons and drop policy via the exact native NBT codec.
     * No slot is invented, renamed or removed. No partial map escapes on error.
     */
    public static Map<String, ?> project(Map<String, ?> actual, boolean player, boolean confirmedFresh) {
        if (!player) return actual;
        Api api = Binding.API;
        if (api == null) return actual;
        try {
            Map<String, CuriousSlotLayout.NativeSlot> views = new LinkedHashMap<>();
            for (var e : actual.entrySet()) {
                if (!e.getKey().equals(api.identifier.invoke(e.getValue())))
                    throw new IllegalStateException("Native slot identity mismatch");
                views.put(e.getKey(), api.view(e.getValue()));
            }
            var desired = CuriousSlotLayout.project(api.census, views, true, confirmedFresh);
            Map<String, Object> result = new LinkedHashMap<>();
            for (var e : actual.entrySet()) {
                var before = views.get(e.getKey());
                var after = desired.get(e.getKey());
                if (before.equals(after)) { result.put(e.getKey(), e.getValue()); continue; }
                CompoundTag tag = ((CompoundTag) api.write.invoke(e.getValue())).copy();
                tag.putInt("Size", after.size());
                tag.putInt("Order", after.order());
                Object projected = api.read.invoke(null, tag);
                if (!after.equals(api.view(projected))
                    || !tag.equals(api.write.invoke(projected))
                    || !e.getKey().equals(api.identifier.invoke(projected)))
                    throw new IllegalStateException("Curios slot definition roundtrip changed native properties");
                result.put(e.getKey(), projected);
            }
            return Map.copyOf(result);
        } catch (ReflectiveOperationException | RuntimeException e) {
            ProgressionMod.LOGGER.error("Curious player layout rejected; retaining all native definitions", e);
            return actual;
        }
    }
}
