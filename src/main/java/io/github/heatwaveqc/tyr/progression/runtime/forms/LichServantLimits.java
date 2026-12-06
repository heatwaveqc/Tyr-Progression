package io.github.heatwaveqc.tyr.progression.runtime.forms;
import io.github.heatwaveqc.tyr.progression.foundation.LichSkillMath;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.core.registries.BuiltInRegistries;

/** Native undead summon-family limits and newly raised Ethereal lifetimes; no new spawn path. */
public final class LichServantLimits{
    private static final TagKey<EntityType<?>> WRAITHS=TagKey.create(Registries.ENTITY_TYPE,ResourceLocation.parse("goety:wraith_servants"));
    private static final ResourceLocation REAPER=ResourceLocation.parse("goety:reaper_servant");
    private static final TagKey<EntityType<?>> ZOMBIES=TagKey.create(Registries.ENTITY_TYPE,ResourceLocation.parse("goety:zombie_servants"));
    private static final TagKey<EntityType<?>> SKELETONS=TagKey.create(Registries.ENTITY_TYPE,ResourceLocation.parse("goety:skeleton_servants"));
    private LichServantLimits(){}
    private static int boosted(int limit,LivingEntity owner){
        if(!(owner instanceof ServerPlayer p)||!p.isAlive()||!LichEffects.pinned("goety","3.2.2")||!LichEffects.eligible(p))return limit;
        return LichSkillMath.servantLimit(limit,LichEffects.rate(p,"lich_servant_capacity"));
    }
    public static int spell(int limit,Object spell,LivingEntity owner){
        if(spell==null)return limit;
        String name=spell.getClass().getName();
        return LichSkillMath.undeadSummonSpell(name)?boosted(limit,owner):limit;
    }
    public static int ritual(int limit,LivingEntity owner,EntityType<?> type){
        return type!=null&&(type.is(ZOMBIES)||type.is(SKELETONS)||type.is(WRAITHS)||
            REAPER.equals(BuiltInRegistries.ENTITY_TYPE.getKey(type)))?boosted(limit,owner):limit;
    }
    /** Native finite lifetime at the actual new-corpse admission, never a remaining timer. */
    public static long raisedLifetime(long nativeTicks,ServerLevel level,Player summoner){
        if(!(summoner instanceof ServerPlayer p)||!p.isAlive()||p.level()!=level||
            !level.getServer().isSameThread()||!LichEffects.pinned("witchery_forbidden_magic","0.5.37")||
            !LichEffects.eligible(p))return nativeTicks;
        return LichSkillMath.servantLifetime(nativeTicks,LichEffects.rate(p,"lich_servant_lifetime"));
    }
}
