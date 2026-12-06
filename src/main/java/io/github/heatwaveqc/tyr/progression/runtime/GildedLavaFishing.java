package io.github.heatwaveqc.tyr.progression.runtime;

import io.github.heatwaveqc.tyr.progression.foundation.GildedLivelihoodPolicy;
import io.github.heatwaveqc.tyr.progression.mixin.FishingWaitAccess;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.Collection;
import java.util.Optional;
import java.lang.reflect.Field;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.FishingHook;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.entity.player.ItemFishedEvent;

/** Exact-version Aqua and Nether Depths native hook adapters, with no optional class linkage. */
public final class GildedLavaFishing {
    private GildedLavaFishing(){}
    private static final String AQUA="com.teammetallurgy.aquaculture.entity.AquaFishingBobberEntity";
    private static final String NDU="com.scouter.netherdepthsupgrade.entity.entities.LavaFishingBobberEntity";
    private record Timers(int lure,int hook,int nibble,boolean attached){}
    private record WaitBefore(Timers timers,double rate){}
    private static final Map<FishingHook,WaitBefore> WAIT=new WeakHashMap<>();
    // NDU 3.3 shadows all three vanilla timer fields and its hooked entity.
    // Resolve exact private ABI once per loaded class, fail closed if it differs.
    private record NduFields(Field lure,Field hook,Field nibble,Field attached){}
    private static final ClassValue<Optional<NduFields>> NDU_FIELDS=new ClassValue<>(){
        @Override protected Optional<NduFields> computeValue(Class<?> type){
            if(!type.getName().equals(NDU))return Optional.empty();
            try{
                Field lure=type.getDeclaredField("timeUntilLured"),hook=type.getDeclaredField("timeUntilHooked"),
                    nibble=type.getDeclaredField("nibble"),attached=type.getDeclaredField("hookedEntity");
                if(lure.getType()!=int.class||hook.getType()!=int.class||nibble.getType()!=int.class||
                   attached.getType()!=Entity.class||!lure.trySetAccessible()||!hook.trySetAccessible()||
                   !nibble.trySetAccessible()||!attached.trySetAccessible())return Optional.empty();
                return Optional.of(new NduFields(lure,hook,nibble,attached));
            }catch(ReflectiveOperationException|RuntimeException|LinkageError unavailable){return Optional.empty();}
        }
    };
    public static void register(){
        NeoForge.EVENT_BUS.addListener(GildedLavaFishing::before);
        NeoForge.EVENT_BUS.addListener(GildedLavaFishing::after);
    }
    private static boolean version(String id,String expected){
        return ModList.get().getModContainerById(id).map(c->c.getModInfo().getVersion().toString().equals(expected)).orElse(false);
    }
    private static boolean ndu(FishingHook hook){return hook.getClass().getName().equals(NDU)&&version("netherdepthsupgrade","3.3");}
    public static boolean eligible(FishingHook hook,ServerPlayer p){
        if(hook.level().isClientSide()||hook.isRemoved()||hook.getPlayerOwner()!=p||
           !p.isAlive()||p.isCreative()||p.isSpectator()||NewbieMode.isNewbie(p)||
           !hook.level().getFluidState(hook.blockPosition()).is(FluidTags.LAVA))return false;
        if(ndu(hook))return NDU_FIELDS.get(hook.getClass()).isPresent();
        if(!hook.getClass().getName().equals(AQUA)||!version("aquaculture","2.7.22")||!version("lavafishing","1.2.13"))return false;
        try{
            if(!Boolean.TRUE.equals(hook.getClass().getMethod("hasHook").invoke(hook)))return false;
            Object installed=hook.getClass().getMethod("getHook").invoke(hook);
            Object fluids=installed.getClass().getMethod("getFluids").invoke(installed);
            return fluids instanceof Collection<?> tags&&tags.contains(FluidTags.LAVA);
        }catch(ReflectiveOperationException|RuntimeException|LinkageError unavailable){return false;}
    }
    private static Timers timers(FishingHook hook){
        if(ndu(hook)){
            var fields=NDU_FIELDS.get(hook.getClass()).orElse(null);if(fields==null)return null;
            try{return new Timers(fields.lure().getInt(hook),fields.hook().getInt(hook),fields.nibble().getInt(hook),fields.attached().get(hook)!=null);}
            catch(ReflectiveOperationException|RuntimeException unavailable){return null;}
        }
        if(!((Object)hook instanceof FishingWaitAccess access))return null;
        return new Timers(access.tyr$lureWait(),access.tyr$hookWait(),access.tyr$nibble(),hook.getHookedIn()!=null);
    }
    private static void write(FishingHook hook,Timers original,int lure,int approach){
        if(ndu(hook)){
            var fields=NDU_FIELDS.get(hook.getClass()).orElse(null);if(fields==null)return;
            try{
                if(lure!=original.lure())fields.lure().setInt(hook,lure);
                if(approach!=original.hook())fields.hook().setInt(hook,approach);
            }catch(ReflectiveOperationException|RuntimeException unavailable){/* no fallback to shadowed vanilla state */}
        }else if((Object)hook instanceof FishingWaitAccess access){
            if(lure!=original.lure())access.tyr$lureWait(lure);
            if(approach!=original.hook())access.tyr$hookWait(approach);
        }
    }
    private static double rate(ServerPlayer p,String type){
        return ActiveEffects.type(p,type).stream().mapToDouble(a->a.effect().amountPerRank()*a.rank()).sum();
    }
    private static void before(EntityTickEvent.Pre event){
        if(!(event.getEntity() instanceof FishingHook hook)||hook.level().isClientSide())return;
        WAIT.remove(hook);
        if(!(hook.getPlayerOwner() instanceof ServerPlayer p)||!eligible(hook,p))return;
        double rate=rate(p,"lava_bite_speed");
        if(rate<=0)return;
        Timers timers=timers(hook);
        if(timers!=null&&!timers.attached())WAIT.put(hook,new WaitBefore(timers,rate));
    }
    private static void after(EntityTickEvent.Post event){
        if(!(event.getEntity() instanceof FishingHook hook)||hook.level().isClientSide())return;
        var before=WAIT.remove(hook);
        if(before==null||!(hook.getPlayerOwner() instanceof ServerPlayer p)||!eligible(hook,p))return;
        Timers now=timers(hook);
        if(now==null||now.attached())return;
        double rate=Math.min(before.rate(),rate(p,"lava_bite_speed"));
        write(hook,now,GildedLivelihoodPolicy.wait(before.timers().lure(),now.lure(),rate),
            GildedLivelihoodPolicy.wait(before.timers().hook(),now.hook(),rate));
    }
    public static boolean genuineCatch(FishingHook hook,ServerPlayer p){
        if(!eligible(hook,p))return false;
        Timers now=timers(hook);
        return now!=null&&now.nibble()>0&&!now.attached();
    }
    public static double treasureChance(FishingHook hook,ServerPlayer p){
        return genuineCatch(hook,p)?rate(p,"lava_treasure_bonus"):0;
    }
    /** Existing owner/lava/nonempty/dedup catch boundary invokes this once per hook. */
    public static void conserveRod(ServerPlayer p,FishingHook hook,ItemFishedEvent event){
        if(event.isCanceled()||!genuineCatch(hook,p)||event.getRodDamage()<=0)return;
        double chance=rate(p,"lava_rod_conservation");
        if(chance<=0)return;
        int old=event.getRodDamage(),next=GildedLivelihoodPolicy.rodWear(old,chance,ThreadLocalRandom.current().nextDouble());
        if(next!=old)event.damageRodBy(next);
    }
}
