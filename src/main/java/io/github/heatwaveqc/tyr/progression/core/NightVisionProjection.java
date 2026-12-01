package io.github.heatwaveqc.tyr.progression.core;

import java.lang.ref.WeakReference;

/** A persistent, connection-local, server-projected visual entitlement.
 * Identity/dimension changes fail closed; no elapsed-time expiration.
 * The client never authorizes gameplay through this state.
 */
public final class NightVisionProjection<T> {
    public static final String MUTATION_ID = "minecraft:night_vision";
    private WeakReference<T> owner = new WeakReference<>(null);
    private String dimension = "";
    private int amplifier = -1;

    public static int combine(boolean enabledSkill, int mutationAmplifier) {
        return Math.max(enabledSkill ? 0 : -1, mutationAmplifier);
    }

    public void accept(T player, String currentDimension, String incomingDimension, int value) {
        if (player == null || currentDimension == null || !currentDimension.equals(incomingDimension)
                || value < -1 || value > 9) {
            clear();
            return;
        }
        owner = new WeakReference<>(player);
        dimension = incomingDimension;
        amplifier = value;
    }

    public int amplifier(T player, String currentDimension, boolean eligible, boolean obscured) {
        return player != null && owner.get() == player && dimension.equals(currentDimension)
                && eligible && !obscured ? amplifier : -1;
    }

    public void clear() {
        owner = new WeakReference<>(null);
        dimension = "";
        amplifier = -1;
    }
}
