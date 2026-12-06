package io.github.heatwaveqc.tyr.progression.mxp.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.heatwaveqc.tyr.progression.runtime.forms.ArchlichPhylacteries;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;

/** Native display and pendant removal use the same purchased allowance as placement. */
@Pseudo
@Mixin(targets="dev.sterner.witchery_forbidden_magic.feature.affliction.lich.LichdomSoulPoolHandler",remap=false)
public abstract class ForbiddenPhylacteryCapacityMixin {
    @WrapOperation(method="syncToClient(Lnet/minecraft/server/level/ServerPlayer;)V",
        at=@At(value="INVOKE",target="Ldev/sterner/witchery_forbidden_magic/feature/affliction/lich/LichdomSoulPoolHandler;getMaxSouls(Lnet/minecraft/server/level/ServerPlayer;)I"),
        require=0,allow=1,remap=false)
    private int tyr$displayAllowance(@Coerce Object handler,ServerPlayer owner,Operation<Integer> original){
        return ArchlichPhylacteries.allowance(owner,original.call(handler,owner));
    }
    @WrapOperation(method="onPendantUnequipped(Lnet/minecraft/server/level/ServerPlayer;)V",
        at=@At(value="INVOKE",target="Ldev/sterner/witchery_forbidden_magic/feature/affliction/lich/LichdomSoulPoolHandler;getMaxSouls(I)I"),
        require=0,allow=1,remap=false)
    private int tyr$unpendantAllowance(@Coerce Object handler,int level,Operation<Integer> original,
                                     @Local(argsOnly=true) ServerPlayer owner){
        return ArchlichPhylacteries.allowance(owner,original.call(handler,level));
    }
}
