package io.github.heatwaveqc.tyr.progression.mixin;

import net.minecraft.world.entity.projectile.FishingHook;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Vanilla 1.21.1 fields inherited by the audited Aquaculture 2.7.22 bobber. */
@Mixin(FishingHook.class)
public interface FishingWaitAccess {
    @Accessor("timeUntilLured") int tyr$lureWait();
    @Accessor("timeUntilLured") void tyr$lureWait(int ticks);
    @Accessor("timeUntilHooked") int tyr$hookWait();
    @Accessor("timeUntilHooked") void tyr$hookWait(int ticks);
    @Accessor("nibble") int tyr$nibble();
}
