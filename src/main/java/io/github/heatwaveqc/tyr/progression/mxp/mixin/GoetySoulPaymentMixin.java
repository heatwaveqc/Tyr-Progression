package io.github.heatwaveqc.tyr.progression.mxp.mixin;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.MagicCostPolicy;
import net.minecraft.server.level.ServerPlayer;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.NativePaidSources;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
@Pseudo
@Mixin(targets="com.Polarice3.Goety.common.items.magic.DarkWand",remap=false)
public abstract class GoetySoulPaymentMixin {
    private static final String RESULTS="MagicResults(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;Lcom/Polarice3/Goety/api/magic/ISpell;)V";
    @WrapMethod(method=RESULTS,require=0,remap=false)
    private void tmm$cast(ItemStack stack,Level level,LivingEntity caster,@Coerce Object spell,Operation<Void> original){
        NativePaidSources.Goety.cast(caster,spell,stack,()->original.call(stack,level,caster,spell));
    }
    @WrapOperation(method=RESULTS,at=@At(value="INVOKE",target="Lcom/Vivideru/Goety/common/magic/SpellTypeDamage;cast(Lcom/Polarice3/Goety/api/magic/ISpell;Ljava/lang/Runnable;)V"),require=0,remap=false)
    private void tmm$effect(@Coerce Object spell,Runnable effect,Operation<Void> original){
        original.call(spell,(Runnable)()->NativePaidSources.Goety.effect(effect));
    }
    @WrapOperation(method=RESULTS,at=@At(value="INVOKE",target="Lcom/Polarice3/Goety/utils/SEHelper;decreaseSouls(Lnet/minecraft/world/entity/player/Player;I)V"),require=0,remap=false)
    private void tmm$debit(Player player,int cost,Operation<Void> original){
        Object before=NativePaidSources.Goety.before(player);
        original.call(player,cost);
        NativePaidSources.Goety.removed(player,cost,before);
    }
    private static final String SOUL_USE="Lcom/Polarice3/Goety/common/items/magic/DarkWand;SoulUse(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;)I";
    private static final String TOUCH="canCastTouch(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/LivingEntity;)Z";
    /** The native admission and debit read the same local quote. Do not modify cached wand cost. */
    @WrapOperation(method=RESULTS,at=@At(value="INVOKE",target=SOUL_USE),require=0,remap=false)
    private int tyr$resultQuote(@Coerce Object wandItem,LivingEntity actor,ItemStack wand,Operation<Integer> original,
                                ItemStack stack,Level world,LivingEntity caster,@Coerce Object spell,
                                @Share("tyrResultPrice") LocalRef<Integer> quote){
        int nominal=original.call(wandItem,actor,wand);
        if(!(actor instanceof ServerPlayer p)||actor!=caster||wand!=stack||world!=caster.level())return nominal;
        Integer held=quote.get();
        if(held!=null)return held;
        int adjusted=MagicCostPolicy.goetyQuote(p,spell,wand,nominal,true);
        if(adjusted!=nominal){
            quote.set(adjusted);
            NativePaidSources.Goety.nominalQuote(p,nominal);
        }
        return adjusted;
    }
    /** Capture the actual event-selected spell from native admission, not an inferred focus. */
    @WrapOperation(method=TOUCH,at=@At(value="INVOKE",target="Lcom/Polarice3/Goety/common/items/magic/DarkWand;cannotCast(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;Lcom/Polarice3/Goety/api/magic/ISpell;)Z"),require=0,remap=false)
    private boolean tyr$touchIdentity(@Coerce Object wandItem,LivingEntity actor,ItemStack wand,@Coerce Object spell,Operation<Boolean> original,
                                     @Share("tyrTouchSpell") LocalRef<Object> actual){
        actual.set(spell);
        return original.call(wandItem,actor,wand,spell);
    }
    @WrapOperation(method=TOUCH,at=@At(value="INVOKE",target=SOUL_USE),require=0,remap=false)
    private int tyr$touchQuote(@Coerce Object wandItem,LivingEntity actor,ItemStack wand,Operation<Integer> original,
                               ItemStack stack,Level world,LivingEntity caster,LivingEntity target,
                               @Share("tyrTouchSpell") LocalRef<Object> actual,@Share("tyrTouchPrice") LocalRef<Integer> quote){
        int nominal=original.call(wandItem,actor,wand);
        if(!(actor instanceof ServerPlayer p)||actor!=caster||wand!=stack||world!=caster.level()||actual.get()==null)return nominal;
        Integer held=quote.get();
        if(held!=null)return held;
        int adjusted=MagicCostPolicy.goetyQuote(p,actual.get(),wand,nominal,true);
        if(adjusted!=nominal)quote.set(adjusted);
        return adjusted;
    }
    /** Native preliminary affordability uses raw spell cost, not the later equipment-adjusted quote. */
    @WrapOperation(method={"use(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/InteractionResultHolder;",
        "onUseTick(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;I)V"},
        at=@At(value="INVOKE",target="Lcom/Polarice3/Goety/api/magic/ISpell;soulCost(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;)I"),require=0,remap=false)
    private int tyr$preliminaryQuote(@Coerce Object spell,LivingEntity actor,ItemStack wand,Operation<Integer> original){
        int nominal=original.call(spell,actor,wand);
        return actor instanceof ServerPlayer p?MagicCostPolicy.goetyQuote(p,spell,wand,nominal,false):nominal;
    }
}
