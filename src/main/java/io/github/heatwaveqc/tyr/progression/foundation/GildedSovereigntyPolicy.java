package io.github.heatwaveqc.tyr.progression.foundation;

import io.github.heatwaveqc.tyr.progression.model.Definition;

/** Bounds for condition-scoped sovereignty and Nether defense. */
public final class GildedSovereigntyPolicy {
    private GildedSovereigntyPolicy(){}
    public static void validate(Definition.Effect e){
        double n=e.amountPerRank();
        double max=switch(e.type()){
            case "gilded_sovereign_damage","ashen_healing"->4;
            default->1;
        };
        if(!Double.isFinite(n)||n<0||n>max||!e.selector().isEmpty()||!e.weapon().isEmpty()||
           !e.damageTag().isEmpty()||!e.attribute().isEmpty())
            throw new IllegalArgumentException("Invalid sovereignty effect");
    }
    /** Player attackers qualify when native PvP allows it, except every enrolled Gilded. */
    public static boolean royalTarget(boolean player,boolean gilded,boolean pvpAllowed,boolean hostileMob){
        return player?!gilded&&pvpAllowed:hostileMob;
    }
    /** A different or missing launch owner never qualifies. Live native/armor gates are checked by the caller. */
    public static double crossbowRocketBonus(float base,double rate,java.util.UUID launchOwner,java.util.UUID damageOwner){
        return launchOwner!=null&&launchOwner.equals(damageOwner)?bonus(base,rate):0;
    }
    public static double bonus(float base,double rate){
        return Float.isFinite(base)&&base>0&&Double.isFinite(rate)&&rate>0?base*Math.min(4,rate):0;
    }
    public static double factor(double rate){
        return Double.isFinite(rate)?1-Math.min(1,Math.max(0,rate)):1;
    }
    public static float healing(float base,double rate){
        return (float)Math.min(1000000,base+bonus(base,rate));
    }
}
