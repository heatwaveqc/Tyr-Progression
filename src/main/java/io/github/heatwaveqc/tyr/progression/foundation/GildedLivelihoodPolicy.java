package io.github.heatwaveqc.tyr.progression.foundation;

import io.github.heatwaveqc.tyr.progression.model.Definition;

/** Pure native food-point, newly initialized timer and one-point rod wear policies. */
public final class GildedLivelihoodPolicy {
    private GildedLivelihoodPolicy(){}
    public static void validate(Definition.Effect effect){
        double rate=effect.amountPerRank();
        if(!Double.isFinite(rate)||rate<0||rate>(effect.type().equals("gold_food_heal")?2:1)||
           !effect.selector().isEmpty()||!effect.weapon().isEmpty()||!effect.damageTag().isEmpty()||!effect.attribute().isEmpty())
            throw new IllegalArgumentException("Invalid livelihood effect");
    }
    public static float saturation(int hunger,float current,float base,double rate){
        if(!Float.isFinite(current)||!Float.isFinite(base)||!Double.isFinite(rate)||base<=0||rate<=0)return current;
        return (float)Math.min(hunger,current+base*Math.min(1,rate));
    }
    public static int wait(int before,int after,double rate){
        if(before>0||after<=0||!Double.isFinite(rate)||rate<=0)return after;
        return Math.max(1,(int)Math.round(after*(1-Math.min(.95,rate))));
    }
    public static int rodWear(int original,double chance,double sample){
        return original>0&&Double.isFinite(chance)&&chance>0&&Double.isFinite(sample)&&sample>=0&&sample<Math.min(1,chance)?original-1:original;
    }
}
