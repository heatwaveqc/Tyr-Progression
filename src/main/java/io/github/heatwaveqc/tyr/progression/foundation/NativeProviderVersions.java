package io.github.heatwaveqc.tyr.progression.foundation;

/** Exact compatibility groups for audited native behavior. No range matching. */
public final class NativeProviderVersions {
    private NativeProviderVersions(){}
    public static boolean neoActions(String version){
        return "1.1.54".equals(version)||"1.1.55".equals(version);
    }
    public static boolean neoBossAndWell(String version){
        return "1.1.53".equals(version)||neoActions(version);
    }
    public static boolean botania(String version){
        return "2.0.2".equals(version)||"3.0.1".equals(version);
    }
    // Addon reverse linkage has not been accepted for Botania 3.0.1.
    public static boolean extraBotaniaActions(String botania,String extra){
        return "2.0.2".equals(botania)&&"1.0.4".equals(extra);
    }
}
