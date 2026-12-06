package io.github.heatwaveqc.tyr.progression.mxp.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.heatwaveqc.tyr.progression.runtime.forms.ArchlichAbsorber;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;

/** Exact Goety 3.2.3 work boundary and item-sacrifice branch. Native work retains all payment and completion logic. */
@Pseudo
@Mixin(targets="com.Polarice3.Goety.common.blocks.entities.SoulAbsorberBlockEntity",remap=false)
public abstract class GoetyArchlichAbsorberMixin {
    @Shadow private ItemStack itemStack;
    @Shadow private Player getArcaOwner(){throw new AssertionError();}
    @WrapOperation(method="tick()V",at=@At(value="INVOKE",target="Lcom/Polarice3/Goety/common/blocks/entities/SoulAbsorberBlockEntity;work()V"),require=0,remap=false)
    private void tyr$nativeSteps(@Coerce Object absorber,Operation<Void> original){
        Player owner=getArcaOwner();
        int steps=itemStack.isEmpty()?1:ArchlichAbsorber.steps(owner);
        original.call(absorber);
        for(int step=1;step<steps;step++){
            if(itemStack.isEmpty()||getArcaOwner()!=owner||ArchlichAbsorber.steps(owner)<=step)break;
            original.call(absorber);
        }
    }
    // Ordinal 0 moves one already-stored soul out of a totem. NEVER multiply it.
    // Ordinal 1 is the separate completed item sacrifice, immediately before native shrink.
    @WrapOperation(method="work()V",at=@At(value="INVOKE",target="Lcom/Polarice3/Goety/utils/SEHelper;increaseSouls(Lnet/minecraft/world/entity/player/Player;I)V",ordinal=1),require=0,remap=false)
    private void tyr$itemYield(Player owner,int nominal,Operation<Void> original){
        original.call(owner,ArchlichAbsorber.itemYield(owner,nominal));
    }
}
