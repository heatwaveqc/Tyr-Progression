package io.github.heatwaveqc.tyr.progression.mxp.core;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.ArrayList;

/** Pure final-paying-unit policy for the immutable native quote. No debit or player mutation. */
public final class AnsThriftMath {
    public static final String MARKER="tmm_thrift";
    private AnsThriftMath(){}

    public static double factor(double fraction){
        if(!Double.isFinite(fraction)||fraction<=0)return 1;
        return BigDecimal.ONE.subtract(BigDecimal.valueOf(Math.min(.95,fraction))).doubleValue();
    }

    /** ANS only owns the two native spell systems. Until matched admission and debit
     * are proven, unmanaged native Ars under ANS remains undiscounted as before. */
    public static boolean nativeQuoteHeld(String source,boolean ansLoaded){
        return ansLoaded&&("ars_nouveau:spell".equals(source)||"irons_spellbooks:spell".equals(source));
    }

    public record Leg(String unit,double amount){}
    /** Require matching positive typed legs (including split payments); zero legs may be omitted.
     * Native floating-point resource writes permit a small numerical tolerance, never a different payer. */
    public static double settledMana(List<Leg> quote,List<Leg> paid){
        var expected=totals(quote);
        var actual=totals(paid);
        if(expected==null||actual==null||!expected.keySet().equals(actual.keySet()))return 0;
        double total=0;
        for(var entry:expected.entrySet()){
            double amount=actual.get(entry.getKey());
            if(Math.abs(amount-entry.getValue())>Math.max(1e-6,Math.ulp((float)entry.getValue().doubleValue())*2.0))return 0;
            total+=amount;
        }
        return Double.isFinite(total)?total:0;
    }
    private static java.util.Map<String,Double> totals(List<Leg> legs){
        if(legs==null)return null;
        var totals=new java.util.HashMap<String,Double>();
        for(var leg:legs){
            if(leg==null||!Double.isFinite(leg.amount())||leg.amount()<0||leg.amount()>Integer.MAX_VALUE)return null;
            if(leg.amount()==0)continue;
            if(!mana(leg.unit()))return null;
            double sum=totals.merge(leg.unit(),leg.amount(),Double::sum);
            if(!Double.isFinite(sum)||sum>Integer.MAX_VALUE)return null;
        }
        return totals;
    }
    public static boolean validFactor(double f){return Double.isFinite(f)&&f>=.05&&f<=1;}
    public static boolean mana(String unit){return "ARS_MANA".equals(unit)||"IRONS_MANA".equals(unit);}

    /**
     * Empty, malformed, non-mana or already non-integral native legs are not transformed.
     * A zero stays zero. Every formerly positive rounded leg stays >=1 and <= its native cost.
     */
    public static List<Leg> discount(List<Leg> legs,double factor){
        if(legs==null||legs.isEmpty()||!validFactor(factor))return null;
        var out=new ArrayList<Leg>(legs.size());
        for(var leg:legs){
            if(leg==null||!mana(leg.unit())||!Double.isFinite(leg.amount())||
                leg.amount()<0||leg.amount()>Integer.MAX_VALUE||leg.amount()!=Math.rint(leg.amount()))return null;
            double amount=leg.amount();
            if(amount>0&&factor<1){
                // Decimal product avoids ceil(20 * (1 - .95)) becoming 2 through floating error.
                amount=Math.max(1,BigDecimal.valueOf(amount).multiply(BigDecimal.valueOf(factor))
                    .setScale(0,RoundingMode.CEILING).doubleValue());
                amount=Math.min(leg.amount(),amount);
            }
            out.add(new Leg(leg.unit(),amount));
        }
        return List.copyOf(out);
    }
}
