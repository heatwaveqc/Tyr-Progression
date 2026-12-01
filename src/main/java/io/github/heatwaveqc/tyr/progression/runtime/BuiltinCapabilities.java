package io.github.heatwaveqc.tyr.progression.runtime;

import io.github.heatwaveqc.tyr.progression.foundation.CapabilityRegistry;
import io.github.heatwaveqc.tyr.progression.runtime.capabilities.WaterBreathingCapability;

/** Engine composition root: adding a capability changes registration, not dispatch. */
final class BuiltinCapabilities {
    private BuiltinCapabilities() {}

    static void registerAll(CapabilityRegistry<EffectHandlers.Handler> registry) {
        registry.registerBuiltin("water_breathing",new WaterBreathingCapability(),
            EffectHandlers.BEFORE_PURIFICATION,CapabilityRegistry.Multiplicity.FIRST_PER_TYPE);
    }
}
