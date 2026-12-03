/*
 * Adapted from HaooooZhang/Epiphany, revision 1cbffb31ef4474fec73d66f1a888b4db27c4a71d.
 * src/main/java/ink/myumoon/epiphany/content/condition/builtin/DimensionCondition.java
 * src/main/java/ink/myumoon/epiphany/content/condition/builtin/BiomeCondition.java
 * src/main/java/ink/myumoon/epiphany/content/condition/builtin/AdvancementCondition.java
 * src/main/java/ink/myumoon/epiphany/content/condition/builtin/EffectCondition.java
 * src/main/java/ink/myumoon/epiphany/content/condition/builtin/AttributeCondition.java
 * Original license: MIT; see third_party_licenses/Epiphany.txt in source and JAR.
 * Modifications: Too Much Magic contributors, 2026.
 */
package io.github.heatwaveqc.tyr.progression.foundation;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/** Source-compatible adapter to canonical Library vanilla player predicates. */
public final class PlayerConditions {
    private PlayerConditions(){}
    public static Condition<ServerPlayer> dimension(ResourceLocation id){
        return Condition.fromShared(io.github.heatwaveqc.tyr.library.condition.PlayerConditions.dimension(id));
    }
    public static Condition<ServerPlayer> biome(ResourceLocation id,boolean tag){
        return Condition.fromShared(io.github.heatwaveqc.tyr.library.condition.PlayerConditions.biome(id,tag));
    }
    public static Condition<ServerPlayer> advancement(ResourceLocation id){
        return Condition.fromShared(io.github.heatwaveqc.tyr.library.condition.PlayerConditions.advancement(id));
    }
    public static Condition<ServerPlayer> effect(ResourceLocation id,int minAmplifier){
        return Condition.fromShared(io.github.heatwaveqc.tyr.library.condition.PlayerConditions.effect(id,minAmplifier));
    }
    public static Condition<ServerPlayer> attribute(ResourceLocation id,Comparison comparison,double value){
        return Condition.fromShared(io.github.heatwaveqc.tyr.library.condition.PlayerConditions.attribute(id,comparison.shared(),value));
    }
}
