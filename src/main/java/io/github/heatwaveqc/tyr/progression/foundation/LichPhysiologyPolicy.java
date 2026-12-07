package io.github.heatwaveqc.tyr.progression.foundation;

/** Narrow fallback for the audited Forbidden Magic provider pair. */
public final class LichPhysiologyPolicy {
    private LichPhysiologyPolicy() {}

    public static boolean supportsInversion(String witchery, String forbidden) {
        return NativeProviderVersions.forbiddenInversion(witchery, forbidden);
    }

    public static boolean inverted(boolean nativeInverted, boolean supported, boolean forbiddenLich) {
        return nativeInverted || (supported && forbiddenLich);
    }
}
