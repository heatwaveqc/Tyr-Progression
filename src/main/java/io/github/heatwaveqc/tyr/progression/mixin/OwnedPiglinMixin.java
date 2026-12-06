package io.github.heatwaveqc.tyr.progression.mixin;
import io.github.heatwaveqc.tyr.progression.runtime.GildedMechanics;
import io.github.heatwaveqc.tyr.progression.runtime.GildedBarterRuntime;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.item.ItemStack;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.monster.piglin.PiglinAi;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
/** Port of first-party GildedPiglinMixin; effect ownership, not path name. */
@Mixin(PiglinAi.class)
public abstract class OwnedPiglinMixin {
    @WrapMethod(method="mobInteract")
    private static InteractionResult tyr$handPayment(Piglin piglin,Player player,InteractionHand hand,Operation<InteractionResult> original){
        return GildedBarterRuntime.handPayment(piglin,player,hand,()->original.call(piglin,player,hand));
    }
    @WrapMethod(method="pickUpItem")
    private static void tyr$droppedPayment(Piglin piglin,ItemEntity item,Operation<Void> original){
        GildedBarterRuntime.droppedPayment(piglin,item,()->original.call(piglin,item));
    }
    @WrapMethod(method="stopHoldingOffHandItem")
    private static void tyr$completePayment(Piglin piglin,boolean barter,Operation<Void> original){
        GildedBarterRuntime.complete(piglin,barter,()->original.call(piglin,barter));
    }
    @org.spongepowered.asm.mixin.gen.Invoker("getBarterResponseItems")
    static List<ItemStack> tyr$rollBarter(Piglin piglin){throw new AssertionError();}
    // Shared native delivery receives the responses emitted by Relics too.
    @WrapMethod(method="throwItemsTowardPlayer")
    private static void tyr$deliverPayment(Piglin piglin,Player recipient,List<ItemStack> rewards,Operation<Void> original){
        original.call(piglin,recipient,GildedBarterRuntime.reward(piglin,recipient,rewards,()->tyr$rollBarter(piglin)));
    }
    @Inject(method="angerNearbyPiglins",at=@At("HEAD"),cancellable=true)
    private static void tmm$ignoreAlarm(Player player,boolean requiresSight,CallbackInfo ci){
        if(player instanceof ServerPlayer p&&GildedMechanics.piglinKin(p,true))ci.cancel();
    }
    @Inject(method="isWearingGold",at=@At("HEAD"),cancellable=true)
    private static void tmm$kinship(LivingEntity target,CallbackInfoReturnable<Boolean> cir){
        if(target instanceof ServerPlayer p&&GildedMechanics.piglinKin(p,false))cir.setReturnValue(true);
    }
}
