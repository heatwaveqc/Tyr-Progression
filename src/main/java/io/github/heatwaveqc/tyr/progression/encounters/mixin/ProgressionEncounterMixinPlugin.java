package io.github.heatwaveqc.tyr.progression.encounters.mixin;

import io.github.heatwaveqc.tyr.progression.encounters.EncounterProviderPolicy;
import java.util.List;
import java.util.Set;
import io.github.heatwaveqc.tyr.library.compat.NeoForgeProviderVersions;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/** Feature-local early provider check; never resolve optional target classes here. */
public final class ProgressionEncounterMixinPlugin implements IMixinConfigPlugin {
    private static final String PREFIX = "io.github.heatwaveqc.tyr.progression.encounters.mixin.";

    @Override public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        if (!mixinClassName.startsWith(PREFIX)) return false;
        return switch (mixinClassName.substring(PREFIX.length())) {
            case "ApotheosisEncounterTierMixin" -> EncounterProviderPolicy.apotheosis(NeoForgeProviderVersions.early());
            case "GraveyardHordeEncounterMixin" -> EncounterProviderPolicy.graveyard(NeoForgeProviderVersions.early());
            case "BornChaosBadFeelingMixin", "BornChaosPinnacleSpawnMixin", "BornChaosStalkerDamageMixin", "BornChaosStalkerHurtMixin", "BornChaosStalkerTickMixin", "BornChaosSummitSpawnMixin", "BornChaosTerrifyingPresenceMixin", "BornChaosWarningSoundMixin" ->
                EncounterProviderPolicy.bornInChaos(NeoForgeProviderVersions.early());
            default -> false;
        };
    }
    @Override public void onLoad(String mixinPackage) {}
    @Override public String getRefMapperConfig() { return null; }
    @Override public void acceptTargets(Set<String> mine, Set<String> others) {}
    @Override public List<String> getMixins() { return null; }
    @Override public void preApply(String target, ClassNode node, String mixin, IMixinInfo info) {}
    @Override public void postApply(String target, ClassNode node, String mixin, IMixinInfo info) {}
}
