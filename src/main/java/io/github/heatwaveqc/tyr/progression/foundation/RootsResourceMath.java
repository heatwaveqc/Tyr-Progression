package io.github.heatwaveqc.tyr.progression.foundation;

/** Only claim the pinned native 40-Terra maximum or our own last write.
 * No multiplying a boosted cap, minting mana on purchase, or overriding foreign caps. */
public final class RootsResourceMath {
    private RootsResourceMath(){}
    public static final float NATIVE_MAX=40;
    public static final double LIMIT=2;
    public record Plan(float maximum,float current,boolean owned){}
    public static Plan regen(float max,float current,float nativeTarget,float lastOwned,
                             double capacityRate,double recoveryRate){
        if(!Float.isFinite(max)||!Float.isFinite(current)||!Float.isFinite(nativeTarget)||
           max<=0||current<0||current>max||nativeTarget<current||
           (max!=NATIVE_MAX&&max!=lastOwned))return null;
        float effective=(float)MagicSkillMath.increase(NATIVE_MAX,capacityRate,LIMIT);
        double gain=MagicSkillMath.increase((double)nativeTarget-current,recoveryRate,LIMIT);
        float next=(float)Math.min(effective,current+gain);
        return new Plan(effective,next,effective!=NATIVE_MAX);
    }
}
