package io.github.heatwaveqc.tyr.progression.core;

/** Shared incoming-damage multiplier arithmetic. Zero factor is immunity,
 * not a zero-valued hit; positive factors retain native damage processing. */
public final class DamageMultiplierPolicy {
    private DamageMultiplierPolicy() {}
    public static double factor(double reductionPerRank,int rank) {
        return Math.max(0,1.0-reductionPerRank*rank);
    }
    public static boolean immune(double multiplier) {
        return multiplier==0.0;
    }
}
