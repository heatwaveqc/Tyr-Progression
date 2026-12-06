package io.github.heatwaveqc.tyr.progression.mxp.hooks;

import net.neoforged.fml.ModList;

/** Only complete audited historical and target provider tuples are admitted. */
public final class AnsProviderCompatibility {
    private AnsProviderCompatibility() {}
    public static boolean targetGroup(String ans, String ars, String iron, String library) {
        return "3.4.3".equals(ans) && "5.14.0".equals(ars)
            && "1.21.1-3.16.4".equals(iron) && "1.21.1-2.4.0".equals(library);
    }
    public static boolean supportedGroup(String ans,String ars,String iron,String library){
        return ("3.3.5".equals(ans)&&"5.13.5".equals(ars)
            &&"1.21.1-3.16.3".equals(iron)&&"1.21.1-2.3.0".equals(library))
            ||targetGroup(ans,ars,iron,library);
    }
    private static String version(String mod) {
        return ModList.get().getModContainerById(mod)
            .map(c -> c.getModInfo().getVersion().toString()).orElse("");
    }
    public static boolean supportedGroupInstalled() {
        return supportedGroup(version("ars_n_spells"), version("ars_nouveau"),
            version("irons_spellbooks"), version("irons_lib"));
    }
}
