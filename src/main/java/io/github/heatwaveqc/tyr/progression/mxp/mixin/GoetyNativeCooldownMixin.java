package io.github.heatwaveqc.tyr.progression.mxp.mixin;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.NativeSpellTiming;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;

/** Preserve native custom cooldown decisions and writes; actual spell receiver only. */
@Pseudo
@Mixin(targets="com.Polarice3.Goety.common.items.magic.DarkWand",remap=false)
public abstract class GoetyNativeCooldownMixin {
    private static final String COOLDOWN="Lcom/Polarice3/Goety/api/magic/ISpell;spellCooldown(Lnet/minecraft/world/entity/LivingEntity;)I";
    @WrapOperation(method="MagicResults(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;Lcom/Polarice3/Goety/api/magic/ISpell;)V",
        at=@At(value="INVOKE",target=COOLDOWN),require=0,remap=false)
    private int tyr$resultCooldown(@Coerce Object spell,LivingEntity actor,Operation<Integer> original,
                                    ItemStack wand,Level world,LivingEntity caster,@Coerce Object actualSpell){
        int ticks=original.call(spell,actor);
        return spell==actualSpell&&actor==caster&&world==caster.level()
            ?NativeSpellTiming.goetyCooldown(spell,actor,wand,ticks):ticks;
    }
    @WrapOperation(method="canCastTouch(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/LivingEntity;)Z",
        at=@At(value="INVOKE",target=COOLDOWN),require=0,remap=false)
    private int tyr$touchCooldown(@Coerce Object spell,LivingEntity actor,Operation<Integer> original,
                                   ItemStack wand,Level world,LivingEntity caster,LivingEntity target){
        int ticks=original.call(spell,actor);
        return actor==caster&&world==caster.level()?NativeSpellTiming.goetyCooldown(spell,actor,wand,ticks):ticks;
    }
    /** Release already includes the native fired-shot proportion and rounding.
     * Reuse its adjusted quote for both custom handling and fallback storage. */
    @WrapOperation(method="releaseUsing(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;I)V",
        at=@At(value="INVOKE",target="Lcom/Polarice3/Goety/api/magic/ISpell;hasCustomCooldown(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;I)Z"),require=0,remap=false)
    private boolean tyr$releaseQuote(@Coerce Object spell,LivingEntity actor,ItemStack wand,ItemStack focus,int ticks,Operation<Boolean> original,
                                     @Share("tyrReleaseCooldown") LocalRef<Integer> quote){
        int adjusted=NativeSpellTiming.goetyCooldown(spell,actor,wand,ticks);
        quote.set(adjusted==ticks?null:adjusted);
        return original.call(spell,actor,wand,focus,adjusted);
    }
    @WrapOperation(method="releaseUsing(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;I)V",
        at=@At(value="INVOKE",target="Lcom/Polarice3/Goety/utils/SEHelper;addCooldown(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/item/Item;I)V"),require=0,remap=false)
    private void tyr$releaseStore(Player actor,Item focus,int ticks,Operation<Void> original,
                                   @Share("tyrReleaseCooldown") LocalRef<Integer> quote){
        Integer adjusted=quote.get();
        original.call(actor,focus,adjusted==null?ticks:adjusted);
    }
    // Preparation gate only: never the full charging use duration, shot count or pulse cooldown.
    private static final String CHARGE_UP="Lcom/Polarice3/Goety/api/magic/IChargingSpell;castUp(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;)I";
    @WrapOperation(method="onUseTick(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;I)V",
        at=@At(value="INVOKE",target=CHARGE_UP),require=0,allow=3,remap=false)
    private int tyr$chargePreparation(@Coerce Object spell,LivingEntity actor,ItemStack wand,Operation<Integer> original,
                                      Level world,LivingEntity caster,ItemStack activeWand,int remaining){
        int ticks=original.call(spell,actor,wand);
        return actor==caster&&wand==activeWand&&world==caster.level()
            ?NativeSpellTiming.goetyChargePreparation(spell,actor,wand,ticks):ticks;
    }
    @WrapOperation(method="releaseUsing(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;I)V",
        at=@At(value="INVOKE",target=CHARGE_UP),require=0,allow=1,remap=false)
    private int tyr$releasePreparation(@Coerce Object spell,LivingEntity actor,ItemStack wand,Operation<Integer> original,
                                      ItemStack activeWand,Level world,LivingEntity caster,int remaining){
        int ticks=original.call(spell,actor,wand);
        return actor==caster&&wand==activeWand&&world==caster.level()
            ?NativeSpellTiming.goetyChargePreparation(spell,actor,wand,ticks):ticks;
    }
}
