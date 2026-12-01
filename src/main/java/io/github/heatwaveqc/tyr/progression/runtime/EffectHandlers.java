package io.github.heatwaveqc.tyr.progression.runtime;

import io.github.heatwaveqc.tyr.progression.model.Definition;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.living.LivingEquipmentChangeEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import io.github.heatwaveqc.tyr.progression.data.MechanicalSpec;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.Map;
import java.util.Set;

/**
 * Mod-to-mod extension seam. A custom effect handler is written ONCE; a datapack can
 * then instantiate it on any path/skill with rank, conditions and string parameters.
 * This is trusted Java registration, never script execution from player/config JSON.
 */
public final class EffectHandlers {
    private EffectHandlers() {}
    private static final Set<String> BUILTIN = Set.of(
        "attribute","melee_bonus","damage_bonus","damage_multiplier","break_speed",
        "harvest_tier","gear_durability","animal_friendship",
        "blink","catch_arrows","armor_lock","reserved_fist","water_breathing",
        "purification","faction_neutrality","creeper_peace","treasure_hand",
        "glass_touch","hunger_discipline","monk_leap","withering_stare",
        "water_walk","momentum_glide","blindness_ordeal","lava_protection","xp_growth_reduction",
        "evasion","fast_hands","hunter_specialty","bedrock_rest");
    private static final Registry REGISTRY = new Registry();

    public interface Handler {
        default void tick(ServerPlayer player, Definition.Effect effect, int rank) {}
        default void incoming(ServerPlayer owner, LivingIncomingDamageEvent event,
                              Definition.Effect effect, int rank) {}
        default void harvest(ServerPlayer player, PlayerEvent.HarvestCheck event,
                             Definition.Effect effect, int rank) {}
        default void breakSpeed(ServerPlayer player, PlayerEvent.BreakSpeed event,
                                Definition.Effect effect, int rank) {}
        default void blockBreak(ServerPlayer player, BlockEvent.BreakEvent event,
                                Definition.Effect effect, int rank) {}
        default void kill(ServerPlayer player, LivingDeathEvent event,
                          Definition.Effect effect, int rank) {}
        default void foodConsumed(ServerPlayer player, ItemStack food,
                                  Definition.Effect effect, int rank) {}
        default void useTick(ServerPlayer player, LivingEntityUseItemEvent.Tick event,
                             Definition.Effect effect, int rank) {}
        default void entityInteract(ServerPlayer player, PlayerInteractEvent.EntityInteract event,
                                    Definition.Effect effect, int rank) {}
        default void blockDrops(ServerPlayer player, BlockDropsEvent event,
                                Definition.Effect effect, int rank) {}
        default void projectileImpact(ServerPlayer player, ProjectileImpactEvent event,
                                      Definition.Effect effect, int rank) {}
        default void equipmentChange(ServerPlayer player, LivingEquipmentChangeEvent event,
                                     Definition.Effect effect, int rank) {}
        default void targetChange(ServerPlayer player, LivingChangeTargetEvent event,
                                  Definition.Effect effect, int rank) {}
        default void jump(ServerPlayer player, LivingEvent.LivingJumpEvent event,
                          Definition.Effect effect, int rank) {}
        default void fall(ServerPlayer player, LivingFallEvent event,
                          Definition.Effect effect, int rank) {}
    }

    /**
     * A capability owns its configuration and handler. Decoding and binding must be
     * pure: no player/world access, mutable player state, or registration side effects.
     * A bound handler receives the current effective rank from the normal runtime.
     */
    public interface Capability<C> {
        C decode(Definition.Effect effect);
        Handler bind(C configuration);
        default boolean supportsRankValues() { return false; }
    }

    /**
     * One extension registry for both the existing raw Handler API and typed
     * capabilities. Instances permit isolated schema/dispatch tests. Legacy
     * built-ins remain reserved until their execution is migrated deliberately.
     */
    public static final class Registry {
        private record Entry(Function<Definition.Effect, Handler> bind, boolean rankValues) {}
        private final Map<String, Entry> entries = new ConcurrentHashMap<>();

        public void register(String id, Handler handler) {
            Objects.requireNonNull(handler, "handler");
            insert(id, new Entry(effect -> handler, false));
        }

        public <C> void registerCapability(String id, Capability<C> capability) {
            Objects.requireNonNull(capability, "capability");
            insert(id, new Entry(effect -> {
                C config = Objects.requireNonNull(capability.decode(effect), "capability configuration");
                return Objects.requireNonNull(capability.bind(config), "bound capability handler");
            }, capability.supportsRankValues()));
        }

        private void insert(String id, Entry entry) {
            if (id == null || !id.matches("[a-z0-9_.-]+:[a-z0-9_./-]+"))
                throw new IllegalArgumentException("Custom effect requires namespaced type");
            if (legacyKnown(id) || entries.putIfAbsent(id, entry) != null)
                throw new IllegalArgumentException("Duplicate effect type " + id);
        }

        public boolean known(String id) {
            return legacyKnown(id) || entries.containsKey(id);
        }

        public boolean supportsRankValues(String id) {
            Entry entry = entries.get(id);
            return entry != null && entry.rankValues();
        }

        /** Common schema checks are preserved, followed by capability-owned validation. */
        public void validate(Definition.Effect effect) {
            if (!known(effect.type()))
                throw new IllegalArgumentException("Unregistered effect handler: " + effect.type());
            MechanicalSpec.validate(effect);
            Entry entry = entries.get(effect.type());
            if (entry != null) entry.bind().apply(effect);
        }

        /**
         * Inputs come from the server-owned active-effect resolver. Retain its
         * existing iteration order; do not change damage/cancellation semantics.
         * No per-player state is retained in this registry.
         */
        void dispatch(List<EffectRuntime.Active> activeEffects, Invoker call) {
            for (EffectRuntime.Active active : activeEffects) {
                if (active.rank() < 1) continue;
                Entry entry = entries.get(active.effect().type());
                if (entry != null)
                    call.call(entry.bind().apply(active.effect()), active.effect(), active.rank());
            }
        }
    }

    private static boolean legacyKnown(String id) {
        return BUILTIN.contains(id) || MechanicalSpec.known(id);
    }

    public static Registry registry() { return REGISTRY; }

    public static void register(String id, Handler handler) { REGISTRY.register(id, handler); }

    public static <C> void registerCapability(String id, Capability<C> capability) {
        REGISTRY.registerCapability(id, capability);
    }

    public static boolean known(String id) { return REGISTRY.known(id); }

    private static void dispatch(ServerPlayer player, Invoker call) {
        REGISTRY.dispatch(EffectRuntime.active(player), call);
    }

    @FunctionalInterface interface Invoker {
        void call(Handler handler, Definition.Effect effect, int rank);
    }

    public static void tick(ServerPlayer player) {
        dispatch(player,(h,e,r) -> h.tick(player,e,r));
    }
    public static void incoming(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof ServerPlayer victim)
            dispatch(victim,(h,e,r) -> h.incoming(victim,event,e,r));
        if (event.getSource().getEntity() instanceof ServerPlayer attacker
                && attacker != event.getEntity())
            dispatch(attacker,(h,e,r) -> h.incoming(attacker,event,e,r));
    }
    public static void harvest(ServerPlayer player, PlayerEvent.HarvestCheck event) {
        dispatch(player,(h,e,r) -> h.harvest(player,event,e,r));
    }
    public static void breakSpeed(ServerPlayer player, PlayerEvent.BreakSpeed event) {
        dispatch(player,(h,e,r) -> h.breakSpeed(player,event,e,r));
    }
    public static void blockBreak(ServerPlayer player, BlockEvent.BreakEvent event) {
        dispatch(player,(h,e,r) -> h.blockBreak(player,event,e,r));
    }
    public static void kill(ServerPlayer player, LivingDeathEvent event) {
        dispatch(player,(h,e,r) -> h.kill(player,event,e,r));
    }
    public static void foodConsumed(ServerPlayer player, ItemStack item) {
        dispatch(player,(h,e,r) -> h.foodConsumed(player,item,e,r));
    }
    public static void useTick(ServerPlayer player, LivingEntityUseItemEvent.Tick event) {
        dispatch(player,(h,e,r) -> h.useTick(player,event,e,r));
    }
    public static void entityInteract(ServerPlayer player, PlayerInteractEvent.EntityInteract event) {
        dispatch(player,(h,e,r) -> h.entityInteract(player,event,e,r));
    }
    public static void blockDrops(ServerPlayer player, BlockDropsEvent event) {
        dispatch(player,(h,e,r) -> h.blockDrops(player,event,e,r));
    }
    public static void projectileImpact(ServerPlayer player, ProjectileImpactEvent event) {
        dispatch(player,(h,e,r) -> h.projectileImpact(player,event,e,r));
    }
    public static void equipmentChange(ServerPlayer player, LivingEquipmentChangeEvent event) {
        dispatch(player,(h,e,r) -> h.equipmentChange(player,event,e,r));
    }
    public static void targetChange(ServerPlayer player, LivingChangeTargetEvent event) {
        dispatch(player,(h,e,r) -> h.targetChange(player,event,e,r));
    }
    public static void jump(ServerPlayer player, LivingEvent.LivingJumpEvent event) {
        dispatch(player,(h,e,r) -> h.jump(player,event,e,r));
    }
    public static void fall(ServerPlayer player, LivingFallEvent event) {
        dispatch(player,(h,e,r) -> h.fall(player,event,e,r));
    }
}
