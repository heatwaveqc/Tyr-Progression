package io.github.heatwaveqc.tyr.progression.foundation;

import io.github.heatwaveqc.tyr.progression.model.Definition;
import java.util.Set;

/** Suppress only proven ordinary positive additive armor contributions. */
public final class IntrinsicDefensePolicy {
    public static final String TYPE="intrinsic_defense";
    private IntrinsicDefensePolicy(){}
    public static void validate(Definition.Effect effect){
        if(effect.amountPerRank()!=1||!effect.attribute().isEmpty()||!effect.selector().isEmpty()||
            !effect.weapon().isEmpty()||!effect.damageTag().isEmpty()||effect.emptyHand()||effect.unarmored()||
            !Set.of("passive","requires_milestone").containsAll(effect.params().keySet()))
            throw new IllegalArgumentException("Intrinsic defense requires a boolean passive entitlement");
    }
    public static double offset(double defaultAmount,double wornAmount,double appliedAmount,boolean exactAdditiveIdentity){
        return exactAdditiveIdentity&&Double.isFinite(defaultAmount)&&defaultAmount>0&&
            defaultAmount==wornAmount&&defaultAmount==appliedAmount?-defaultAmount:0;
    }
}
