package io.github.heatwaveqc.tyr.progression.foundation;
import io.github.heatwaveqc.tyr.progression.model.Definition;
/** Independent bounded chance for each actual eligible native combat death. */
public final class ServantResurrectionPolicy {
    private ServantResurrectionPolicy(){}
    public static void validate(Definition.Effect effect){
        double rate=effect.amountPerRank();
        if(!Double.isFinite(rate)||rate<=0||rate>.5||!effect.attribute().isEmpty()||
            !effect.weapon().isEmpty()||!effect.damageTag().isEmpty()||effect.emptyHand()||effect.unarmored())
            throw new IllegalArgumentException("Invalid servant resurrection chance or unsupported filter");
    }
    public static boolean roll(double chance,double random){
        return Double.isFinite(chance)&&chance>0&&Double.isFinite(random)&&random>=0&&random<Math.min(.5,chance);
    }
}
