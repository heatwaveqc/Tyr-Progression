package io.github.heatwaveqc.tmm.transformations.mixin;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.heatwaveqc.tyr.progression.runtime.forms.ArchlichRescueChain;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import java.util.List;
import java.util.UUID;

/** Required version-gated native admission and teleport boundaries. */
@Pseudo
@Mixin(targets="dev.sterner.witchery_forbidden_magic.feature.affliction.lich.LichdomEvents",remap=false)
public abstract class ArchlichTypedDeathMixin {
    @WrapMethod(method="onDeath(Lnet/neoforged/neoforge/event/entity/living/LivingDeathEvent;Lnet/minecraft/world/entity/LivingEntity;)V",require=1,remap=false)
    private static void tyr$ordered(LivingDeathEvent e,LivingEntity player,Operation<Void> original){
        ArchlichRescueChain.nativeDeath(e,player,()->original.call(e,player));
    }
    @WrapOperation(method="onDeath",at=@At(value="INVOKE",target="Ldev/sterner/witchery_forbidden_magic/feature/affliction/lich/PhylacteryLevelDataAttachment;listPhylacteriesForPlayer(Lnet/minecraft/server/level/ServerLevel;Ljava/util/UUID;)Ljava/util/List;"),require=1,allow=1,remap=false)
    private static List<?> tyr$admit(@Coerce Object attachment,ServerLevel level,UUID owner,Operation<List<?>> original){
        return ArchlichRescueChain.admission(original.call(attachment,ArchlichRescueChain.admissionLevel(owner,level),owner),owner);
    }
    // Exact 0.5.37 greater-soul possession-host branch: no Retribution on relocation.
    @WrapOperation(method="onDeath",at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/LivingEntity;setPos(DDD)V"),require=1,allow=1,remap=false)
    private static void tyr$possessionRelocation(LivingEntity p,double x,double y,double z,Operation<Void> original){
        original.call(p,x,y,z);
        ArchlichRescueChain.repositioned(p);
    }
    @WrapOperation(method="onDeath",at=@At(value="INVOKE",target="Lnet/minecraft/server/level/ServerPlayer;teleportTo(DDD)V"),require=1,allow=1,remap=false)
    private static void tyr$teleport(ServerPlayer p,double x,double y,double z,Operation<Void> original){
        if(ArchlichRescueChain.scope()==null){original.call(p,x,y,z);return;}
        ArchlichRescueChain.teleport(p,x,y,z);
    }
}
