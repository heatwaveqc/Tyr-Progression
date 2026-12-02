package io.github.heatwaveqc.tyr.progression.foundation;

import java.util.Set;

/** Exact trusted completion receipt, not an XP amount or client assertion. */
public final class RewardReceiptCondition {
    private RewardReceiptCondition(){}
    public static String key(String system,String source,String completion){
        if(system==null||source==null||completion==null||
            !system.matches("[a-z0-9_.-]+:[a-z0-9_./-]+")||
            !source.matches("[a-z0-9_.-]+:[a-z0-9_./-]+")||
            completion.isBlank()||completion.length()>256||completion.contains("|"))
            throw new IllegalArgumentException("Invalid reward receipt predicate");
        return system+"|"+source+"|"+completion;
    }
    public static boolean earned(Set<String> receipts,String key){return receipts.contains(key);}
}
