package io.github.heatwaveqc.tyr.progression.foundation;

import io.github.heatwaveqc.tyr.progression.model.Definition;
import java.util.Set;

/** Boolean entitlement at a provider's existing repair predicate. */
public final class EquippedManaRepairPolicy {
    public static final String TYPE="equipped_mana_repair";
    private EquippedManaRepairPolicy(){}
    public static void validate(Definition.Effect effect){
        if(effect.amountPerRank()!=1 || !effect.attribute().isEmpty() ||
            !effect.weapon().isEmpty() || !effect.damageTag().isEmpty() ||
            !(effect.selector().equals("*") || effect.selector().matches("#?[a-z0-9_.-]+:[a-z0-9_./-]+")) ||
            !Set.of("passive","requires_milestone","requires_sprinting","requires_not_sneaking").containsAll(effect.params().keySet()))
            throw new IllegalArgumentException("Equipped mana repair requires a unit entitlement and item selector");
    }
    /** Preserve native membership, avoid adding a second repair path to native gear. */
    public static boolean eligible(boolean nativeTagged,boolean supportedVersion,boolean eligiblePlayer,
                                   boolean durable,boolean equipped,boolean nativeSelfRepair,boolean entitlement){
        return nativeTagged || (supportedVersion && eligiblePlayer && durable && equipped && !nativeSelfRepair && entitlement);
    }
    /** Reference identity, not equal components or an inventory copy. */
    public static boolean equipped(Object candidate,Iterable<?> equipped){
        if(candidate==null)return false;
        for(Object stack:equipped)if(candidate==stack)return true;
        return false;
    }
}
