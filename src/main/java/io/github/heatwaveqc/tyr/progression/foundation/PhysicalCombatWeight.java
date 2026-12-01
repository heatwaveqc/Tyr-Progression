package io.github.heatwaveqc.tyr.progression.foundation;

import java.math.BigDecimal;

/** Conservative transient evidence for weighting an existing kill award.
 * Does not govern ordinary kill eligibility or the strict fist challenge.
 * Observe full-health through death, same owner, direct physical hits only.
 * Lowest observed gear bonus wins. */
public record PhysicalCombatWeight(String actor,BigDecimal multiplier,boolean valid) {
    private static final PhysicalCombatWeight INVALID=new PhysicalCombatWeight("",BigDecimal.ONE,false);
    public static PhysicalCombatWeight invalid(){return INVALID;}
    public static PhysicalCombatWeight hit(PhysicalCombatWeight previous,boolean fullHealth,
                                            String actor,BigDecimal multiplier){
        if(actor==null||actor.isEmpty()||multiplier==null
                ||multiplier.compareTo(BigDecimal.ONE)<0||multiplier.compareTo(BigDecimal.valueOf(3))>0)
            return INVALID;
        if(previous==null)return fullHealth?new PhysicalCombatWeight(actor,multiplier,true):INVALID;
        if(!previous.valid()||!previous.actor().equals(actor))return INVALID;
        return new PhysicalCombatWeight(actor,previous.multiplier().min(multiplier),true);
    }
    public BigDecimal rewardMultiplier(String creditedActor){
        return valid&&actor.equals(creditedActor)?multiplier:BigDecimal.ONE;
    }
}
