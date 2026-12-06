package io.github.heatwaveqc.tyr.progression.foundation;

/** Narrow fallback for the audited Forbidden Magic provider pair. */
public final class LichPhysiologyPolicy {
    private LichPhysiologyPolicy() {}

    public static boolean supportsInversion(String witchery, String forbidden) {
        return exact(witchery, "0.5.39") && exact(forbidden, "0.5.37");
    }

    private static boolean exact(String actual, String release) {
        return release.equals(actual) || (release + "+mc1.21.1").equals(actual);
    }

    public static boolean inverted(boolean nativeInverted, boolean supported, boolean forbiddenLich) {
        return nativeInverted || (supported && forbiddenLich);
    }
}
