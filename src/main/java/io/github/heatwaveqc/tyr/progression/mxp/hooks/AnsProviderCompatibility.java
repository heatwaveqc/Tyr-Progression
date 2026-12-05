package io.github.heatwaveqc.tyr.progression.mxp.hooks;

import net.neoforged.fml.ModList;

/** Candidate group is an exact tuple, not independent allowed version ranges.
 * Historical behavior remains separate; the candidate requires all four reviewed inputs.
 */
public final class AnsProviderCompatibility {
    private AnsProviderCompatibility() {}
    public static boolean targetGroup(String ans, String ars, String iron, String library) {
        return "3.4.3".equals(ans) && "5.14.0".equals(ars)
            && "1.21.1-3.16.4".equals(iron) && "1.21.1-2.4.0".equals(library);
    }
    private static String version(String mod) {
        return ModList.get().getModContainerById(mod)
            .map(c -> c.getModInfo().getVersion().toString()).orElse("");
    }
    public static boolean targetGroupInstalled() {
        return targetGroup(version("ars_n_spells"), version("ars_nouveau"),
            version("irons_spellbooks"), version("irons_lib"));
    }
}
