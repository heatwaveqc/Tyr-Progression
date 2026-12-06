package io.github.heatwaveqc.tyr.progression.mxp.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.heatwaveqc.tyr.progression.runtime.forms.ArchlichPhylacteries;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;

/** Native placement retains its per-level owner list, block rejection and empty record creation. */
@Pseudo
@Mixin(targets="dev.sterner.witchery_forbidden_magic.content.block.phylactery.PhylacteryBlockEntity",remap=false)
public abstract class ForbiddenPhylacteryPlacementMixin {
    @WrapOperation(method="onPlace(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;)V",
        at=@At(value="INVOKE",target="Ldev/sterner/witchery_forbidden_magic/feature/affliction/lich/LichdomSoulPoolHandler;getMaxSouls(Lnet/minecraft/server/level/ServerPlayer;)I"),
        require=0,allow=1,remap=false)
    private int tyr$placementAllowance(@Coerce Object handler,ServerPlayer owner,Operation<Integer> original){
        return ArchlichPhylacteries.allowance(owner,original.call(handler,owner));
    }
}
