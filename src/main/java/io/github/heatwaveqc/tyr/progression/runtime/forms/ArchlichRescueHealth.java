package io.github.heatwaveqc.tyr.progression.runtime.forms;

import io.github.heatwaveqc.tyr.progression.foundation.Condition;
import io.github.heatwaveqc.tyr.progression.foundation.RescueHealthPolicy;
import net.minecraft.server.level.ServerPlayer;

/** Extend native rescue health only through the existing paid, deduplicated rescue receipt.
 * No listener, teleport, independent rescue, resource write, or change to ordinary Lich healing. */
final class ArchlichRescueHealth {
    private ArchlichRescueHealth(){}
    static void apply(ServerPlayer p){
        if(!p.isAlive()||p.getServer()==null||!p.getServer().isSameThread()
            ||!LichEffects.eligible(p)||!LichEffects.goety(p)||!LichEffects.forbidden(p)
            ||ProviderFlags.nativeDragon(p)!=Condition.Result.FAIL)return;
        float before=p.getHealth();
        float target=RescueHealthPolicy.target(before,p.getMaxHealth(),
            LichEffects.rate(p,"archlich_rescue_missing_health"));
        // This is restored native rescue health, not a second ordinary heal event.
        // The native handler has already committed the save and charge.
        if(target>before)p.setHealth(target);
    }
}
