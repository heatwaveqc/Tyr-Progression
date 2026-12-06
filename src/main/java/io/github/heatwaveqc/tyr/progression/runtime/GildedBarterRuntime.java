package io.github.heatwaveqc.tyr.progression.runtime;

import io.github.heatwaveqc.tyr.library.scope.InvocationScope;
import io.github.heatwaveqc.tyr.progression.foundation.PiglinBarterPolicy;
import java.util.*;
import java.util.function.Supplier;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.piglin.AbstractPiglin;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/** Native barter boundaries with Relics-style proximity blessings, no dropped-item ownership tracking. */
public final class GildedBarterRuntime {
    private GildedBarterRuntime(){}
    private static final class Completion {
        final Piglin piglin;final boolean paidBarter;int remaining=64;
        final PiglinBarterPolicy.RewardAttempt attempt=new PiglinBarterPolicy.RewardAttempt();
        Completion(Piglin piglin,boolean paidBarter){this.piglin=piglin;this.paidBarter=paidBarter;}
    }
    private static final InvocationScope<Completion> COMPLETING=new InvocationScope<>();
    private static boolean usable(ServerPlayer p){
        return p.isAlive()&&!p.isCreative()&&!p.isSpectator()&&!NewbieMode.isNewbie(p);
    }
    private static double rate(ServerPlayer p,String type){
        return ActiveEffects.type(p,type).stream().mapToDouble(a->a.effect().amountPerRank()*a.rank()).sum();
    }
    /** Reuse the same native sensor memory as Relics 0.12.9; no entity search or payer inference. */
    private static ServerPlayer nearestVisible(Piglin piglin){
        if(piglin.level().isClientSide()||piglin.isBaby())return null;
        var visible=piglin.getBrain().getMemory(MemoryModuleType.NEAREST_VISIBLE_PLAYER).orElse(null);
        return visible instanceof ServerPlayer p&&p.level()==piglin.level()&&usable(p)?p:null;
    }
    public static InteractionResult handPayment(Piglin piglin,Player player,InteractionHand hand,Supplier<InteractionResult> original){
        if(piglin.level().isClientSide()||!(player instanceof ServerPlayer p)||!usable(p)||piglin.isBaby())return original.get();
        ItemStack input=p.getItemInHand(hand);
        if(!input.is(Items.GOLD_INGOT))return original.get();
        ItemStack expected=input.copy(),previous=piglin.getOffhandItem();
        int before=input.getCount();
        InteractionResult result=original.get();
        if(result.consumesAction()){
            ItemStack remaining=p.getItemInHand(hand);
            int left=remaining.isEmpty()?0:ItemStack.isSameItemSameComponents(expected,remaining)?remaining.getCount():before;
            accept(piglin,expected,previous,before-left);
        }
        return result;
    }
    public static void droppedPayment(Piglin piglin,ItemEntity item,Runnable original){
        // Native accepted gold, including mixed or dispenser-dropped stacks.
        if(piglin.level().isClientSide()||piglin.isBaby()||!item.getItem().is(Items.GOLD_INGOT)){
            original.run();return;
        }
        ItemStack expected=item.getItem().copy(),previous=piglin.getOffhandItem();
        int before=expected.getCount();
        original.run();
        ItemStack remaining=item.getItem();
        int left=item.isRemoved()||remaining.isEmpty()?0:ItemStack.isSameItemSameComponents(expected,remaining)?remaining.getCount():before;
        accept(piglin,expected,previous,before-left);
    }
    private static void accept(Piglin piglin,ItemStack expected,ItemStack previous,int paid){
        ItemStack held=piglin.getOffhandItem();
        var brain=piglin.getBrain();
        if(held==previous||!held.is(Items.GOLD_INGOT)||
           !PiglinBarterPolicy.accepted(paid,held.getCount(),ItemStack.isSameItemSameComponents(expected,held),
                brain.hasMemoryValue(MemoryModuleType.ADMIRING_ITEM)))return;
        ServerPlayer p=nearestVisible(piglin);
        if(p==null)return;
        double speed=rate(p,"piglin_barter_speed");
        if(speed<=0)return;
        long old=brain.getTimeUntilExpiry(MemoryModuleType.ADMIRING_ITEM);
        long next=PiglinBarterPolicy.shortened(old,speed);
        if(next!=old)brain.setMemoryWithExpiry(MemoryModuleType.ADMIRING_ITEM,true,next);
        // No persistent attribution: rewards sample live nearest-visible eligibility separately.
    }
    public static void complete(Piglin piglin,boolean barter,Runnable original){
        // Native stopHoldingOffHandItem owns consumption and the genuine response.
        // Canceled/angry returns, babies, noncurrency and client calls cannot earn bonus rolls.
        boolean paidBarter=!piglin.level().isClientSide()&&barter&&!piglin.isBaby()&&piglin.getOffhandItem().is(Items.GOLD_INGOT);
        COMPLETING.run(new Completion(piglin,paidBarter),original);
    }
    public static List<ItemStack> reward(Piglin piglin,Player recipient,List<ItemStack> original,Supplier<List<ItemStack>> nativeRoll){
        Completion frame=COMPLETING.current();
        if(frame==null||frame.piglin!=piglin||!frame.paidBarter||original.stream().allMatch(ItemStack::isEmpty))return original;
        ServerPlayer p=nearestVisible(piglin);
        if(p==null)return original;
        // Bless the native delivery; do not reroute rewards or multiply provider progression.
        double exploding=rate(p,"piglin_barter_exploding");
        if(exploding>0){
            int count=PiglinBarterPolicy.exploding(exploding,frame.remaining,ThreadLocalRandom.current()::nextDouble);
            frame.remaining-=count;
            if(count==0)return original;
            var result=new ArrayList<>(original);
            for(int i=0;i<count;i++)result.addAll(nativeRoll.get());
            return result;
        }
        if(frame.attempt.attempted())return original;
        var rules=ActiveEffects.type(p,"piglin_barter_common_bonus");
        for(ItemStack item:original){
            if(item.isEmpty())continue;
            double chance=rules.stream().filter(a->Selectors.item(a.effect().selector(),item))
                .mapToDouble(a->a.effect().amountPerRank()*a.rank()).sum();
            if(chance<=0)continue;
            // Separate sample preserves other providers' player/piglin RNG sequence.
            if(!frame.attempt.claim(true,chance,ThreadLocalRandom.current().nextDouble()))return original;
            var result=new ArrayList<>(original);
            result.add(item.copyWithCount(1));
            return result;
        }
        return original;
    }
    public static double warbandFactor(ServerPlayer p,LivingIncomingDamageEvent event){
        if(!usable(p)||p.level().dimension()!=Level.NETHER)return 1;
        double amount=rate(p,"piglin_warband");
        if(amount<=0)return 1;
        var source=event.getSource();
        if(!(source.getEntity() instanceof LivingEntity attacker)||attacker==p||source.getDirectEntity()!=attacker||
           source.is(DamageTypeTags.IS_FIRE)||source.is(DamageTypeTags.IS_EXPLOSION)||
           source.is(DamageTypeTags.BYPASSES_ARMOR)||source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)||
           !(source.is(DamageTypes.PLAYER_ATTACK)||source.is(DamageTypes.MOB_ATTACK)||source.is(DamageTypes.MOB_ATTACK_NO_AGGRO)))return 1;
        int calm=0;
        for(var ally:p.serverLevel().getEntitiesOfClass(AbstractPiglin.class,p.getBoundingBox().inflate(8),a->
            a.isAlive()&&!a.isBaby()&&(a.getType()==EntityType.PIGLIN||a.getType()==EntityType.PIGLIN_BRUTE)&&
            a.distanceToSqr(p)<=64&&a.getTarget()==null&&!a.getBrain().hasMemoryValue(MemoryModuleType.ANGRY_AT)&&
            !a.getBrain().hasMemoryValue(MemoryModuleType.ATTACK_TARGET)&&!a.getBrain().hasMemoryValue(MemoryModuleType.AVOID_TARGET)&&
            !ClassAbilities.isRecentRetaliation(a,p))){
            if(++calm>=2)return 1-Math.min(.95,amount);
        }
        return 1;
    }
}
