package io.github.heatwaveqc.tyr.progression.mxp.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.BotaniaDirectActions;
import io.github.heatwaveqc.tyr.progression.foundation.NativeCompletionScope;
import io.github.heatwaveqc.tyr.progression.data.MagicActionIdentity.Evidence;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;

/** Direct projectile and the explicit charged domain invocation, one receipt per domain. */
@Pseudo
@Mixin(targets="velrondevs.extrabotany.common.item.relic.SpearOfSubspaceItem",remap=false)
public abstract class ExtraBotanySubspaceSpearObservationMixin {
    @Unique private static final NativeCompletionScope tyr$scope=new NativeCompletionScope();
    @WrapOperation(method="onLeftClick(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/entity/Entity;)V",at=@At(value="INVOKE",target="Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"),require=0,remap=false)
    private boolean tyr$throw(Level level,Entity projectile,Operation<Boolean> original,Player p){
        String id=BotaniaDirectActions.id(p,level,p.getMainHandItem());
        boolean accepted=original.call(level,projectile);
        if(accepted&&projectile.level()==level&&"extrabotany:spear_of_subspace".equals(id))
            BotaniaDirectActions.completed(p,level,id,Evidence.NATIVE_EFFECT_ACCEPTED);
        return accepted;
    }
    @WrapOperation(method="releaseUsing(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;I)V",at=@At(value="INVOKE",target="Lvelrondevs/extrabotany/common/item/relic/SpearOfSubspaceItem;openDomain(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;)V"),require=0,remap=false)
    private void tyr$domain(Level level,Player p,Operation<Void> original,ItemStack stack,Level castLevel,LivingEntity user){
        String id=BotaniaDirectActions.id(p,level,stack);
        tyr$scope.around(p,()->{original.call(level,p);return null;},
            ()->{if(user==p&&castLevel==level&&"extrabotany:spear_of_subspace".equals(id))BotaniaDirectActions.completed(p,level,id,Evidence.NATIVE_EFFECT_ACCEPTED);});
    }
    @WrapOperation(method="openDomain(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;)V",at=@At(value="INVOKE",target="Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"),require=0,remap=false)
    private static boolean tyr$domainSpawn(Level level,Entity projectile,Operation<Boolean> original,Level castLevel,Player p){
        boolean accepted=original.call(level,projectile);
        tyr$scope.accept(p,accepted&&level==castLevel&&p.level()==level&&projectile.level()==level);
        return accepted;
    }
}
