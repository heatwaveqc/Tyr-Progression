package io.github.heatwaveqc.tyr.progression.runtime;

import io.github.heatwaveqc.tyr.progression.core.NightVisionProjection;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.effect.MobEffects;

/** Common-side-safe mirror, written only by the clientbound vision packet.
 * Both the native query bridge and rendering use this exact same predicate.
 */
public final class ClientNightVision {
    private ClientNightVision() {}
    private static final NightVisionProjection<LivingEntity> STATE = new NightVisionProjection<>();

    public static void accept(LivingEntity player, String dimension, int amplifier) {
        if (player == null || !player.level().isClientSide()) { clear(); return; }
        STATE.accept(player, player.level().dimension().location().toString(), dimension, amplifier);
    }

    public static int amplifier(LivingEntity entity) {
        if (!(entity instanceof Player player) || !entity.level().isClientSide()) return -1;
        boolean eligible = player.isAlive() && !player.isSpectator() && !player.isCreative();
        String dimension = player.level().dimension().location().toString();
        // Check ownership before querying optical debuffs; unrelated entities never gain this state.
        if (STATE.amplifier(player, dimension, eligible, false) < 0) return -1;
        boolean obscured = player.hasEffect(MobEffects.BLINDNESS) || player.hasEffect(MobEffects.DARKNESS);
        return STATE.amplifier(player, dimension, eligible, obscured);
    }

    public static void clear() { STATE.clear(); }
}
