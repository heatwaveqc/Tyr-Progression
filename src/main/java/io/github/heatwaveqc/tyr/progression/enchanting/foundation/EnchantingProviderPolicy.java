package io.github.heatwaveqc.tyr.progression.enchanting.foundation;

import java.util.function.Function;

/** Product-owned, exact reviewed provider compatibility. No loader or game linkage. */
public final class EnchantingProviderPolicy {
    private EnchantingProviderPolicy() {}
    public static boolean enchanting(Function<String,String> version) {
        return "21.0.2".equals(version.apply("improvableskills"))
            && "8.9.0".equals(version.apply("apotheosis"))
            && "1.6.4".equals(version.apply("apothic_enchanting"));
    }
    public static boolean anvil(Function<String,String> version) {
        return enchanting(version) && "1.227.0".equals(version.apply("occultism"));
    }
    public static boolean eidolon(Function<String,String> version) {
        return enchanting(version) && "0.5.0.8".equals(version.apply("eidolon_repraised"));
    }
}
