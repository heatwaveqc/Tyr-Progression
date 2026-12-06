package io.github.heatwaveqc.tyr.progression.foundation;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Shared dimensionless contributions. Native adapters own units, admission and lifecycle. */
public final class MagicSkillMath {
    private MagicSkillMath(){}
    /** Opt-in engineering headroom for verified personal capacity adapters:
     * +1000% specialist plus two +100% compatible tracks. Not a skill grant,
     * not a recovery/discount/potency ceiling, and not a native provider override. */
    public static final double LARGE_PERSONAL_CAPACITY_LIMIT=12;
    /** Positive recovery headroom for Lich +200%, Archlich +500% and two +100% tracks.
     * Engineering bound only, not a rank grant or a change to native pulse frequency. */
    public static final double LARGE_PERSONAL_RECOVERY_LIMIT=9;

    /** Preserve the native integer baseline and headroom for provider additions.
     * Never wrap, shrink an already-large native baseline, or convert a drain. */
    public static int boundedPositiveInt(int original,double adjusted,int ceiling){
        if(original<=0||ceiling<=0||!Double.isFinite(adjusted)||adjusted<=original)return original;
        return (int)Math.min(Math.max(original,ceiling),Math.floor(adjusted+1e-9));
    }
    public static double cap(double contribution,double limit){
        if(!Double.isFinite(contribution)||!Double.isFinite(limit)||limit<0)return 0;
        return Math.max(0,Math.min(contribution,limit));
    }
    /** Positive recovery/capacity/effect only; never turn a drain into a bonus. */
    public static double increase(double nativeValue,double contribution,double limit){
        if(!Double.isFinite(nativeValue)||nativeValue<=0)return nativeValue;
        double value=nativeValue*(1+cap(contribution,limit));
        return Double.isFinite(value)?value:nativeValue;
    }
    /** Positive quoted cost or active timer never becomes zero; zero/free remains zero/free.
     * Unit (ticks, milliseconds, resource units) belongs to the verified caller. */
    public static long reduce(long nativeValue,double contribution,double limit){
        if(nativeValue<=0)return nativeValue;
        double rate=cap(contribution,Math.min(1,limit));
        if(rate==0)return nativeValue;
        return Math.max(1,BigDecimal.valueOf(nativeValue)
            .multiply(BigDecimal.ONE.subtract(BigDecimal.valueOf(rate)))
            .setScale(0,RoundingMode.CEILING).longValueExact());
    }
    /** Goety 3.2.3 applies float armor discount again after its wand quote.
     * Find the lowest reduced quote that still yields a positive native integer debit. */
    public static int goetySettlementQuote(int nominal,double rate,float nativeMultiplier){
        if(nominal<=0||!Float.isFinite(nativeMultiplier)||nativeMultiplier<=0
            ||(int)(nominal*nativeMultiplier)<=0)return nominal;
        int reduced=(int)reduce(nominal,rate,.95);
        if((int)(reduced*nativeMultiplier)>0)return reduced;
        int low=reduced,high=nominal;
        while(low<high){
            int mid=low+(high-low)/2;
            if((int)(mid*nativeMultiplier)>0)high=mid;else low=mid+1;
        }
        return low;
    }
}
