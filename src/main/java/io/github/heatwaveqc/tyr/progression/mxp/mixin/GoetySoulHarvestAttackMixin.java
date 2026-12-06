package io.github.heatwaveqc.tyr.progression.mxp.mixin;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.heatwaveqc.tyr.progression.runtime.SoulHarvestRuntime;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
@Pseudo
@Mixin(targets={"com.Polarice3.Goety.common.magic.spells.necromancy.KillingSpell","com.Polarice3.Goety.common.magic.spells.necromancy.LeechingSpell"},remap=false)
public abstract class GoetySoulHarvestAttackMixin {
    @WrapOperation(method="SpellResult(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;Lcom/Polarice3/Goety/common/magic/SpellStat;)V",
        at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/LivingEntity;hurt(Lnet/minecraft/world/damagesource/DamageSource;F)Z"),require=0,allow=2,remap=false)
    private boolean tyr$attack(LivingEntity victim,DamageSource source,float amount,Operation<Boolean> original,
        ServerLevel world,LivingEntity caster,ItemStack wand,@Coerce Object stats){
        return SoulHarvestRuntime.goetyHurt(this,caster,world,wand,victim,source,()->original.call(victim,source,amount));
    }
}
