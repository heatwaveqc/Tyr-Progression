/*
 * Adapted from HaooooZhang/Epiphany, revision 1cbffb31ef4474fec73d66f1a888b4db27c4a71d.
 * content/condition/logic/AndCondition.java
 * content/condition/logic/OrCondition.java
 * content/condition/logic/NotCondition.java
 * Original license: MIT; see third_party_licenses/Epiphany.txt in source and JAR.
 * Modifications: Too Much Magic contributors, 2026.
 */
package io.github.heatwaveqc.tyr.progression.foundation;

import java.util.List;
import java.util.Objects;

/** Compatibility facade; canonical condition algebra lives in Tyr Library. */
@FunctionalInterface
public interface Condition<C> {
    enum Result { PASS, FAIL, UNAVAILABLE }
    Result evaluate(C context);

    default boolean test(C context){return evaluate(context)==Result.PASS;}
    default io.github.heatwaveqc.tyr.library.condition.Condition<C> shared(){
        return context->io.github.heatwaveqc.tyr.library.condition.Condition.Result.valueOf(evaluate(context).name());
    }
    static <C> Condition<C> fromShared(io.github.heatwaveqc.tyr.library.condition.Condition<C> condition){
        Objects.requireNonNull(condition);
        return context->Result.valueOf(condition.evaluate(context).name());
    }
    static <C> Condition<C> and(List<Condition<C>> children){
        return fromShared(io.github.heatwaveqc.tyr.library.condition.Condition.and(List.copyOf(children).stream().map(Condition::shared).toList()));
    }
    static <C> Condition<C> or(List<Condition<C>> children){
        return fromShared(io.github.heatwaveqc.tyr.library.condition.Condition.or(List.copyOf(children).stream().map(Condition::shared).toList()));
    }
    static <C> Condition<C> not(Condition<C> child){
        return fromShared(io.github.heatwaveqc.tyr.library.condition.Condition.not(Objects.requireNonNull(child).shared()));
    }
}
