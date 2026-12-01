package io.github.heatwaveqc.tyr.progression.runtime.curios;

import io.github.heatwaveqc.tyr.progression.foundation.CuriousScrollPolicy;
import io.github.heatwaveqc.tyr.progression.foundation.CuriousScrollPurchase;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.Map;
import java.util.function.Supplier;

/** Registered variants bind a canonical slot and current server policy. No
 * player-provided NBT slot id, client grant, command or arbitrary cap.
 * Registration and offer data are a separate step after the slot census/pricing.
 */
public final class CuriousScrollItem extends Item {
    private final String canonicalSlot;
    private final Supplier<Map<String, CuriousScrollPolicy.Rule>> policy;

    public CuriousScrollItem(Properties properties, String canonicalSlot,
                              Supplier<Map<String, CuriousScrollPolicy.Rule>> policy) {
        super(properties);
        if (!CuriousScrollPolicy.validId(canonicalSlot))
            throw new IllegalArgumentException("Invalid Curious Scroll slot");
        this.canonicalSlot = canonicalSlot;
        this.policy = java.util.Objects.requireNonNull(policy);
    }

    @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (stack.isEmpty() || stack.getItem() != this) return InteractionResultHolder.fail(stack);
        if (level.isClientSide()) return InteractionResultHolder.sidedSuccess(stack, true);
        if (!(player instanceof ServerPlayer serverPlayer)) return InteractionResultHolder.fail(stack);
        var result = PurchasedCurioCapacity.grant(serverPlayer, policy.get(), canonicalSlot);
        if (result != CuriousScrollPurchase.Result.GRANTED) {
            serverPlayer.displayClientMessage(Component.translatable(
                "message.tyr_progression.curious_scroll." + result.name().toLowerCase(java.util.Locale.ROOT)), true);
            return InteractionResultHolder.fail(stack);
        }
        // Only the authoritative, verified grant consumes this actual stack.
        stack.shrink(1);
        serverPlayer.displayClientMessage(Component.translatable(
            "message.tyr_progression.curious_scroll.granted"), true);
        return InteractionResultHolder.consume(stack);
    }
}
