package io.github.heatwaveqc.tyr.progression.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.heatwaveqc.tyr.progression.runtime.HungerRuntime;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Spare only vanilla exhaustion debits. Native exhaustion, regeneration and starvation are unchanged. */
@Mixin(FoodData.class)
public abstract class HungerConsumptionMixin {
    @WrapOperation(method="tick",at=@At(value="FIELD",target="Lnet/minecraft/world/food/FoodData;saturationLevel:F",opcode=Opcodes.PUTFIELD,ordinal=0))
    private void tyr$spareSaturation(FoodData data,float next,Operation<Void> original,@Local(argsOnly=true) Player player){
        if(next>=data.getSaturationLevel()||!(player instanceof ServerPlayer p)||!HungerRuntime.preventConsumption(p))
            original.call(data,next);
    }
    @WrapOperation(method="tick",at=@At(value="FIELD",target="Lnet/minecraft/world/food/FoodData;foodLevel:I",opcode=Opcodes.PUTFIELD,ordinal=0))
    private void tyr$spareHunger(FoodData data,int next,Operation<Void> original,@Local(argsOnly=true) Player player){
        if(next>=data.getFoodLevel()||!(player instanceof ServerPlayer p)||!HungerRuntime.preventConsumption(p))
            original.call(data,next);
    }
}
