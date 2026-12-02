package io.github.heatwaveqc.tyr.progression.encounters;

import dev.shadowsoffire.apotheosis.tiers.WorldTier;
import io.github.heatwaveqc.tyr.progression.runtime.NewbieMode;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/** Read-only access to authoritative Progression lifecycle, no second graduation state. */
public final class ApotheosisEncounterBridge {
    private static final String CRITERION = "tmm_graduated";
    private static final ResourceLocation FRONTIER = ResourceLocation.parse("apotheosis:progression/frontier");
    private ApotheosisEncounterBridge() {}
    public static boolean graduated(ServerPlayer player) {
        return player != null && !NewbieMode.isNewbie(player);
    }
    private static boolean done(ServerPlayer p, ResourceLocation id) {
        var server = p.getServer();
        if (server == null) return false;
        var a = server.getAdvancements().get(id);
        return a != null && p.getAdvancements().getOrStartProgress(a).isDone();
    }
    public static boolean mayActivate(ServerPlayer p, WorldTier t) {
        return EncounterPolicy.canActivate(t.ordinal(), graduated(p), done(p, FRONTIER), done(p, t.getUnlockAdvancement()));
    }
    public static int effectiveTier(ServerPlayer p) {
        WorldTier current = WorldTier.getTier(p);
        return mayActivate(p, current) ? current.ordinal() : 0;
    }
    /** Backfill only the new criterion; never grant native gear criteria or promote a tier. */
    public static void reconcile(ServerPlayer p) {
        var server = p.getServer();
        if (server == null) return;
        var a = server.getAdvancements().get(FRONTIER);
        if (a != null && a.value().criteria().containsKey(CRITERION)) {
            if (graduated(p)) p.getAdvancements().award(a, CRITERION);
            else p.getAdvancements().revoke(a, CRITERION);
        }
        if (!mayActivate(p, WorldTier.getTier(p))) WorldTier.setTier(p, WorldTier.HAVEN);
    }
}
