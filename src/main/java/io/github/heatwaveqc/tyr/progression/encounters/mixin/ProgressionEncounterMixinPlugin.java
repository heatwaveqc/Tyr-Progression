package io.github.heatwaveqc.tyr.progression.encounters.mixin;

import io.github.heatwaveqc.tyr.progression.encounters.EncounterProviderPolicy;
import java.util.List;
import java.util.Set;
import net.neoforged.fml.loading.LoadingModList;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/** Feature-local early provider check; never resolve optional target classes here. */
public final class ProgressionEncounterMixinPlugin implements IMixinConfigPlugin {
    private static final String PREFIX = "io.github.heatwaveqc.tyr.progression.encounters.mixin.";
    private static String version(String id) {
        var list = LoadingModList.get();
        if (list == null) return null;
        return list.getMods().stream().filter(mod -> mod.getModId().equals(id))
            .map(mod -> mod.getVersion().toString()).findFirst().orElse(null);
    }
    @Override public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        if (!mixinClassName.startsWith(PREFIX)) return false;
        return switch (mixinClassName.substring(PREFIX.length())) {
            case "ApotheosisEncounterTierMixin" -> EncounterProviderPolicy.apotheosis(ProgressionEncounterMixinPlugin::version);
            case "GraveyardHordeEncounterMixin" -> EncounterProviderPolicy.graveyard(ProgressionEncounterMixinPlugin::version);
            case "BornChaosBadFeelingMixin", "BornChaosPinnacleSpawnMixin", "BornChaosStalkerDamageMixin", "BornChaosStalkerHurtMixin", "BornChaosStalkerTickMixin", "BornChaosSummitSpawnMixin", "BornChaosTerrifyingPresenceMixin", "BornChaosWarningSoundMixin" ->
                EncounterProviderPolicy.bornInChaos(ProgressionEncounterMixinPlugin::version);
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
