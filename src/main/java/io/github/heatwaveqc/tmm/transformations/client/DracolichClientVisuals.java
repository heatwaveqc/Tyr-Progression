package io.github.heatwaveqc.tmm.transformations.client;

import io.github.heatwaveqc.tyr.progression.foundation.NativeProviderVersions;
import io.github.heatwaveqc.tmm.transformations.dracolich.DracolichAppearancePolicy;
import io.github.heatwaveqc.tmm.transformations.network.DracolichVisualState;
import java.util.Map;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.ModList;

/** Per-player, read-only cosmetic decision. No shared renderer state or native writes. */
public final class DracolichClientVisuals {
    private DracolichClientVisuals() { }

    public record Appearance(String species, String age) {
        public ResourceLocation texture() { return DracolichModelLoader.texture(species, age); }
        public ResourceLocation glow() { return DracolichModelLoader.glow(species, age); }
    }

    public static boolean applies(Object dragon) { return appearance(dragon) != null; }

    public static ResourceLocation texture(Object dragon) {
        Appearance appearance = appearance(dragon);
        return appearance == null ? null : appearance.texture();
    }

    public static ResourceLocation glow(Object dragon) {
        Appearance appearance = appearance(dragon);
        return appearance == null ? null : appearance.glow();
    }

    private static Appearance appearance(Object dragon) {
        if (ModList.get().getModContainerById("dragonsurvival")
                .filter(mod -> NativeProviderVersions.dragon(mod.getModInfo().getVersion().toString())).isEmpty()) return null;
        try {
            // Smithing/skin-editor fake players retain their native preview behavior.
            if (dragon.getClass().getField("overrideUUIDWithLocalPlayerForTextureFetch").getBoolean(dragon)) return null;
            Object owner = dragon.getClass().getMethod("getPlayer").invoke(dragon);
            if (!(owner instanceof Player player) || !DracolichVisualState.active(player.getUUID())) return null;
            if (player.getClass().getName().equals("by.dragonsurvivalteam.dragonsurvival.client.util.FakeClientPlayer")) return null;
            Class<?> provider = Class.forName("by.dragonsurvivalteam.dragonsurvival.common.capability.DragonStateProvider");
            Object state = provider.getMethod("getData", Player.class).invoke(null, player);
            String species = state.getClass().getMethod("speciesId").invoke(state).toString();
            String body = state.getClass().getMethod("bodyId").invoke(state).toString();
            String modelId = state.getClass().getMethod("getModel").invoke(state).toString();
            if (!DracolichAppearancePolicy.supports(species, body, modelId)) return null;

            Class<?> cache = Class.forName("software.bernie.geckolib.cache.GeckoLibCache");
            Map<?, ?> models = (Map<?, ?>) cache.getMethod("getBakedModels").invoke(null);
            Object model = models.get(DracolichModelLoader.MODEL);
            if (model == null) return null;
            Optional<?> torso = (Optional<?>) model.getClass().getMethod("getBone", String.class).invoke(model, "Torso");
            if (torso.isEmpty()) return null;

            String habitat = switch (species) {
                case "dragonsurvival:cave_dragon" -> "cave";
                case "dragonsurvival:sea_dragon" -> "sea";
                case "dragonsurvival:forest_dragon" -> "forest";
                default -> throw new IllegalStateException("Unsupported Dracolich species");
            };
            return new Appearance(habitat, ageTier(state));
        } catch (ReflectiveOperationException | LinkageError | RuntimeException failure) {
            return null;
        }
    }

    /** Dragon Survival's stock stage keys map directly to the agreed three-age art progression. */
    private static String ageTier(Object state) throws ReflectiveOperationException {
        String stage = state.getClass().getMethod("stageKey").invoke(state).toString().toLowerCase();
        if (stage.contains("newborn") || stage.contains("hatchling") || stage.contains("young")) return "early";
        if (stage.contains("ancient") || stage.contains("elder")) return "late";
        if (stage.contains("adult") || stage.contains("mature")) return "mature";
        // An addon-defined stage remains visually safe and readable until it receives an explicit art tier.
        return "mature";
    }
}
