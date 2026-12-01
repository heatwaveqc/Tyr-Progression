package io.github.heatwaveqc.tyr.progression.runtime;

import io.github.heatwaveqc.tyr.progression.data.PathRegistry;
import io.github.heatwaveqc.tyr.progression.foundation.CapabilityRegistry;
import io.github.heatwaveqc.tyr.progression.foundation.EffectIndex;
import io.github.heatwaveqc.tyr.progression.model.Definition;
import io.github.heatwaveqc.tyr.progression.state.Track;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import io.github.heatwaveqc.tyr.progression.core.ProgressionApi;
import io.github.heatwaveqc.tyr.progression.core.DamageMultiplierPolicy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Reusable built-in effect handlers. No Monk/Hunter ID is hard-coded here. */
public final class EffectRuntime {
    private EffectRuntime() {}
    public record Active(String id, Definition.Effect effect, int rank) implements CapabilityRegistry.RankedEffect {}

    public static List<Active> active(ServerPlayer player) {
        return resolve(player,PathRegistry.snapshot().effectIndex().all());
    }

    static List<Active> activeRoute(ServerPlayer player,PathRegistry.Snapshot snapshot,String route){
        return resolve(player,snapshot.effectIndex().route(route));
    }

    public static List<Active> activeType(ServerPlayer player,String type){
        return resolve(player,PathRegistry.snapshot().effectIndex().type(type));
    }

    // Compatibility for callers holding an explicit configuration map.
    static List<Active> active(ServerPlayer player,Map<String,Definition.Path> paths){
        return resolve(player,EffectIndex.build(paths,type->null).all());
    }

    private static List<Active> resolve(ServerPlayer player,List<EffectIndex.PathEffects> groups){
        List<Active> out=new ArrayList<>();
        for(var group:groups){
            var path=group.path();
            Track track=ProgressionApi.track(player,path.id());
            if(!track.joined()||!PathRegistry.eligible(player,path.id()))continue;
            for(var candidate:group.effects()){
                var skill=candidate.skill();
                var configured=candidate.effect();
                int rank=io.github.heatwaveqc.tyr.progression.core.ProgressionMath.effectRank(path,track,skill,configured);
                if(rank<1)continue;
                var effect=configured.atRank(rank);
                if(PathRegistry.activation(path.id(),skill.id())!=null&&
                    !"true".equals(effect.params().get("passive"))&&!SkillActivation.active(player,path.id(),skill.id()))continue;
                if(PathRegistry.effectEligible(player,path.id(),skill.id(),candidate.index())&&eligible(player,effect,track))
                    out.add(new Active(candidate.id(),effect,rank));
            }
        }
        return out;
    }

    /** Resolve only the requested effect type; ownership and conditions remain live. */
    public static boolean hasActive(ServerPlayer player,String type){
        return !activeType(player,type).isEmpty();
    }

    private static boolean eligible(ServerPlayer p, Definition.Effect effect, Track track) {
        String milestone = effect.params().get("requires_milestone");
        if (milestone != null && !track.completed(milestone)) return false;
        if ("true".equals(effect.params().get("requires_sprinting")) && !p.isSprinting()) return false;
        if ("true".equals(effect.params().get("requires_not_sneaking")) && p.isCrouching()) return false;
        if (effect.emptyHand() && !p.getMainHandItem().isEmpty()) return false;
        if (effect.unarmored() && !ClothingApi.isUnarmored(p)) return false;
        return true;
    }
    /** Compatibility entry points for existing path/admin/provider callers. */
    public static void reconcile(ServerPlayer player){AttributeRuntime.reconcile(player);}
    public static void login(PlayerEvent.PlayerLoggedInEvent event){AttributeRuntime.login(event);}
    public static void logout(ServerPlayer player){AttributeRuntime.logout(player);}

    private static boolean matchesDamageMultiplier(Definition.Effect fx,DamageSource source) {
        return fx.type().equals("damage_multiplier") && sourceMatches(fx.damageTag(),source)
            && (fx.selector().isEmpty() || fx.selector().equals("*")
                || source.getEntity() instanceof LivingEntity attacker && Selectors.entity(fx.selector(),attacker));
    }

    /** HIGHEST priority: reject genuine immunity before ordinary hurt observers.
     * Do not cancel arbitrary zero-valued events or alter physical landing.
     */
    public static void cancelImmuneDamage(LivingIncomingDamageEvent event) {
        if (event.isCanceled() || !(event.getEntity() instanceof ServerPlayer defender)) return;
        for (Active a : active(defender)) {
            Definition.Effect fx = a.effect();
            if (matchesDamageMultiplier(fx,event.getSource())
                && DamageMultiplierPolicy.immune(DamageMultiplierPolicy.factor(fx.amountPerRank(),a.rank()))) {
                event.setCanceled(true);
                return;
            }
        }
    }

    public static void incoming(LivingIncomingDamageEvent event) {
        if (event.getSource().getEntity() instanceof ServerPlayer attacker
            && event.getSource().getDirectEntity() == attacker) {
            double bonus = 0;
            for (Active a : active(attacker)) {
                Definition.Effect fx = a.effect();
                if (fx.type().equals("melee_bonus")
                    && io.github.heatwaveqc.tyr.progression.runtime.forms.FormCombatContext.attack(attacker,event.getEntity(),event.getSource(),fx)
                    && sourceMatches(fx.damageTag(),event.getSource())
                    && Selectors.entity(fx.selector(),event.getEntity())
                    && Selectors.item(fx.weapon(),attacker.getMainHandItem())) {
                    bonus += fx.amountPerRank() * a.rank();
                }
            }
            if (bonus > 0) event.setAmount((float) Math.min(1_000_000,event.getAmount() + bonus));
        }
        // Damage from a fired bow/crossbow uses the weapon captured by the arrow,
        // not whatever the player happens to hold when it lands.
        if (event.getSource().getEntity() instanceof ServerPlayer owner) {
            boolean melee = event.getSource().getDirectEntity() == owner;
            boolean arrow = event.getSource().getDirectEntity() instanceof AbstractArrow;
            ItemStack weapon = melee ? owner.getMainHandItem() :
                (arrow ? ((AbstractArrow) event.getSource().getDirectEntity()).getWeaponItem() : ItemStack.EMPTY);
            for (Active a : active(owner)) {
                Definition.Effect fx = a.effect();
                if (!fx.type().equals("damage_bonus")) continue;
                String delivery = fx.params().getOrDefault("delivery","melee");
                if (!io.github.heatwaveqc.tyr.progression.runtime.forms.FormCombatContext.attack(owner,event.getEntity(),event.getSource(),fx) ||
                    !sourceMatches(fx.damageTag(),event.getSource())) continue;
                if (!io.github.heatwaveqc.tyr.progression.runtime.forms.FormCombatContext.special(fx)&&
                    !(melee && (delivery.equals("melee") || delivery.equals("any")) ||
                      arrow && (delivery.equals("arrow") || delivery.equals("any")))) continue;
                if (Selectors.entity(fx.selector(),event.getEntity()) && Selectors.item(fx.weapon(),weapon)) {
                    double add = fx.amountPerRank() * a.rank();
                    if (add > 0) event.setAmount((float) Math.min(1000000,event.getAmount() + add));
                }
            }
        }
        if (event.getEntity() instanceof ServerPlayer defender) {
            // Avoid an incoming hit from a configured quarry group before armor reduction.
            // Source owner attribution handles arrows; environmental damage has no quarry.
            if (!event.isCanceled()) {
                double evasionChance = 0;
                boolean direct = DirectDodge.eligible(defender,event.getSource());
                for (Active a : active(defender)) {
                    Definition.Effect fx = a.effect();
                    if (("evasion".equals(fx.type()) && event.getSource().getEntity() instanceof LivingEntity attacker
                            && Selectors.entity(fx.selector(),attacker))
                        || ("direct_dodge".equals(fx.type()) && direct))
                        evasionChance = Math.min(0.75, evasionChance + fx.amountPerRank() * a.rank());
                }
                if (evasionChance > 0 && defender.getRandom().nextDouble() < evasionChance) {
                    event.setCanceled(true);
                    return;
                }
            }
            double multiplier = 1;
            for (Active a : active(defender)) {
                Definition.Effect fx = a.effect();
                if (matchesDamageMultiplier(fx,event.getSource())) {
                    multiplier *= DamageMultiplierPolicy.factor(fx.amountPerRank(),a.rank());
                }
            }
            // Recheck at the original handler in case a condition changed
            // during event dispatch; preserve the existing partial math.
            if (DamageMultiplierPolicy.immune(multiplier)) {
                event.setCanceled(true);
                return;
            }
            if (multiplier != 1) event.setAmount((float) Math.max(0,event.getAmount() * multiplier));
        }
    }
    /**
     * Increase progress through a vanilla bow draw or crossbow charge by configurable
     * fractional extra ticks. This is authoritative on the server: no item swapping,
     * arbitrary potion use, or client-originated charge claims can trigger it.
     * Example: 0.2 per rank => +20% per rank, +100% at rank five.
     */
    public static void useTick(ServerPlayer player, LivingEntityUseItemEvent.Tick event) {
        ItemStack used = event.getItem();
        if (!(used.getItem() instanceof BowItem) && !(used.getItem() instanceof CrossbowItem)) return;
        double bonusTicks = 0;
        for (Active a : active(player)) {
            Definition.Effect fx = a.effect();
            if ("fast_hands".equals(fx.type()) && Selectors.item(fx.weapon(),used))
                bonusTicks += fx.amountPerRank() * a.rank();
        }
        bonusTicks = Math.min(2.0,Math.max(0,bonusTicks)); // 3x total speed hard safety limit
        int extra = (int)Math.floor(bonusTicks);
        double fractional = bonusTicks - extra;
        if (player.tickCount % 20 < Math.round(fractional * 20)) extra++;
        if (extra > 0) event.setDuration(Math.max(1,event.getDuration() - extra));
    }

    public static boolean sourceMatches(String selector, DamageSource source) {
        if (selector.isEmpty() || selector.equals("*")) return true;
        String key = selector.startsWith("#") ? selector.substring(1) : selector;
        ResourceLocation id = ResourceLocation.parse(key);
        return selector.startsWith("#") ?
            source.is(TagKey.create(Registries.DAMAGE_TYPE,id)) :
            source.is(net.minecraft.resources.ResourceKey.create(Registries.DAMAGE_TYPE,id));
    }

    public static void breakSpeed(PlayerEvent.BreakSpeed event){HarvestRuntime.breakSpeed(event);}
    public static void harvest(PlayerEvent.HarvestCheck event){HarvestRuntime.harvest(event);}
    static int requiredTier(BlockState state){return HarvestRuntime.requiredTier(state);}

    /** Reusable bare-hand animal interaction: successful affection initiates vanilla love. */
    public static boolean animalFriendship(ServerPlayer player, PlayerInteractEvent.EntityInteract event) {
        if (event.getHand() != InteractionHand.MAIN_HAND || !player.getMainHandItem().isEmpty()
                || !(event.getTarget() instanceof Animal animal)) return false;
        // The original ability has two distinct uses: calm a revenge-targeting
        // passive animal, OR put an eligible adult into the normal breeding state.
        boolean calmed = animal.getTarget() == player;
        boolean breeds = animal.canFallInLove();
        if (!calmed && !breeds) return false;
        for (Active active : active(player)) {
            Definition.Effect fx = active.effect();
            if (!fx.type().equals("animal_friendship") || !Selectors.entity(fx.selector(),animal)) continue;
            if (calmed) animal.setTarget(null);
            if (breeds) animal.setInLove(player);
            event.setCancellationResult(InteractionResult.SUCCESS);
            event.setCanceled(true);
            ProgressionApi.record(player,Selectors.entityAction("animal_petted_unique",animal));
            ProgressionApi.record(player,Selectors.entityAction("animal_petted",animal));
            return true;
        }
        return false;
    }

    public static void tick(ServerPlayer player){EffectHandlers.tickRoute(player,EffectHandlers.GEAR_DURABILITY);}
}
