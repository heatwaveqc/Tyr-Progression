package io.github.heatwaveqc.tyr.progression.foundation;

/** Pure validation and evaluation helpers for contextual predicates. */
public final class ConditionSpec {
    private ConditionSpec(){}
    public static double threshold(double value,double min,double max){
        return io.github.heatwaveqc.tyr.library.condition.ConditionBounds.threshold(value,min,max);
    }
    public static String standingTarget(String target){
        if(target==null||!target.matches("#?[a-z0-9_.-]+:[a-z0-9_./-]+"))
            throw new IllegalArgumentException("Standing condition needs explicit block ID/tag");
        return target;
    }
    public static String movementState(String name){
        if(name==null||!java.util.Set.of("sneaking","sprinting","underwater","in_lava","burning","wet","submerged_lava","swimming","on_ground","sky_visible","empty_hand","empty_hands","curios_empty","unarmored").contains(name))
            throw new IllegalArgumentException("Unknown movement/environment state");
        return name;
    }
    public record TimeWindow(int start,int end){
        public TimeWindow{new io.github.heatwaveqc.tyr.library.condition.ConditionBounds.CyclicWindow(start,end,24000);}
        public boolean contains(long time){return new io.github.heatwaveqc.tyr.library.condition.ConditionBounds.CyclicWindow(start,end,24000).contains(time);}
    }
}
