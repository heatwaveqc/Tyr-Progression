package io.github.heatwaveqc.tyr.progression.foundation;

import io.github.heatwaveqc.tyr.progression.data.ActivationSpec;
import io.github.heatwaveqc.tyr.progression.model.Definition;
import java.util.Objects;
import java.util.function.Supplier;

/** Trusted registration metadata, never selected by a datapack. */
public record CapabilityContext(Activation activation,NativeAttack attack,boolean nativeMining,TargetSyntax targetSyntax){
    public enum Activation{UNRESTRICTED,AUTOMATIC,OWNED_TOGGLE,STANDALONE_TOGGLE,EXCLUSIVE_TOGGLE}
    public enum NativeAttack{NONE,MELEE_ONLY,SOURCE_AWARE}
    /** Target syntax is trusted capability metadata, not a datapack override. */
    public enum TargetSyntax{RESOURCE_SELECTOR,PROVIDER_ID}
    public static final CapabilityContext DEFAULT=new CapabilityContext(Activation.UNRESTRICTED,NativeAttack.NONE,false);
    public static final CapabilityContext AUTOMATIC=new CapabilityContext(Activation.AUTOMATIC,NativeAttack.NONE,false);
    public static final CapabilityContext OWNED_TOGGLE=new CapabilityContext(Activation.OWNED_TOGGLE,NativeAttack.NONE,false);
    public static final CapabilityContext STANDALONE_TOGGLE=new CapabilityContext(Activation.STANDALONE_TOGGLE,NativeAttack.NONE,false);
    public static final CapabilityContext EXCLUSIVE_TOGGLE=new CapabilityContext(Activation.EXCLUSIVE_TOGGLE,NativeAttack.NONE,false);
    public static final CapabilityContext FORM_MELEE=new CapabilityContext(Activation.UNRESTRICTED,NativeAttack.MELEE_ONLY,false);
    public static final CapabilityContext FORM_SOURCE_AWARE=new CapabilityContext(Activation.UNRESTRICTED,NativeAttack.SOURCE_AWARE,false);
    public static final CapabilityContext FORM_MINING=new CapabilityContext(Activation.UNRESTRICTED,NativeAttack.NONE,true);
    public static final CapabilityContext PROVIDER_TARGET=new CapabilityContext(Activation.UNRESTRICTED,NativeAttack.NONE,false,TargetSyntax.PROVIDER_ID);
    public CapabilityContext(Activation activation,NativeAttack attack,boolean nativeMining){
        this(activation,attack,nativeMining,TargetSyntax.RESOURCE_SELECTOR);
    }
    public CapabilityContext{Objects.requireNonNull(activation);Objects.requireNonNull(attack);Objects.requireNonNull(targetSyntax);}
    /** Preserve existing resource selector grammar; exact provider IDs are an explicit opt-in. */
    public void validateTarget(String target){
        if(targetSyntax==TargetSyntax.PROVIDER_ID){
            if(!target.matches("[a-z0-9_.-]+"))throw new IllegalArgumentException("Expected exact provider mod ID: "+target);
            return;
        }
        if(target.isEmpty()||target.equals("*"))return;
        String body=target.startsWith("#")?target.substring(1):target;
        if(!body.matches("[a-z0-9_.-]+:[a-z0-9_./-]+"))
            throw new IllegalArgumentException("Expected namespaced ID/tag: "+target);
    }
    /** Shared skill-context enforcement. Do not parse activation for unrestricted effects. */
    public void validateSkill(Definition.Effect effect,String skill,boolean declared,Supplier<ActivationSpec> activationSpec){
        boolean trial=effect.params().containsKey("trial_milestone");
        if(activation==Activation.UNRESTRICTED)return;
        if(activation==Activation.AUTOMATIC){
            if(declared||trial)throw new IllegalArgumentException("Effect is automatic: "+skill);
            return;
        }
        var spec=activationSpec.get();
        boolean owned=spec!=null&&spec.mode().equals("toggle")&&
            !"true".equals(effect.params().get("passive"))&&!trial;
        boolean valid=owned&&switch(activation){
            case OWNED_TOGGLE->true;
            case STANDALONE_TOGGLE->spec.exclusiveGroup().isEmpty()&&spec.jawrBloodCost()==0&&spec.jawrHealOnActivation()==0;
            case EXCLUSIVE_TOGGLE->!spec.exclusiveGroup().isEmpty();
            default->false;
        };
        if(!valid)throw new IllegalArgumentException(switch(activation){
            case STANDALONE_TOGGLE->"Effect requires a standalone owned toggle: ";
            case OWNED_TOGGLE->"Effect requires an owned toggle: ";
            case EXCLUSIVE_TOGGLE->"Effect requires an exclusive toggle activation: ";
            default->"Invalid activation: ";
        }+skill);
    }
}
