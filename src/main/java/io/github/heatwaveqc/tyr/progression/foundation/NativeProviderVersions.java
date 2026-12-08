package io.github.heatwaveqc.tyr.progression.foundation;

/** Exact compatibility groups for audited native behavior. No range matching. */
public final class NativeProviderVersions {
    private NativeProviderVersions(){}
    /** Exact native Goety releases: historical and TMM target. */
    public static boolean goety(String version){
        return "3.2.2".equals(version)||"3.2.3".equals(version);
    }
    /** Exact loader metadata of the audited Mahou Tsukai 1.21.1 binary. */
    public static boolean mahou(String version){
        return "1.21.1-v1.36.31".equals(version);
    }
    /** Exact native White arena providers; retain the original baseline. */
    public static boolean bumblezoneWhite(String version){
        return "7.17.3+1.21.1-neoforge".equals(version)||"7.20.2+1.21.1-neoforge".equals(version);
    }
    public static boolean neoActions(String version){
        return "1.1.54".equals(version)||"1.1.55".equals(version);
    }
    public static boolean neoBossAndWell(String version){
        return "1.1.53".equals(version)||neoActions(version);
    }
    public static boolean botania(String version){
        return "2.0.2".equals(version)||"3.0.1".equals(version);
    }
    /** Candidate native-version aliases are restricted to the audited MC release. */
    public static boolean witchery(String version){
        return exactMc1211(version,"0.5.39")||exactMc1211(version,"0.5.42");
    }
    public static boolean forbiddenMagic(String version){
        return exactMc1211(version,"0.5.37")||exactMc1211(version,"0.5.42");
    }
    public static boolean forbiddenPair(String witchery,String forbidden){
        return historicalForbiddenPair(witchery,forbidden)||recoveryForbiddenPair(witchery,forbidden);
    }
    // Each sensitive feature admits the independently reviewed native families.
    // Adding an ordinary provider family must not implicitly admit its death/charge hooks.
    public static boolean forbiddenInversion(String witchery,String forbidden){
        return historicalForbiddenPair(witchery,forbidden)||recoveryForbiddenPair(witchery,forbidden);
    }
    public static boolean forbiddenArchlich(String witchery,String forbidden){
        return historicalForbiddenPair(witchery,forbidden)||recoveryForbiddenPair(witchery,forbidden);
    }
    private static boolean historicalForbiddenPair(String witchery,String forbidden){
        return exactMc1211(witchery,"0.5.39")&&exactMc1211(forbidden,"0.5.37");
    }
    private static boolean recoveryForbiddenPair(String witchery,String forbidden){
        return exactMc1211(witchery,"0.5.42")&&exactMc1211(forbidden,"0.5.42");
    }
    public static boolean forbiddenPair(java.util.function.Function<String,String> versions){
        return forbiddenPair(versions.apply("witchery"),versions.apply("witchery_forbidden_magic"));
    }
    private static boolean exactMc1211(String value,String release){
        return release.equals(value)||(release+"+mc1.21.1").equals(value);
    }
    /** Exact GeckoLib releases; reflective client seams checked in native ABI audit. */
    public static boolean dracolichGeckoLib(String version){
        return "4.9.3".equals(version)||"4.9.6".equals(version);
    }
    public static boolean dragon(String version){
        return "2.0.74".equals(version)||"2.0.76".equals(version);
    }
    /** Server-side potency only. Addon client rendering is separately validated. */
    public static boolean arsAffinity(String version,String namespace,String elemental){
        if("ars_elemental".equals(namespace))
            return ("5.13.5".equals(version)||"5.14.0".equals(version))&&"0.7.11.3".equals(elemental);
        return "5.13.5".equals(version)||("5.14.0".equals(version)&&"ars_nouveau".equals(namespace));
    }
    /** Exact retained addon; native completion selectors and bounded linkage reviewed. */
    public static boolean extraBotaniaActions(String botania,String extra){
        return botania(botania)&&"1.0.4".equals(extra);
    }
}
