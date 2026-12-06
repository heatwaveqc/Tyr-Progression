package io.github.heatwaveqc.tyr.progression.mxp.mixin;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.E6bSpawnScope;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.MxpReflect;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Pseudo
@Mixin(targets="alexthw.eidolon_repraised.common.ritual.CrystalRitual",remap=false)
public abstract class EidolonSpecialSpawnMixin{
    @WrapOperation(method="start(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)Lalexthw/eidolon_repraised/api/ritual/Ritual$RitualResult;",
        at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/LivingEntity;hurt(Lnet/minecraft/world/damagesource/DamageSource;F)Z"),require=0,allow=1,remap=false)
    private boolean tyr$crystalKill(LivingEntity victim,net.minecraft.world.damagesource.DamageSource source,float damage,
        Operation<Boolean> original,Level world,BlockPos pos,
        @com.llamalad7.mixinextras.sugar.Share("tyrCrystalVictims") com.llamalad7.mixinextras.sugar.ref.LocalRef<java.util.Set<java.util.UUID>> killed){
        boolean eligible=E6bSpawnScope.observing()&&world instanceof ServerLevel&&victim.level()==world&&
            !(victim instanceof Player)&&victim.isAlive()&&
            Boolean.TRUE.equals(MxpReflect.staticCall("alexthw.eidolon_repraised.Eidolon","isValidUndead",victim));
        boolean accepted=original.call(victim,source,damage);
        // A successful hurt alone is NOT a kill. Native die sets dead after an uncancelled death.
        if(eligible&&accepted&&victim.isDeadOrDying()&&Boolean.TRUE.equals(MxpReflect.field(victim,"dead"))){
            var ids=killed.get();
            if(ids==null){ids=new java.util.HashSet<>();killed.set(ids);}
            if(ids.size()<5)ids.add(victim.getUUID());
        }
        return accepted;
    }
    @Inject(method="start(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)Lalexthw/eidolon_repraised/api/ritual/Ritual$RitualResult;",
        at=@At("RETURN"),require=0,remap=false)
    private void tyr$crystalFinished(Level world,BlockPos pos,CallbackInfoReturnable<Object> cir,
        @com.llamalad7.mixinextras.sugar.Share("tyrCrystalVictims") com.llamalad7.mixinextras.sugar.ref.LocalRef<java.util.Set<java.util.UUID>> killed){
        var ids=killed.get();
        if(ids!=null&&ids.size()>=5&&cir.getReturnValue() instanceof Enum<?> result&&"TERMINATE".equals(result.name()))
            E6bSpawnScope.crystalDeaths(this,world,ids.size());
    }
    @WrapOperation(method="start(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)Lalexthw/eidolon_repraised/api/ritual/Ritual$RitualResult;",at=@At(value="INVOKE",target="Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"),require=0,remap=false)
    private boolean tmm$spawn(Level world,Entity entity,Operation<Boolean> original){
        boolean accepted=original.call(world,entity);E6bSpawnScope.spawned(this,world,entity,accepted);return accepted;
    }
}
