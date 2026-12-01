package io.github.heatwaveqc.tyr.progression.runtime;

import io.github.heatwaveqc.tyr.progression.core.ProgressionApi;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

/**
 * Computes virtual vanilla loot-enchantment levels for native loot contexts
 * and the legacy formula fallback. Never alters held ItemStacks or rolls loot.
 */
public final class NativeLootBonuses {
    private NativeLootBonuses() {}

    public static int monkFortune(ServerPlayer player, LootContext context) {
        if (player.isCreative() || player.isSpectator()
                || context.getParamOrNull(LootContextParams.THIS_ENTITY) != player)
            return 0;

        ItemStack tool = context.getParamOrNull(LootContextParams.TOOL);
        BlockState block = context.getParamOrNull(LootContextParams.BLOCK_STATE);
        // Only the player's actual empty fist; no doubling Fortune on equipped tools.
        if (tool == null || block == null || NativeHarvest.silkContext(player,tool)
                || tool.is(net.minecraft.world.item.Items.SHEARS)
                || (!tool.isEmpty()&&!NativeHarvest.virtualContext(player,tool))
                || !player.getMainHandItem().isEmpty())
            return 0;
        if (!HarvestAbilities.canHarvestBarehand(player, block)) return 0;
        return legacyBarehandFortune(player);
    }

    private static int legacyBarehandFortune(ServerPlayer player) {
        if (!ClassAbilities.unlocked(player, "treasure_hand")) return 0;
        return LootBonusMath.monkFortune(1, 0,
                "fortune".equals(ProgressionApi.mode(player,
                        "tyr_progression:treasure_mode", "fortune")), true);
    }

    public static int hunterLooting(ServerPlayer player, LootContext context) {
        if (player.isCreative() || player.isSpectator()) return 0;
        if (!(context.getParamOrNull(LootContextParams.THIS_ENTITY) instanceof LivingEntity victim))
            return 0;
        DamageSource source = context.getParamOrNull(LootContextParams.DAMAGE_SOURCE);
        // The killer must really be this player. Projectile kills qualify;
        // spawners, simulated loot, other players and unrelated damage do not.
        if (source == null || source.getEntity() != player) return 0;
        return HunterExperience.favoredLootingBonus(player, victim);
    }
    /** Called only by the exact native barehand loot scope, before any loot
     * predicates run. Selectors see the real empty fist, not its carrier. */
    static int barehandFortune(ServerPlayer player,BlockState block){
        if(!ToolForms.usable(player)||!HarvestAbilities.canHarvestBarehand(player,block))return 0;
        return legacyBarehandFortune(player)+configuredFortuneForTool(player,block,ItemStack.EMPTY);
    }

    /** Legacy formula fallback for contexts not materialized by NativeHarvest. */
    public static int configuredFortune(ServerPlayer player,LootContext context){
        if(player.isCreative()||player.isSpectator()||NewbieMode.isNewbie(player)||
            context.getParamOrNull(LootContextParams.THIS_ENTITY)!=player)return 0;
        var tool=context.getParamOrNull(LootContextParams.TOOL);
        var block=context.getParamOrNull(LootContextParams.BLOCK_STATE);
        if(tool==null||block==null||context.getParamOrNull(LootContextParams.BLOCK_ENTITY)!=null)return 0;
        if(NativeHarvest.silkContext(player,tool))return 0;
        // Virtual material stacks represent a genuine fist, not a held tool.
        // Shears are a distinct loot mode and do not receive the fist Fortune bonus.
        if(NativeHarvest.virtualContext(player,tool)){
            if(tool.is(net.minecraft.world.item.Items.SHEARS))return 0;
            tool=ItemStack.EMPTY;
        }
        // A fist cannot become a higher-tier harvester through Fortune alone.
        if(tool.isEmpty()&&!HarvestAbilities.canHarvestBarehand(player,block))return 0;
        return configuredFortuneForTool(player,block,tool);
    }
    private static int configuredFortuneForTool(ServerPlayer player,BlockState block,ItemStack tool){
        double total=0;int cap=8;
        for(var a:EffectRuntime.active(player)){
            var fx=a.effect();
            if(fx.type().equals("virtual_fortune")&&(!fx.emptyHand()||tool.isEmpty())&&
                (!fx.params().containsKey("mode_key")||fx.params().get("mode_value").equals(
                    ProgressionApi.mode(player,fx.params().get("mode_key"),"")))&&
                Selectors.block(fx.selector(),block)&&Selectors.item(fx.weapon(),tool)){
                total+=fx.amountPerRank()*a.rank();cap=Math.max(cap,io.github.heatwaveqc.tyr.progression.data.MechanicalSpec.integer(fx.params(),"max_total",8,1,32));
            }
        }
        return io.github.heatwaveqc.tyr.progression.foundation.UtilityMath.virtualLevel(total,cap);
    }
    public static int configuredLooting(ServerPlayer player,LootContext context){
        if(player.isCreative()||player.isSpectator()||NewbieMode.isNewbie(player)||
            !(context.getParamOrNull(LootContextParams.THIS_ENTITY) instanceof LivingEntity victim))return 0;
        var source=context.getParamOrNull(LootContextParams.DAMAGE_SOURCE);
        if(source==null||source.getEntity()!=player||victim instanceof net.minecraft.world.entity.player.Player)return 0;
        boolean direct=source.getDirectEntity()==player;
        var tool=direct?player.getMainHandItem():source.getDirectEntity() instanceof net.minecraft.world.entity.projectile.AbstractArrow arrow?arrow.getWeaponItem():null;
        if(tool==null)return 0;
        double total=0;int cap=8;
        for(var a:EffectRuntime.active(player)){
            var fx=a.effect();
            if(fx.type().equals("virtual_looting")&&(!fx.emptyHand()||direct&&tool.isEmpty())&&
                Selectors.entity(fx.selector(),victim)&&Selectors.item(fx.weapon(),tool)&&EffectRuntime.sourceMatches(fx.damageTag(),source))
                {total+=fx.amountPerRank()*a.rank();cap=Math.max(cap,io.github.heatwaveqc.tyr.progression.data.MechanicalSpec.integer(fx.params(),"max_total",8,1,32));}
        }
        return io.github.heatwaveqc.tyr.progression.foundation.UtilityMath.virtualLevel(total,cap);
    }
}
