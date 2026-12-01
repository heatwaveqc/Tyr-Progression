package io.github.heatwaveqc.tyr.progression.foundation;
/** Pure slot capacity calculation, independent of Minecraft and Curios class loading. */
public final class CurioCapacityMath {
    private CurioCapacityMath() {}
    public static int spellbookCapacity(boolean acquired, int paid) {
        return acquired ? 1 + Math.clamp(paid, 0, 2) : 0;
    }
}
