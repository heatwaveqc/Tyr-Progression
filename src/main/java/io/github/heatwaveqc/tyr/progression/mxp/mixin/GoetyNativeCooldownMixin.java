package io.github.heatwaveqc.tyr.progression.mxp.mixin;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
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
}
