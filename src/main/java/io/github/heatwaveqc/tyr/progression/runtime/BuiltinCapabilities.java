package io.github.heatwaveqc.tyr.progression.runtime;

import io.github.heatwaveqc.tyr.progression.foundation.CapabilityRegistry;
import io.github.heatwaveqc.tyr.progression.runtime.capabilities.WaterBreathingCapability;
import io.github.heatwaveqc.tyr.progression.runtime.capabilities.PurificationCapability;
import io.github.heatwaveqc.tyr.progression.runtime.capabilities.WaterWalkingCapability;
import io.github.heatwaveqc.tyr.progression.runtime.capabilities.HungerCapabilities;

/** Engine composition root: adding a capability changes registration, not dispatch. */
final class BuiltinCapabilities {
    private BuiltinCapabilities() {}

    static void registerAll(CapabilityRegistry<EffectHandlers.Handler> registry) {
        registry.registerBuiltin("water_breathing",new WaterBreathingCapability(),
            EffectHandlers.BEFORE_PURIFICATION,CapabilityRegistry.Multiplicity.FIRST_PER_TYPE);
        registry.registerBuiltin("purification",new PurificationCapability(),
            EffectHandlers.PURIFICATION,CapabilityRegistry.Multiplicity.FIRST_PER_TYPE);
        registry.registerBuiltin("water_walk",new WaterWalkingCapability(),
            EffectHandlers.WATER_SURFACE,CapabilityRegistry.Multiplicity.FIRST_PER_TYPE);
        registry.registerBuiltin("hunger_discipline",new HungerCapabilities.Discipline(),
            EffectHandlers.EXHAUSTION,CapabilityRegistry.Multiplicity.FIRST_PER_TYPE);
        registry.registerBuiltin("hunger_efficiency",new HungerCapabilities.Efficiency(),
            EffectHandlers.EXHAUSTION,CapabilityRegistry.Multiplicity.EACH);
    }
}
