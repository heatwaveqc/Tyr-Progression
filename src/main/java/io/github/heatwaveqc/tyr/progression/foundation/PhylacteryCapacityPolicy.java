package io.github.heatwaveqc.tyr.progression.foundation;

/** Extend only positive native phylactery allowances, never the native rite/charge rules. */
public final class PhylacteryCapacityPolicy {
    private PhylacteryCapacityPolicy(){}
    public static int allowance(int nativeLimit,double additional,boolean eligible){
        if(!eligible||nativeLimit<=0||!Double.isFinite(additional)||additional<=0)return nativeLimit;
        int extra=(int)Math.floor(Math.min(5,additional));
        return (int)Math.min(Integer.MAX_VALUE,(long)nativeLimit+extra);
    }
    /** Exact binary family audited for placement, display and pendant removal. */
    public static boolean supported(String witchery,String forbidden){
        return ("0.5.39".equals(witchery)||"0.5.39+mc1.21.1".equals(witchery))
            &&("0.5.37".equals(forbidden)||"0.5.37+mc1.21.1".equals(forbidden));
    }
}
