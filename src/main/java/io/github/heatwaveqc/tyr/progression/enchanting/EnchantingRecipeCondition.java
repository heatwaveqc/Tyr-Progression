package io.github.heatwaveqc.tyr.progression.enchanting;

import com.mojang.serialization.MapCodec;
import io.github.heatwaveqc.tyr.progression.enchanting.runtime.enchanting.EnchantingFeatureGate;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.conditions.ICondition;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** The codec is always registered; the recipe is available only when the same
 * exact provider predicate permits the native ability and menu registration. */
public final class EnchantingRecipeCondition implements ICondition {
    public static final MapCodec<EnchantingRecipeCondition> CODEC =
        MapCodec.unit(new EnchantingRecipeCondition());
    private static final DeferredRegister<MapCodec<? extends ICondition>> CONDITIONS =
        DeferredRegister.create(NeoForgeRegistries.Keys.CONDITION_CODECS,"tyr_progression");
    static { CONDITIONS.register("enchanting_available",()->CODEC); }
    private EnchantingRecipeCondition(){}
    public static void register(IEventBus bus){ CONDITIONS.register(bus); }
    @Override public boolean test(IContext context){return EnchantingFeatureGate.enabled();}
    @Override public MapCodec<? extends ICondition> codec(){return CODEC;}
}
