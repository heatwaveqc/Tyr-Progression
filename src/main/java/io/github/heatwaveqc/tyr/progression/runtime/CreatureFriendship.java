package io.github.heatwaveqc.tyr.progression.runtime;

import java.util.UUID;
import io.github.heatwaveqc.tyr.progression.foundation.FriendshipMemory;
import io.github.heatwaveqc.tyr.progression.mixin.CreeperFuseAccess;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.MxpPlayerPolicy;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.monster.Creeper;
import net.neoforged.neoforge.common.util.FakePlayer;

/** Permanent personal non-aggression, not pet ownership or faction neutrality. */
public final class CreatureFriendship {
    private CreatureFriendship(){}
    private static final String FRIENDS="tyr_progression:personal_friends";
    private static boolean knownFriend(Mob mob,UUID player){
        var data=mob.getPersistentData();
        if(!data.contains(FRIENDS,Tag.TAG_COMPOUND))return false;
        var friends=data.getCompound(FRIENDS);
        return FriendshipMemory.contains(player,friends::getBoolean);
    }
    private static void remember(Mob mob,UUID player){
        var data=mob.getPersistentData();
        var friends=data.getCompound(FRIENDS);
        FriendshipMemory.remember(player,key->friends.putBoolean(key,true));
        data.put(FRIENDS,friends);
    }
    private static boolean legacy(Mob mob){
        return mob instanceof Creeper&&mob.getPersistentData().getBoolean("tyr_progression:pacified");
    }
    private static boolean remembers(Mob mob,UUID player){
        return player!=null&&(legacy(mob)||knownFriend(mob,player));
    }
    public static boolean protects(Mob mob,LivingEntity target){
        return target instanceof ServerPlayer p&&remembers(mob,p.getUUID());
    }
    /** Existing Creeper subclass check is sufficient for all Overhaul variants. */
    public static boolean kiss(ServerPlayer p,Creeper creeper){
        if(!MxpPlayerPolicy.eligible(p)||p instanceof FakePlayer||!p.isAlive()||NewbieMode.isNewbie(p)
            ||!p.getMainHandItem().isEmpty()||!creeper.isAlive()
            ||creeper.level()!=p.serverLevel()||!p.canInteractWithEntity(creeper,0))return false;
        remember(creeper,p.getUUID());
        calm(creeper);
        return knownFriend(creeper,p.getUUID());
    }
    private static void calm(Mob mob){
        if(mob instanceof NeutralMob neutral)neutral.stopBeingAngry();
        mob.setTarget(null);
        mob.setAggressive(false);
        mob.getNavigation().stop();
        if(mob instanceof Creeper creeper){
            creeper.getEntityData().set(CreeperFuseAccess.tyr$ignitedData(),false);
            creeper.setSwellDir(-1);
            // Reset vanilla counters; subclass-private counters decay via native
            // negative swell direction. Do not force a permanent ignition ban.
            var fuse=(CreeperFuseAccess)creeper;
            fuse.tyr$setSwell(0);
            fuse.tyr$setOldSwell(0);
        }
    }
    /** Reuse existing bounded mob tick, independent of current friend Path. */
    public static void reconcile(Mob mob){
        if(!(mob.level() instanceof ServerLevel)||!mob.isAlive())return;
        var target=mob.getTarget();
        if(target!=null){
            if(protects(mob,target))calm(mob);
            return; // Preserve native aggression toward unrelated entities.
        }
        if(mob instanceof NeutralMob neutral){
            UUID anger=neutral.getPersistentAngerTarget();
            // Only known player UUIDs match individual friendship. Legacy
            // global flags are applied to actual player targets, not all UUIDs.
            if(anger!=null&&knownFriend(mob,anger))calm(mob);
        }
    }
}
