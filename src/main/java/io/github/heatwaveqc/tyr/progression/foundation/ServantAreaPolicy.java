package io.github.heatwaveqc.tyr.progression.foundation;

import io.github.heatwaveqc.tyr.progression.model.Definition;
import java.util.Set;

/** Classify verified area carriers, never elemental schools or unproven owner chains. */
public final class ServantAreaPolicy {
    private ServantAreaPolicy(){}
    public enum Kind {
        DIRECT(false,false), AREA(true,false), SPELL_AREA(true,true);
        private final boolean area,spell;
        Kind(boolean area,boolean spell){this.area=area;this.spell=spell;}
        public boolean area(){return area;}
        public boolean spell(){return spell;}
    }
    private static final String IRON="io.redspace.ironsspellbooks.entity.spells.";
    private static final Set<String> IRON_AREA=Set.of(
        IRON+"fireball.MagicFireball",IRON+"black_hole.BlackHole",IRON+"poison_cloud.PoisonCloud");
    public static Kind classify(boolean explosion,boolean dragonBreath,boolean ironPinned,String carrier){
        if(ironPinned&&carrier!=null&&IRON_AREA.contains(carrier))return Kind.SPELL_AREA;
        // Dragon breath is an ability, not proof of an actual spell.
        return explosion||dragonBreath?Kind.AREA:Kind.DIRECT;
    }
    private static void common(Definition.Effect e){
        if(!e.attribute().isEmpty()||!e.weapon().isEmpty()||!e.damageTag().isEmpty()||
            e.emptyHand()||e.unarmored()||!e.params().isEmpty())
            throw new IllegalArgumentException("Servant area protection requires only a servant selector");
    }
    public static void validateResistance(Definition.Effect e){
        common(e);
        double a=e.amountPerRank();
        if(!Double.isFinite(a)||a<=0||a>.5)throw new IllegalArgumentException("Invalid servant area resistance");
    }
    public static void validateImmunity(Definition.Effect e){
        common(e);
        if(e.amountPerRank()!=1)throw new IllegalArgumentException("Owner area immunity is a boolean entitlement");
    }
    public static float reduce(float amount,double rate){
        if(!Float.isFinite(amount)||amount<=0||!Double.isFinite(rate)||rate<=0)return amount;
        return (float)(amount*(1-Math.min(.5,rate)));
    }
}
