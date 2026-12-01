package io.github.heatwaveqc.tyr.progression.foundation;

/** Namespace boundary for the persistent skill-health modifier family. */
public final class HealthModifierPolicy {
    private HealthModifierPolicy() {}
    private static final String PREFIX = "skill_health/";

    public static String path(String activeId) {
        return PREFIX + activeId;
    }

    public static boolean owns(String namespace,String path) {
        return "tyr_progression".equals(namespace) && path.startsWith(PREFIX);
    }

    /** Absolute HP, never a free refill or a proportional heal. */
    public static float clamp(float before,float max) {
        return Math.max(0,Math.min(before,max));
    }
}
