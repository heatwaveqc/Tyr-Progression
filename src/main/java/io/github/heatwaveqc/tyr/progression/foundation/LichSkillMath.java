package io.github.heatwaveqc.tyr.progression.foundation;

/** Engineering ceilings, not authored skill ranks or power goals. */
public final class LichSkillMath {
    private LichSkillMath(){}
    private static double cap(double rate,double max){return !Double.isFinite(rate)?0:Math.max(0,Math.min(max,rate));}
    /** Ordinary +200% and separately gated Archlich +500%, multiplicative between tiers. */
    public static double soulRate(double ordinary,double ascendant,boolean archlich){
        return (1+cap(ordinary,2))*(1+(archlich?cap(ascendant,5):0))-1;
    }
    public static int capacity(int base,double rate){
        return scaleSoul(base,rate);
    }
    public static int gain(int nativeGain,double rate){
        return scaleSoul(nativeGain,rate);
    }
    private static int scaleSoul(int nativeValue,double rate){
        double bounded=cap(rate,17);
        if(nativeValue<=0||nativeValue>=Integer.MAX_VALUE/2||bounded==0)return nativeValue;
        return (int)Math.min(Integer.MAX_VALUE/2L,Math.floor(nativeValue*(1+bounded)));
    }
    /** Add a bounded flat limit without reducing zero/negative/large native caps. */
    public static int servantLimit(int nativeLimit,double extra){
        if(nativeLimit<=0||nativeLimit>=64||!Double.isFinite(extra)||extra<=0)return nativeLimit;
        return (int)Math.min(64,nativeLimit+Math.min(16,Math.floor(extra)));
    }
    private static final String GOETY_NECROMANCY="com.Polarice3.Goety.common.magic.spells.necromancy.";
    private static final java.util.Set<String> UNDEAD_SPELLS=java.util.Set.of(
        "ZombieSpell","SkeletonSpell","BlackguardSpell","VanguardSpell","ReaperSpell","WraithSpell","PhantomSpell","HauntedSkullSpell");
    /** Native SummonSpell predicates and limits, not every spell with a necromancy affinity. */
    public static boolean undeadSummonSpell(String className){
        return className!=null&&className.startsWith(GOETY_NECROMANCY)&&
            UNDEAD_SPELLS.contains(className.substring(GOETY_NECROMANCY.length()));
    }
    /** Extend only positive native lifetime at creation; zero/negative unlimited sentinels stay native. */
    public static long servantLifetime(long nativeTicks,double rate){
        double bounded=cap(rate,1);
        if(nativeTicks<=0||bounded==0)return nativeTicks;
        long extra=java.math.BigDecimal.valueOf(nativeTicks).multiply(java.math.BigDecimal.valueOf(bounded))
            .setScale(0,java.math.RoundingMode.FLOOR).longValueExact();
        return extra>Long.MAX_VALUE-nativeTicks?Long.MAX_VALUE:nativeTicks+extra;
    }
    public static int rebate(int paid,double rate){
        if(paid<=1)return 0;
        return (int)Math.min(paid-1,Math.floor(paid*cap(rate,.25)));
    }
    public static float damage(float amount,double attack,double protection){
        if(!Float.isFinite(amount)||amount<=0||amount>=Float.MAX_VALUE/2)return amount;
        return (float)Math.min(1_000_000,amount*(1+cap(attack,1))*(1-cap(protection,.5)));
    }
    public static boolean rescue(boolean alreadyCanceled,boolean canceled,boolean nativeRescue,boolean paid,float health){
        return !alreadyCanceled&&canceled&&nativeRescue&&paid&&Float.isFinite(health)&&health>0;
    }
}
