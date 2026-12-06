package io.github.heatwaveqc.tyr.progression.runtime.forms;

import io.github.heatwaveqc.tyr.progression.foundation.Condition;
import io.github.heatwaveqc.tyr.progression.foundation.PhylacteryCapacityPolicy;
import io.github.heatwaveqc.tyr.library.compat.NeoForgeProviderVersions;
import net.minecraft.server.level.ServerPlayer;

/** Read the purchased allowance from the existing live Path and native form gates. */
public final class ArchlichPhylacteries {
    private ArchlichPhylacteries(){}
    public static int allowance(ServerPlayer player,int nativeLimit){
        if(player==null||nativeLimit<=0||player.getServer()==null||!player.getServer().isSameThread())return nativeLimit;
        var versions=NeoForgeProviderVersions.runtime();
        if(!PhylacteryCapacityPolicy.supported(versions.apply("witchery"),versions.apply("witchery_forbidden_magic"))
            ||!LichEffects.eligible(player)||!LichEffects.goety(player)||!LichEffects.forbidden(player)
            ||ProviderFlags.nativeDragon(player)!=Condition.Result.FAIL)return nativeLimit;
        return PhylacteryCapacityPolicy.allowance(nativeLimit,LichEffects.rate(player,"archlich_phylactery_capacity"),true);
    }
}
