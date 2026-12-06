package io.github.heatwaveqc.tyr.progression.foundation;
import io.github.heatwaveqc.tyr.progression.model.Definition;
import java.util.Set;
/** Bounded native servant loot-level policy; no additional drops or rolls. */
public final class UndeadDominionPolicy {
    private UndeadDominionPolicy(){}
    public static void validateLooting(Definition.Effect e){
        double rank=e.amountPerRank();
        if(!Double.isFinite(rank)||rank<1||rank>5||rank!=Math.floor(rank)||
            !e.attribute().isEmpty()||!e.weapon().isEmpty()||!e.damageTag().isEmpty()||
            e.emptyHand()||e.unarmored()||!Set.of("passive","requires_milestone").containsAll(e.params().keySet()))
            throw new IllegalArgumentException("Servant Looting requires positive integer per rank and servant selector");
    }
    public static int looting(double bonus){
        return Double.isFinite(bonus)&&bonus>0?(int)Math.min(5,Math.floor(bonus)):0;
    }
    public static int addLooting(int nativeLevel,int bonus){
        int capped=looting(bonus);
        return capped==0?nativeLevel:(int)Math.min(Integer.MAX_VALUE,(long)nativeLevel+capped);
    }
}
