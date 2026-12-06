package io.github.heatwaveqc.tyr.progression.runtime.forms;

import io.github.heatwaveqc.tyr.library.compat.TickObservationCache;
import io.github.heatwaveqc.tyr.progression.foundation.GraveMagiPolicy;
import io.github.heatwaveqc.tyr.progression.runtime.EffectRuntime;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/** Native single-target projectiles, not impersonated player casts. Live dual Lichdom and ownership
 * are required both to launch and to settle; the existing native damage source owns kill attribution. */
public final class GraveMagiRuntime {
    private static final String EFFECT = "archlich_grave_magi";
    private static final String PREFIX = "com.Polarice3.Goety.common.entities.projectiles.";
    private static final String SOUL = PREFIX + "SoulBolt", ICE = PREFIX + "IceSpike";
    private static final String NEXT = "tyr_progression.grave_magi_next";
    private static final String MASTER = "tyr_progression.grave_magi_master";
    private static final String TARGET = "tyr_progression.grave_magi_target";
    private static final String EXPIRES = "tyr_progression.grave_magi_expires";
    private static final TickObservationCache<ResourceKey<Level>,Boolean> ACTIVE = new TickObservationCache<>();
    private GraveMagiRuntime() {}
    public static void register() {
        NeoForge.EVENT_BUS.addListener(GraveMagiRuntime::tick);
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, GraveMagiRuntime::impact);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, GraveMagiRuntime::incoming);
        NeoForge.EVENT_BUS.addListener(GraveMagiRuntime::stopped);
    }
    private static void stopped(ServerStoppedEvent ignored) { ACTIVE.clear(); }
    private static boolean pinned() {
        return ModList.get().getModContainerById("goety")
            .filter(c -> "3.2.3".equals(c.getModInfo().getVersion().toString())).isPresent();
    }
    private static boolean dual(ServerPlayer p) {
        return p != null && p.isAlive() && LichEffects.eligible(p) && LichEffects.goety(p) && LichEffects.forbidden(p);
    }
    private static boolean marked(Projectile p) {
        String name = p.getClass().getName();
        return (SOUL.equals(name) || ICE.equals(name)) && p.getPersistentData().hasUUID(MASTER);
    }
    private static boolean enemy(Mob servant, ServerPlayer master, LivingEntity target) {
        return master != null && target != null && target.isAlive() && target instanceof Enemy && target != servant
            && target != master && target.level() == servant.level() && !servant.isAlliedTo(target)
            && !master.isAlliedTo(target) && LichServantEffects.owner(target) != master
            && servant.canAttack(target);
    }
    private static double rate(Mob servant, ServerPlayer master) {
        return dual(master) ? LichServantEffects.rate(master, EFFECT, servant) : 0;
    }
    private static boolean hasActive(ServerLevel level) {
        return ACTIVE.observe(level.dimension(), level, level.getGameTime(), () -> pinned() &&
            level.players().stream().anyMatch(p -> dual(p) && EffectRuntime.hasActive(p,EFFECT)));
    }
    private static void tick(EntityTickEvent.Post event) {
        if (!(event.getEntity().level() instanceof ServerLevel level) || !level.getServer().isSameThread()) return;
        if (event.getEntity() instanceof Projectile projectile && marked(projectile)) {
            if (!validFlight(projectile,level)) projectile.discard();
            return;
        }
        if (!(event.getEntity() instanceof Mob servant) || !servant.isAlive()
            || Math.floorMod(servant.tickCount,20) != Math.floorMod(servant.getId(),20)) return;
        LivingEntity target = servant.getTarget();
        if (target == null || !GraveMagiPolicy.inRange(servant.distanceToSqr(target))
            || !hasActive(level) || !servant.getSensing().hasLineOfSight(target)) return;
        CompoundTag state = servant.getPersistentData();
        long now = level.getGameTime();
        if (!GraveMagiPolicy.ready(now,state.getLong(NEXT))) return;
        ServerPlayer master = LichServantEffects.owner(servant);
        if (!GraveMagiPolicy.active(rate(servant,master)) || !enemy(servant,master,target)) return;
        // Reserve even on native spawn failure to prevent per-tick exception/reentry storms.
        state.putLong(NEXT,GraveMagiPolicy.deadline(now));
        launch(level,servant,master,target,GraveMagiPolicy.spell(servant.getRandom().nextBoolean()));
    }
    private static void launch(ServerLevel level, Mob servant, ServerPlayer master, LivingEntity target, GraveMagiPolicy.Spell spell) {
        Vec3 eye = servant.getEyePosition();
        Vec3 direction = target.getBoundingBox().getCenter().subtract(eye).normalize();
        if (direction.lengthSqr() < 0.5) return;
        try {
            Projectile projectile;
            if (spell == GraveMagiPolicy.Spell.SOUL_BOLT) {
                // Native SpellResult constructs SoulBolt with direction, then sets the actual caster.
                Vec3 start = eye.add(direction.scale(0.5));
                projectile = (Projectile)Class.forName(SOUL).getConstructor(double.class,double.class,double.class,
                    double.class,double.class,double.class,Level.class)
                    .newInstance(start.x,start.y,start.z,direction.x,direction.y,direction.z,level);
            } else {
                projectile = (Projectile)Class.forName(ICE).getConstructor(LivingEntity.class,Level.class).newInstance(servant,level);
                projectile.shoot(direction.x,direction.y,direction.z,1.5f,0);
                if (projectile instanceof AbstractArrow arrow) arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
            }
            projectile.setOwner(servant);
            CompoundTag data = projectile.getPersistentData();
            data.putUUID(MASTER,master.getUUID());
            data.putUUID(TARGET,target.getUUID());
            data.putLong(EXPIRES,GraveMagiPolicy.deadline(level.getGameTime()));
            level.addFreshEntity(projectile);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError ignored) {
            // Missing/changed optional native ABI: no synthetic spell or fallback owner impersonation.
        }
    }
    private static boolean validFlight(Projectile projectile, ServerLevel level) {
        CompoundTag data = projectile.getPersistentData();
        long now = level.getGameTime(), expires = data.getLong(EXPIRES);
        if (!pinned() || !data.hasUUID(TARGET) || expires <= now || expires - now > GraveMagiPolicy.MAX_FLIGHT
            || !(projectile.getOwner() instanceof Mob servant) || servant.level() != level) return false;
        ServerPlayer master = LichServantEffects.owner(servant);
        return master != null && master.getUUID().equals(data.getUUID(MASTER)) && GraveMagiPolicy.active(rate(servant,master));
    }
    private static boolean validTarget(Projectile projectile, Entity hit, ServerLevel level) {
        if (!validFlight(projectile,level) || !(hit instanceof LivingEntity target) ||
            !target.getUUID().equals(projectile.getPersistentData().getUUID(TARGET)) ||
            !(projectile.getOwner() instanceof Mob servant)) return false;
        return enemy(servant,LichServantEffects.owner(servant),target);
    }
    private static void impact(ProjectileImpactEvent event) {
        Projectile projectile = event.getProjectile();
        if (!(projectile.level() instanceof ServerLevel level) || !marked(projectile)) return;
        if (!(event.getRayTraceResult() instanceof EntityHitResult hit) || !validTarget(projectile,hit.getEntity(),level)) {
            event.setCanceled(true);
            projectile.discard();
        }
    }
    private static void incoming(LivingIncomingDamageEvent event) {
        if (event.isCanceled() || !(event.getSource().getDirectEntity() instanceof Projectile projectile)
            || !marked(projectile) || !(projectile.level() instanceof ServerLevel level)) return;
        if (!validTarget(projectile,event.getEntity(),level) || event.getSource().getEntity()!=projectile.getOwner()
            || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            event.setCanceled(true);
            return;
        }
        Mob servant = (Mob)projectile.getOwner();
        event.setAmount(GraveMagiPolicy.damage(event.getAmount(),rate(servant,LichServantEffects.owner(servant))));
    }
}
