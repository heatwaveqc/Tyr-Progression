package io.github.heatwaveqc.tmm.transformations.mixin;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import io.github.heatwaveqc.tyr.progression.runtime.forms.ArchlichRescueChain;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import java.util.List;

/** Scope only native drain callsites, not global player world or persistent lists. */
@Pseudo
@Mixin(targets="dev.sterner.witchery_forbidden_magic.feature.affliction.lich.LichdomSoulPoolHandler",remap=false)
public abstract class ArchlichTypedDrainMixin {
    @WrapOperation(method="drainNewestSoul",at=@At(value="INVOKE",target="Lnet/minecraft/server/level/ServerPlayer;serverLevel()Lnet/minecraft/server/level/ServerLevel;"),require=1,allow=1,remap=false)
    private ServerLevel tyr$level(ServerPlayer p,Operation<ServerLevel> original){
        ArchlichRescueChain.startDrain(p);
        return ArchlichRescueChain.selectedLevel(p,original.call(p));
    }
    @WrapOperation(method="drainNewestSoul",at=@At(value="INVOKE",target="Ldev/sterner/witchery_forbidden_magic/feature/affliction/lich/PhylacteryLevelDataAttachment$Data;getPhylacteries()Ljava/util/List;"),require=1,allow=1,remap=false)
    private List<?> tyr$records(@Coerce Object data,Operation<List<?>> original,@Local(argsOnly=true) ServerPlayer p){
        return ArchlichRescueChain.drainRecords(p,original.call(data));
    }
    @WrapOperation(method="drainNewestSoul",at=@At(value="INVOKE",target="Ldev/sterner/witchery_forbidden_magic/feature/affliction/lich/LichdomSoulPoolHandler;getTotalSouls(Lnet/minecraft/server/level/ServerPlayer;)I"),require=1,remap=false)
    private int tyr$count(@Coerce Object handler,ServerPlayer p,Operation<Integer> original){
        ArchlichRescueChain.startCount(p);try{return original.call(handler,p);}finally{ArchlichRescueChain.endCount(p);}
    }
    @WrapOperation(method="getTotalSouls",at=@At(value="INVOKE",target="Lnet/minecraft/server/level/ServerPlayer;serverLevel()Lnet/minecraft/server/level/ServerLevel;"),require=1,allow=1,remap=false)
    private ServerLevel tyr$countLevel(ServerPlayer p,Operation<ServerLevel> original){
        return ArchlichRescueChain.countLevel(p,original.call(p));
    }
    @WrapOperation(method="drainNewestSoul",at=@At(value="INVOKE",target="Ldev/sterner/witchery_forbidden_magic/feature/affliction/lich/PhylacteryLevelDataAttachment;setPhylacteryHasSoul(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;Z)V"),require=1,allow=1,remap=false)
    private void tyr$debit(@Coerce Object attachment,ServerLevel level,BlockPos pos,boolean hasSoul,Operation<Void> original,@Local(argsOnly=true) ServerPlayer p){
        ArchlichRescueChain.verifyDebit(p,level,pos,hasSoul);
        original.call(attachment,level,pos,hasSoul);
        ArchlichRescueChain.confirmDebit(p,level,pos);
    }
    @Inject(method="drainNewestSoul",at=@At("RETURN"),require=1,remap=false)
    private void tyr$drainDone(ServerPlayer p,CallbackInfoReturnable<Object> result){
        ArchlichRescueChain.endDrain(p);
    }
}
