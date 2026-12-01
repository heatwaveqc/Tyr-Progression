package io.github.heatwaveqc.tyr.progression.foundation;

/** Presentation only: cancel exactly the native wallet layer until first Stone. */
public final class ProjecteWalletHudPolicy {
    private ProjecteWalletHudPolicy() {}
    public static boolean hide(String namespace, String path, boolean stoneUnlocked) {
        return !stoneUnlocked && "projectexpansion".equals(namespace) && "emc_display".equals(path);
    }
}
