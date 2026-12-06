package io.github.heatwaveqc.tyr.progression.mxp.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.NativeSpellTiming;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;

/** Modify one native cooldown quote before the existing cancellable event and native sync. */
@Pseudo
@Mixin(targets="io.redspace.ironsspellbooks.capabilities.magic.MagicManager",remap=false)
public abstract class IronNativeCooldownMixin {
    @WrapOperation(method="addCooldown",at=@At(value="INVOKE",target="Lio/redspace/ironsspellbooks/capabilities/magic/MagicManager;getEffectiveSpellCooldown(Lio/redspace/ironsspellbooks/api/spells/AbstractSpell;Lnet/minecraft/world/entity/player/Player;Lio/redspace/ironsspellbooks/api/spells/CastSource;)I"),
        require=0,remap=false)
    private int tyr$cooldown(@Coerce Object spell,Player player,@Coerce Object castSource,Operation<Integer> original){
        return NativeSpellTiming.ironCooldown(spell,player,original.call(spell,player,castSource));
    }
}
