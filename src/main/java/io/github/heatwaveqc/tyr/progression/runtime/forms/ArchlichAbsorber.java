package io.github.heatwaveqc.tyr.progression.runtime.forms;

import io.github.heatwaveqc.tyr.progression.foundation.ArchlichAbsorberPolicy;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.ModList;

/** Read only live dual Lichdom at the native absorber owner, not at the item inserter. */
public final class ArchlichAbsorber {
    private ArchlichAbsorber(){}
    private static boolean eligible(Player player){
        return player instanceof ServerPlayer p && p.isAlive() && p.server.isSameThread()
            && LichEffects.eligible(p) && LichEffects.goety(p) && LichEffects.forbidden(p)
            && ModList.get().getModContainerById("goety")
                .filter(c->"3.2.3".equals(c.getModInfo().getVersion().toString())).isPresent();
    }
    public static int steps(Player owner){
        return eligible(owner)?ArchlichAbsorberPolicy.steps(LichEffects.rate((ServerPlayer)owner,"archlich_absorber_speed")):1;
    }
    public static int itemYield(Player owner,int nominal){
        return eligible(owner)?ArchlichAbsorberPolicy.itemYield(nominal,LichEffects.rate((ServerPlayer)owner,"archlich_item_soul_yield")):nominal;
    }
}
