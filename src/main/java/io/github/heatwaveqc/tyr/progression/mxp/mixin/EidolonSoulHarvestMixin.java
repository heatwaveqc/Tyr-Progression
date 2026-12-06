package io.github.heatwaveqc.tyr.progression.mxp.mixin;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.heatwaveqc.tyr.progression.runtime.SoulHarvestRuntime;
import io.github.heatwaveqc.tyr.progression.foundation.SoulHarvestPolicy;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
@Pseudo
@Mixin(targets="alexthw.eidolon_repraised.event.Events",remap=false)
public abstract class EidolonSoulHarvestMixin {
    // Exact second DamageSource.is(ResourceKey) is the ritual alternative to the scythe gate.
    // Native undead check, loot replacement, looting, incense, random roll and FX remain untouched.
    @WrapOperation(method="onDeath(Lnet/neoforged/neoforge/event/entity/living/LivingDropsEvent;)V",
        at=@At(value="INVOKE",target="Lnet/minecraft/world/damagesource/DamageSource;is(Lnet/minecraft/resources/ResourceKey;)Z",ordinal=1),require=0,allow=1,remap=false)
    private boolean tyr$qualified(DamageSource source,ResourceKey<DamageType> key,Operation<Boolean> original,LivingDropsEvent event){
        return original.call(source,key)||!event.isCanceled()&&source==event.getSource()&&
            "eidolon_repraised:ritual".equals(key.location().toString())&&SoulHarvestRuntime.supported("eidolon_repraised","0.5.0.8")&&
            SoulHarvestRuntime.allowed(SoulHarvestPolicy.EIDOLON,event.getEntity(),source);
    }
}
