package io.github.heatwaveqc.tyr.progression.data;

import io.github.heatwaveqc.tyr.progression.model.Definition;
import java.util.HashSet;
import java.util.Set;

/** Optional exact-action affinity eligibility for cost and timing, never provider defaults. */
public final class MagicActionFilter {
    private MagicActionFilter(){}
    private static final String REQUIRED="required_affinities",EXCLUDED="excluded_affinities";
    private static final Set<String> TYPES=Set.of("magic_cost_discount","magic_cast_time_reduction","magic_cooldown_reduction");
    private static Set<String> tags(String text){
        if(text==null||text.isBlank())throw new IllegalArgumentException("Missing affinity filter");
        var result=new HashSet<String>();
        for(String id:text.split(",",-1)){
            if(!id.matches("[a-z0-9_.-]+:magic/[a-z0-9_./-]+")||!result.add(id)||result.size()>32)
                throw new IllegalArgumentException("Invalid/duplicate affinity filter "+id);
        }
        return Set.copyOf(result);
    }
    public static void validate(Definition.Effect e){
        var p=e.params();
        if(!p.containsKey(REQUIRED)&&!p.containsKey(EXCLUDED))return;
        if(!TYPES.contains(e.type())||!p.containsKey(REQUIRED))
            throw new IllegalArgumentException("Affinity filter requires explicit positive cost/timing affinities");
        var required=tags(p.get(REQUIRED));
        if(p.containsKey(EXCLUDED)&&tags(p.get(EXCLUDED)).stream().anyMatch(required::contains))
            throw new IllegalArgumentException("Affinity filter lists overlap");
    }
    public static boolean matches(Definition.Effect e,Set<String> exactTags){
        var p=e.params();
        if(!p.containsKey(REQUIRED)&&!p.containsKey(EXCLUDED))return true;
        if(!TYPES.contains(e.type())||!p.containsKey(REQUIRED)||exactTags.isEmpty())return false;
        var required=tags(p.get(REQUIRED));
        return exactTags.stream().anyMatch(required::contains)&&
            (!p.containsKey(EXCLUDED)||exactTags.stream().noneMatch(tags(p.get(EXCLUDED))::contains));
    }
}
