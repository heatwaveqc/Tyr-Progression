package io.github.heatwaveqc.tyr.progression.foundation;

import io.github.heatwaveqc.tyr.progression.model.Definition;

/** Bounded barter arithmetic and one common-reward attempt per accepted payment batch. */
public final class PiglinBarterPolicy {
    private PiglinBarterPolicy(){}
    public static void validate(Definition.Effect e){
        double rate=e.amountPerRank();
        if(!Double.isFinite(rate)||rate<0||rate>1)throw new IllegalArgumentException("Invalid Piglin effect rate");
        if(!e.attribute().isEmpty()||!e.weapon().isEmpty()||!e.damageTag().isEmpty())
            throw new IllegalArgumentException("Unexpected Piglin selector");
        if(e.type().equals("piglin_barter_common_bonus")){
            if(!e.selector().matches("#[a-z0-9_.-]+:[a-z0-9_./-]+"))throw new IllegalArgumentException("Common rewards require explicit item tag");
        }else if(!e.selector().isEmpty())throw new IllegalArgumentException("Unexpected Piglin target");
    }
    public static long shortened(long original,double rate){
        if(original<=1||original==Long.MAX_VALUE||!Double.isFinite(rate)||rate<=0)return original;
        return Math.max(1,Math.round(original*(1-Math.min(.95,rate))));
    }
    public static boolean accepted(int paid,int held,boolean sameStack,boolean admiring){
        return paid>0&&paid==held&&sameStack&&admiring;
    }
    /** Extra full native rolls, stopped by first failure or bounded budget. */
    public static int exploding(double chance,int remaining,java.util.function.DoubleSupplier random){
        if(!Double.isFinite(chance)||chance<=0||remaining<=0)return 0;
        int count=0,limit=Math.min(64,remaining);
        while(count<limit){
            double sample=random.getAsDouble();
            if(!Double.isFinite(sample)||sample<0||sample>=Math.min(.5,chance))break;
            count++;
        }
        return count;
    }
    public static final class RewardAttempt {
        private boolean attempted;
        /** First eligible common response consumes the attempt, even on failure. */
        public boolean claim(boolean eligible,double chance,double sample){
            if(attempted||!eligible||!Double.isFinite(chance)||chance<=0||!Double.isFinite(sample)||sample<0||sample>=1)return false;
            attempted=true;
            return sample<Math.min(1,chance);
        }
        public boolean attempted(){return attempted;}
    }
}
