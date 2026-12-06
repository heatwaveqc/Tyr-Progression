package io.github.heatwaveqc.tyr.progression.runtime.forms;

import io.github.heatwaveqc.tyr.progression.foundation.LichSkillMath;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.MxpReflect;
import io.github.heatwaveqc.tyr.progression.runtime.EffectRuntime;
import io.github.heatwaveqc.tyr.progression.runtime.Selectors;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/** Live native ownership checks at combat boundaries; no saved buffs or world scan. */
public final class LichServantEffects {
    private static final String OWNED="com.Polarice3.Goety.api.entities.IOwned";
    private static final TagKey<EntityType<?>> UNDEAD=TagKey.create(Registries.ENTITY_TYPE,ResourceLocation.parse("minecraft:undead"));
    private LichServantEffects(){}
    private static final String ETHEREAL="dev.sterner.witchery_forbidden_magic.feature.necromancy.EtherealEntityAttachment";
    static ServerPlayer owner(Entity entity){
        if(!(entity instanceof Mob mob)||!mob.isAlive())return null;
        return nativeOwner(mob);
    }
    /** Only used at the actual cancellable death boundary; ordinary callers still require a live servant. */
    static ServerPlayer dyingOwner(Mob mob){
        return mob.isDeadOrDying()&&!mob.isRemoved()?nativeOwner(mob):null;
    }
    private static ServerPlayer nativeOwner(Mob mob){
        if(!(mob.level() instanceof net.minecraft.server.level.ServerLevel level)||
            level.getServer()==null||!level.getServer().isSameThread())return null;
        ServerPlayer ethereal=etherealOwner(mob,level);
        ServerPlayer goety=goetyOwner(mob);
        if(ethereal!=null&&goety!=null&&ethereal!=goety)return null;
        ServerPlayer p=ethereal!=null?ethereal:goety;
        return p!=null&&p.isAlive()&&p.level()==level&&LichEffects.eligible(p)?p:null;
    }
    private static ServerPlayer goetyOwner(Mob mob){
        if(!LichEffects.pinned("goety","3.2.2")||!mob.getType().is(UNDEAD))return null;
        try{
            if(!Class.forName(OWNED).isInstance(mob))return null;
            Object player=MxpReflect.call(mob,"getTrueOwner");
            Object id=MxpReflect.call(mob,"getOwnerId");
            return player instanceof ServerPlayer p&&p.getUUID().equals(id)&&
                Boolean.FALSE.equals(MxpReflect.call(mob,"isHostile"))?p:null;
        }catch(ClassNotFoundException|RuntimeException|LinkageError e){return null;}
    }
    /** A native raised corpse is undead by its Ethereal state, not necessarily its original mob tag. */
    private static ServerPlayer etherealOwner(Mob mob,net.minecraft.server.level.ServerLevel level){
        if(!LichEffects.pinned("witchery_forbidden_magic","0.5.37"))return null;
        Object data=MxpReflect.staticCall(ETHEREAL,"getData",mob);
        if(!Boolean.TRUE.equals(MxpReflect.call(data,"isEthereal"))||
            !(MxpReflect.call(data,"getOwnerUUID") instanceof java.util.UUID id)||
            !(MxpReflect.call(data,"getSummonTime") instanceof Long born)||
            !(MxpReflect.call(data,"getMaxLifeTime") instanceof Long lifetime))return null;
        // Match NecroHandler's native expiry; never extend or recreate a servant.
        long now=level.getGameTime();
        if(born>now||born<0||lifetime>0&&now-born>=lifetime)return null;
        return level.getPlayerByUUID(id) instanceof ServerPlayer p?p:null;
    }
    static double rate(ServerPlayer p,String type,Mob mob){
        double result=0;
        for(var a:EffectRuntime.active(p)){
            var fx=a.effect();
            if(fx.type().equals(type)&&Selectors.entity(fx.selector(),mob))result+=fx.amountPerRank()*a.rank();
        }
        return Double.isFinite(result)?Math.max(0,result):0;
    }
    /** One native combat death attempt, not expiry/discard or a replacement entity. */
    public static void deathless(net.neoforged.neoforge.event.entity.living.LivingDeathEvent e){
        if(e.isCanceled()||!(e.getEntity() instanceof Mob servant)||!servant.isDeadOrDying()||
            servant.isRemoved()||e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)||
            e.getSource().is(net.minecraft.world.damagesource.DamageTypes.GENERIC_KILL)||
            e.getSource().is(net.minecraft.world.damagesource.DamageTypes.FELL_OUT_OF_WORLD)||
            !(e.getSource().getEntity() instanceof LivingEntity attacker)||attacker==servant||
            attacker.level()!=servant.level())return;
        ServerPlayer master=dyingOwner(servant);
        if(master==null||!LichEffects.goety(master)||!LichEffects.forbidden(master)||
            attacker==master||master.isAlliedTo(attacker)||servant.isAlliedTo(attacker)||owner(attacker)==master)return;
        double chance=rate(master,"lich_servant_resurrection",servant);
        float hp=(float)io.github.heatwaveqc.tyr.progression.foundation.LethalRescuePolicy.health(servant.getMaxHealth(),.5);
        if(hp<=0||chance<=0||!io.github.heatwaveqc.tyr.progression.foundation.ServantResurrectionPolicy.roll(chance,servant.getRandom().nextDouble()))return;
        servant.setHealth(hp);
        if(servant.isAlive())e.setCanceled(true);
    }
    /** Only called by the two native death/drop admission predicates with the actual fatal actor. */
    public static double harvestChance(Mob servant,LivingEntity victim){
        if(victim.isAlive()||victim==servant||victim instanceof net.minecraft.world.entity.player.Player||
            victim.level()!=servant.level()||victim instanceof net.minecraft.world.entity.OwnableEntity owned&&owned.getOwnerUUID()!=null)return 0;
        ServerPlayer master=owner(servant);
        if(master==null||master instanceof net.neoforged.neoforge.common.util.FakePlayer||
            !LichEffects.goety(master)||!LichEffects.forbidden(master)||master.isAlliedTo(victim)||servant.isAlliedTo(victim))return 0;
        // Exclude our native servants even at zero health, when the ordinary live probe rejects them.
        if(victim instanceof Mob mob&&(goetyOwner(mob)==master||
            etherealOwner(mob,master.serverLevel())==master))return 0;
        return io.github.heatwaveqc.tyr.progression.foundation.SoulHarvestPolicy.servantChance(
            rate(master,io.github.heatwaveqc.tyr.progression.foundation.SoulHarvestPolicy.SERVANT,servant));
    }
    /** Early cancellation of the master's verified offensive area spell, not ordinary friendly fire. */
    public static void cancelOwnAreaSpell(LivingIncomingDamageEvent e){
        if(e.isCanceled()||!(e.getEntity() instanceof Mob servant)||e.getAmount()<=0||
            e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY))return;
        var kind=ServantAreaDamage.kind(e.getSource());
        if(!kind.spell())return;
        ServerPlayer master=owner(servant);
        if(master==null||master instanceof net.neoforged.neoforge.common.util.FakePlayer||
            !LichEffects.goety(master)||!LichEffects.forbidden(master))return;
        if(e.getSource().getEntity()==master&&rate(master,"lich_servant_own_area_immunity",servant)>0)
            e.setCanceled(true);
    }
    /** Ranked area resistance stacks multiplicatively with ordinary servant protection. */
    public static void areaResistance(LivingIncomingDamageEvent e){
        if(e.isCanceled()||!(e.getEntity() instanceof Mob servant)||e.getAmount()<=0||
            e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)||!ServantAreaDamage.kind(e.getSource()).area())return;
        ServerPlayer master=owner(servant);
        if(master==null||master instanceof net.neoforged.neoforge.common.util.FakePlayer||
            !LichEffects.goety(master)||!LichEffects.forbidden(master))return;
        double resistance=rate(master,"lich_servant_area_resistance",servant);
        if(resistance>0)e.setAmount(io.github.heatwaveqc.tyr.progression.foundation.ServantAreaPolicy.reduce(e.getAmount(),resistance));
    }
    public static void incoming(LivingIncomingDamageEvent e){
        if(e.isCanceled()||e.getAmount()<=0||e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY))return;
        Entity attacker=e.getSource().getEntity();LivingEntity target=e.getEntity();
        double attack=0,defense=0;
        ServerPlayer master=owner(attacker);
        if(master!=null&&attacker instanceof Mob servant&&target!=master&&target!=attacker&&
            !master.isAlliedTo(target)&&owner(target)!=master)
            attack=rate(master,"lich_servant_damage",servant);
        ServerPlayer protector=owner(target);
        if(protector!=null&&target instanceof Mob servant&&attacker!=null&&attacker!=protector&&attacker!=target&&owner(attacker)!=protector)
            defense=rate(protector,"lich_servant_protection",servant);
        if(attack>0||defense>0)e.setAmount(LichSkillMath.damage(e.getAmount(),attack,defense));
    }
    /** Native loot evaluation only: require the actual fatal actor and existing live owner proof. */
    public static int looting(LivingEntity attacker,net.minecraft.world.level.storage.loot.LootContext context){
        if(!(attacker instanceof Mob servant))return 0;
        var source=context.getParamOrNull(net.minecraft.world.level.storage.loot.parameters.LootContextParams.DAMAGE_SOURCE);
        if(source==null||source.getEntity()!=servant||
            !(context.getParamOrNull(net.minecraft.world.level.storage.loot.parameters.LootContextParams.THIS_ENTITY) instanceof LivingEntity victim)||
            victim.isAlive()||victim==servant||victim instanceof net.minecraft.world.entity.player.Player||
            victim.level()!=servant.level())return 0;
        ServerPlayer master=owner(servant);
        if(master==null||!LichEffects.goety(master)||!LichEffects.forbidden(master)||master.isAlliedTo(victim))return 0;
        // Dead victims cannot pass owner(); check native underlying allegiance instead.
        if(victim instanceof Mob mob&&(goetyOwner(mob)==master||etherealOwner(mob,master.serverLevel())==master))return 0;
        return io.github.heatwaveqc.tyr.progression.foundation.UndeadDominionPolicy.looting(rate(master,"lich_servant_looting",servant));
    }
}
