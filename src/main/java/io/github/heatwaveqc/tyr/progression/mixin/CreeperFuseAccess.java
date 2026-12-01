package io.github.heatwaveqc.tyr.progression.mixin;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.world.entity.monster.Creeper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Native 1.21.1 fuse state: no registry or optional mod dependency. */
@Mixin(Creeper.class)
public interface CreeperFuseAccess {
    @Accessor("DATA_IS_IGNITED")
    static EntityDataAccessor<Boolean> tyr$ignitedData(){throw new AssertionError();}
    @Accessor("swell") void tyr$setSwell(int value);
    @Accessor("oldSwell") void tyr$setOldSwell(int value);
}
