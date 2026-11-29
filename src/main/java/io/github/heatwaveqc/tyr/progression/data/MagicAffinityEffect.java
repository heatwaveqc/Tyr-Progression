package io.github.heatwaveqc.tyr.progression.data;

import io.github.heatwaveqc.tyr.progression.model.Definition;
import java.util.HashSet;
import java.util.Set;

/** Generic data schema: no class or school names hardcoded into effect logic. */
public record MagicAffinityEffect(Set<String> favorable,Set<String> opposed,double favoredRate,double opposedRate,double neutralRate){
    private static Set<String> tags(String raw){
        var result=new HashSet<String>();
        if(raw==null||raw.isBlank())throw new IllegalArgumentException("Missing affinity tags");
        for(String id:raw.split(",",-1)){
            if(!id.matches("[a-z0-9_.-]+:magic/[a-z0-9_./-]+")||!result.add(id)||result.size()>32)
                throw new IllegalArgumentException("Invalid/duplicate magic affinity "+id);
        }
        return Set.copyOf(result);
    }
    public static MagicAffinityEffect read(Definition.Effect effect){
        if(!effect.selector().matches("[a-z0-9_.-]+:[a-z0-9_./-]+")||
            !effect.attribute().isEmpty()||!effect.weapon().isEmpty()||!effect.damageTag().isEmpty()||
            effect.amountPerRank()<0||effect.amountPerRank()>1||!Double.isFinite(effect.amountPerRank()))
            throw new IllegalArgumentException("Invalid affinity potency effect");
        var p=effect.params();
        for(String key:p.keySet())if(!Set.of("favorable_tags","opposed_tags","opposed_per_rank","neutral_per_rank","passive","requires_milestone").contains(key))
            throw new IllegalArgumentException("Unknown affinity potency parameter "+key);
        var good=tags(p.get("favorable_tags"));var bad=tags(p.get("opposed_tags"));
        if(good.stream().anyMatch(bad::contains))throw new IllegalArgumentException("Affinity lists overlap");
        double opposed=MechanicalSpec.number(p,"opposed_per_rank",0,-1,0);
        double neutral=MechanicalSpec.number(p,"neutral_per_rank",0,0,1);
        return new MagicAffinityEffect(good,bad,effect.amountPerRank(),opposed,neutral);
    }
}
