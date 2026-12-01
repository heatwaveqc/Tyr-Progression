package io.github.heatwaveqc.tyr.progression.mixin;

import io.github.heatwaveqc.tyr.progression.runtime.NewbieDimensionAccess;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.RelativeMovement;
import java.util.Set;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Command/mod teleport entrypoints also check access before native movement.
 * The NeoForge travel event remains the authority for changeDimension/portals.
 */
@Mixin(ServerPlayer.class)
public abstract class NewbieDirectTravelMixin {
    @Inject(method="teleportTo(Lnet/minecraft/server/level/ServerLevel;DDDLjava/util/Set;FF)Z",
        at=@At("HEAD"),cancellable=true,require=1)
    private void tmm$checkTeleport(ServerLevel level,double x,double y,double z,Set<RelativeMovement> relative,
            float yaw,float pitch,CallbackInfoReturnable<Boolean> cir){
        if(!NewbieDimensionAccess.permitTravel((ServerPlayer)(Object)this,level.dimension()))
            cir.setReturnValue(false);
    }
    @Inject(method="teleportTo(Lnet/minecraft/server/level/ServerLevel;DDDFF)V",
        at=@At("HEAD"),cancellable=true,require=1)
    private void tmm$checkDirectTeleport(ServerLevel level,double x,double y,double z,float yaw,float pitch,CallbackInfo ci){
        if(!NewbieDimensionAccess.permitTravel((ServerPlayer)(Object)this,level.dimension()))ci.cancel();
    }
}
