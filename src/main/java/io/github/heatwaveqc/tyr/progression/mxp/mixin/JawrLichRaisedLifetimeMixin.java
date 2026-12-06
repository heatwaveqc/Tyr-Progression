package io.github.heatwaveqc.tyr.progression.mxp.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import io.github.heatwaveqc.tyr.progression.runtime.forms.LichServantLimits;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/** Adjust the native duration assigned to new raised corpses, never the expiry tick. */
@Pseudo
@Mixin(targets="dev.sterner.witchery_forbidden_magic.feature.necromancy.NecroHandler",remap=false)
public abstract class JawrLichRaisedLifetimeMixin {
    @ModifyExpressionValue(method="summonNecroAroundPos(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/core/BlockPos;I)V",
        at=@At(value="INVOKE",target="Ldev/sterner/witchery_forbidden_magic/feature/necromancy/NecroHandler;despawnTimeForLevel(I)J"),
        require=0,allow=1,remap=false)
    private long tyr$raisedLifetime(long ticks,ServerLevel level,Player summoner,BlockPos center,int radius){
        return LichServantLimits.raisedLifetime(ticks,level,summoner);
    }
}
