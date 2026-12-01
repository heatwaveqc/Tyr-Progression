package io.github.heatwaveqc.tyr.progression.client;

import io.github.heatwaveqc.tyr.progression.ProgressionMod;
import io.github.heatwaveqc.tyr.progression.foundation.ProjecteWalletHudPolicy;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;

/** Optional Project Expansion integration via NeoForge's named layer, not provider linkage.
 * The same personal server-owned Stone milestone/lease drives tooltips and wallet.
 * Post-unlock the native renderer retains its own settings and behavior.
 */
@EventBusSubscriber(modid = ProgressionMod.MOD_ID, value = Dist.CLIENT)
public final class ProjecteWalletHudGate {
    private ProjecteWalletHudGate() {}

    @SubscribeEvent
    public static void beforeLayer(RenderGuiLayerEvent.Pre event) {
        var id = event.getName();
        if (!"projectexpansion".equals(id.getNamespace()) || !"emc_display".equals(id.getPath())) return;
        if (ProjecteWalletHudPolicy.hide(id.getNamespace(), id.getPath(),
                ClientTooltipMilestones.mayShowProjecteLearned(true))) {
            event.setCanceled(true);
        }
    }
}
