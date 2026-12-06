package io.github.heatwaveqc.tyr.progression.data;

import io.github.heatwaveqc.tyr.progression.model.Definition;
import java.util.HashSet;
import java.util.Set;

/** Generic data schema: no class or school names hardcoded into effect logic. */
public record MagicAffinityEffect(Set<String> favorable,Set<String> opposed,double favoredRate,double opposedRate,double neutralRate,String maximumGroup,boolean exactActionsOnly,
                                  Set<String> secondary,double secondaryRate){
    public MagicAffinityEffect(Set<String> favorable,Set<String> opposed,double favoredRate,double opposedRate,double neutralRate,String maximumGroup,boolean exactActionsOnly){
        this(favorable,opposed,favoredRate,opposedRate,neutralRate,maximumGroup,exactActionsOnly,Set.of(),0);
    }
    public MagicAffinityEffect(Set<String> favorable,Set<String> opposed,double favoredRate,double opposedRate,double neutralRate,String maximumGroup){
        this(favorable,opposed,favoredRate,opposedRate,neutralRate,maximumGroup,false);
    }
    /** Provider defaults remain available to legacy effects; an exact-only specialization
     * must receive independently classified native actions, never a provider fallback. */
    public io.github.heatwaveqc.tyr.progression.foundation.MagicAffinityMath.Match classify(Set<String> tags,Set<String> exactTags){
        var positive=new HashSet<>(favorable);
        positive.addAll(secondary);
        return io.github.heatwaveqc.tyr.progression.foundation.MagicAffinityMath.classify(exactActionsOnly?exactTags:tags,positive,opposed);
    }
    /** Strongest matching positive tier once; opposing overlap and unknown remain fail closed. */
    public double contribution(Set<String> tags,Set<String> exactTags){
        var effective=exactActionsOnly?exactTags:tags;
        var match=classify(tags,exactTags);
        if(match==io.github.heatwaveqc.tyr.progression.foundation.MagicAffinityMath.Match.FAVORABLE)
            return effective.stream().anyMatch(favorable::contains)?favoredRate:secondaryRate;
        return io.github.heatwaveqc.tyr.progression.foundation.MagicAffinityMath.contribution(match,favoredRate,opposedRate,neutralRate);
    }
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
        for(String key:p.keySet())if(!Set.of("favorable_tags","opposed_tags","opposed_per_rank","neutral_per_rank","secondary_tags","secondary_per_rank","maximum_group","exact_actions_only","passive","requires_milestone").contains(key))
            throw new IllegalArgumentException("Unknown affinity potency parameter "+key);
        var good=tags(p.get("favorable_tags"));
        String group=p.getOrDefault("maximum_group","");
        if(p.containsKey("maximum_group")&&!group.matches("[a-z0-9_.-]+:[a-z0-9_./-]+"))
            throw new IllegalArgumentException("Invalid affinity maximum group");
        var bad=group.isEmpty()||p.containsKey("opposed_tags")?tags(p.get("opposed_tags")):Set.<String>of();
        boolean hasSecondary=p.containsKey("secondary_tags");
        if(hasSecondary!=p.containsKey("secondary_per_rank"))
            throw new IllegalArgumentException("Secondary affinity requires tags and rate");
        var secondary=hasSecondary?tags(p.get("secondary_tags")):Set.<String>of();
        double secondaryRate=MechanicalSpec.number(p,"secondary_per_rank",0,0,1);
        if(good.stream().anyMatch(bad::contains)||secondary.stream().anyMatch(t->good.contains(t)||bad.contains(t)))
            throw new IllegalArgumentException("Affinity lists overlap");
        if(hasSecondary&&(secondaryRate<=0||secondaryRate>effect.amountPerRank()))
            throw new IllegalArgumentException("Secondary rate must be positive and no stronger than primary");
        double opposed=MechanicalSpec.number(p,"opposed_per_rank",0,-1,0);
        double neutral=MechanicalSpec.number(p,"neutral_per_rank",0,0,1);
        // Maximum groups select one positive favorable contribution. Signed and neutral
        // effects remain additive; grouping them would have ambiguous penalty semantics.
        if(!group.isEmpty()&&(!bad.isEmpty()||opposed!=0||neutral!=0||hasSecondary))
            throw new IllegalArgumentException("Maximum group requires favorable-only affinity");
        return new MagicAffinityEffect(good,bad,effect.amountPerRank(),opposed,neutral,group,MechanicalSpec.bool(p,"exact_actions_only",false),secondary,secondaryRate);
    }
}
