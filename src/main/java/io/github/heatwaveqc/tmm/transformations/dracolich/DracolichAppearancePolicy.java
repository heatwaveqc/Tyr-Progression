package io.github.heatwaveqc.tmm.transformations.dracolich;

/** Cosmetic eligibility only. Native species, body, growth and ownership remain untouched. */
public final class DracolichAppearancePolicy {
    private static final String MODEL = "dragonsurvival:dragon_model";
    private DracolichAppearancePolicy() { }

    public static boolean eligible(boolean dragon, boolean goety, boolean forbidden,
                                   boolean verified, String species, String body, String model) {
        return verified && dragon && (goety ^ forbidden) && supports(species, body, model);
    }

    public static boolean supports(String species, String body, String model) {
        boolean supportedSpecies = "dragonsurvival:cave_dragon".equals(species)
                || "dragonsurvival:sea_dragon".equals(species)
                || "dragonsurvival:forest_dragon".equals(species);
        boolean supportedBody = "dragonsurvival:center".equals(body)
                || "dragonsurvival:east".equals(body)
                || "dragonsurvival:north".equals(body)
                || "dragonsurvival:south".equals(body)
                || "dragonsurvival:west".equals(body);
        return supportedSpecies && supportedBody && MODEL.equals(model);
    }
}
