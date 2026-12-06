package io.github.heatwaveqc.tyr.progression.foundation;

/** Bounds for the opt-in Grave Magi native projectile adapter. */
public final class GraveMagiPolicy {
    public static final int COOLDOWN = 100;
    public static final int MAX_FLIGHT = 100;
    public static final double RANGE_SQUARED = 16 * 16;
    public enum Spell { SOUL_BOLT, ICE_SPIKE }
    private GraveMagiPolicy() {}
    public static boolean ready(long now, long next) {
        return now >= 0 && (next <= now || next - now > COOLDOWN);
    }
    public static long deadline(long now) {
        return now >= Long.MAX_VALUE - COOLDOWN ? Long.MAX_VALUE : now + COOLDOWN;
    }
    public static boolean inRange(double squared) {
        return Double.isFinite(squared) && squared > 0 && squared <= RANGE_SQUARED;
    }
    public static Spell spell(boolean ice) {
        return ice ? Spell.ICE_SPIKE : Spell.SOUL_BOLT;
    }
    public static boolean active(double rate) {
        return Double.isFinite(rate) && rate > 0;
    }
    public static float damage(float nativeAmount, double rate) {
        if (!Float.isFinite(nativeAmount) || nativeAmount <= 0 || !active(rate)) return nativeAmount;
        return (float)Math.min(Float.MAX_VALUE, nativeAmount * (1 + Math.min(1, rate)));
    }
}
