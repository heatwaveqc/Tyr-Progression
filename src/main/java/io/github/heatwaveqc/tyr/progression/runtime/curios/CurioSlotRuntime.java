package io.github.heatwaveqc.tyr.progression.runtime.curios;

import com.google.common.collect.HashMultimap;
import io.github.heatwaveqc.tyr.progression.runtime.EffectRuntime;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.neoforged.fml.ModList;
import java.util.List;

/** Player-owned capacity, recomputed from saved achievement and current declarative effects. */
public final class CurioSlotRuntime {
    public static final String EFFECT = "curio_slot_capacity";
    public static final String SPELLBOOK = "spellbook";
    public static final ResourceLocation FIRST_BOOK = ResourceLocation.fromNamespaceAndPath("tyr_progression", "first_spellbook");
    private CurioSlotRuntime() {}
    public static int spellbookCapacity(boolean acquired, int paid) {
        return acquired ? 1 + Math.clamp(paid, 0, 2) : 0;
    }
    private static boolean acquired(ServerPlayer player) {
        var server = player.getServer();
        if (server == null) return false;
        var advancement = server.getAdvancements().get(FIRST_BOOK);
        return advancement != null && player.getAdvancements().getOrStartProgress(advancement).isDone();
    }
    public static void reconcile(ServerPlayer player, List<EffectRuntime.Active> effects) {
        if (!ModList.get().isLoaded("curios")) return;
        var desired = HashMultimap.<String, AttributeModifier>create();
        int paidBooks = 0;
        for (var active : effects) {
            var effect = active.effect();
            if (!EFFECT.equals(effect.type())) continue;
            String slot = effect.params().getOrDefault("slot", "");
            if (!slot.matches("[a-z0-9_]{1,64}")) continue;
            int amount = (int) Math.clamp(effect.amountPerRank() * active.rank(), 0, 64);
            if (SPELLBOOK.equals(slot)) { paidBooks = Math.min(2, paidBooks + amount); continue; }
            if (amount > 0) desired.put(slot, modifier("effect/" + active.id(), amount));
        }
        if (ModList.get().isLoaded("irons_spellbooks")) {
            int total = spellbookCapacity(acquired(player), paidBooks);
            if (total > 0) desired.put(SPELLBOOK, modifier("spellbook", total));
        }
        CurioAccess.reconcile(player, desired);
    }
    private static AttributeModifier modifier(String path, int amount) {
        return new AttributeModifier(ResourceLocation.fromNamespaceAndPath("tyr_progression", "curio_capacity/" + path),
            amount, AttributeModifier.Operation.ADD_VALUE);
    }
}
