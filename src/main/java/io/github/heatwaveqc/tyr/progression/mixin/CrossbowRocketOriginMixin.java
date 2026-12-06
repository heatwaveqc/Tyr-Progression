package io.github.heatwaveqc.tyr.progression.mixin;

import io.github.heatwaveqc.tyr.progression.runtime.GildedSovereigntyRuntime;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Provenance for genuine vanilla crossbow rockets, independent of later held equipment. */
@Mixin(CrossbowItem.class)
public abstract class CrossbowRocketOriginMixin {
    @Inject(method="createProjectile(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;Z)Lnet/minecraft/world/entity/projectile/Projectile;",at=@At("RETURN"))
    private void tyr$markRocket(Level level,LivingEntity shooter,ItemStack weapon,ItemStack ammo,boolean critical,
                                CallbackInfoReturnable<Projectile> cir){
        if(!level.isClientSide()&&shooter instanceof ServerPlayer p&&weapon.is(Items.CROSSBOW)&&
           ammo.is(Items.FIREWORK_ROCKET)&&cir.getReturnValue() instanceof FireworkRocketEntity rocket)
            GildedSovereigntyRuntime.markCrossbowRocket(p,rocket);
    }
}
