package io.github.heatwaveqc.tyr.progression.runtime;

import io.github.heatwaveqc.tyr.progression.foundation.GildedLivelihoodPolicy;
import io.github.heatwaveqc.tyr.progression.mixin.FishingWaitAccess;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.Collection;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.projectile.FishingHook;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.entity.player.ItemFishedEvent;

/** Exact-version Aqua native hook adapter. No optional class is linked by this class. */
public final class GildedLavaFishing {
    private GildedLavaFishing(){}
    private static final String AQUA="com.teammetallurgy.aquaculture.entity.AquaFishingBobberEntity";
    private record WaitBefore(int lure,int hook,double rate){}
    private static final Map<FishingHook,WaitBefore> WAIT=new WeakHashMap<>();
    public static void register(){
        NeoForge.EVENT_BUS.addListener(GildedLavaFishing::before);
        NeoForge.EVENT_BUS.addListener(GildedLavaFishing::after);
    }
    private static boolean version(String id,String expected){
        return ModList.get().getModContainerById(id).map(c->c.getModInfo().getVersion().toString().equals(expected)).orElse(false);
    }
    private static boolean eligible(FishingHook hook,ServerPlayer p){
        if(hook.level().isClientSide()||hook.isRemoved()||hook.getPlayerOwner()!=p||
           !p.isAlive()||p.isCreative()||p.isSpectator()||NewbieMode.isNewbie(p)||
           !hook.getClass().getName().equals(AQUA)||!version("aquaculture","2.7.22")||!version("lavafishing","1.2.13")||
           !hook.level().getFluidState(hook.blockPosition()).is(FluidTags.LAVA))return false;
        try{
            if(!Boolean.TRUE.equals(hook.getClass().getMethod("hasHook").invoke(hook)))return false;
            Object installed=hook.getClass().getMethod("getHook").invoke(hook);
            Object fluids=installed.getClass().getMethod("getFluids").invoke(installed);
            return fluids instanceof Collection<?> tags&&tags.contains(FluidTags.LAVA);
        }catch(ReflectiveOperationException|RuntimeException|LinkageError unavailable){return false;}
    }
    private static double rate(ServerPlayer p,String type){
        return ActiveEffects.type(p,type).stream().mapToDouble(a->a.effect().amountPerRank()*a.rank()).sum();
    }
    private static void before(EntityTickEvent.Pre event){
        if(!(event.getEntity() instanceof FishingHook hook))return;
        WAIT.remove(hook);
        if(!(hook.getPlayerOwner() instanceof ServerPlayer p)||!eligible(hook,p)||!((Object)hook instanceof FishingWaitAccess access))return;
        double rate=rate(p,"lava_bite_speed");
        if(rate>0)WAIT.put(hook,new WaitBefore(access.tyr$lureWait(),access.tyr$hookWait(),rate));
    }
    private static void after(EntityTickEvent.Post event){
        if(!(event.getEntity() instanceof FishingHook hook))return;
        var before=WAIT.remove(hook);
        if(before==null||!(hook.getPlayerOwner() instanceof ServerPlayer p)||!eligible(hook,p)||
           !((Object)hook instanceof FishingWaitAccess access))return;
        double rate=Math.min(before.rate(),rate(p,"lava_bite_speed"));
        int lured=access.tyr$lureWait(),hooked=access.tyr$hookWait();
        int l=GildedLivelihoodPolicy.wait(before.lure(),lured,rate),k=GildedLivelihoodPolicy.wait(before.hook(),hooked,rate);
        if(l!=lured)access.tyr$lureWait(l);
        if(k!=hooked)access.tyr$hookWait(k);
    }
    /** Existing owner/lava/nonempty/dedup catch boundary invokes this once per hook. */
    public static void conserveRod(ServerPlayer p,FishingHook hook,ItemFishedEvent event){
        if(event.isCanceled()||!eligible(hook,p)||!((Object)hook instanceof FishingWaitAccess access)||
           access.tyr$nibble()<=0||hook.getHookedIn()!=null||event.getRodDamage()<=0)return;
        double chance=rate(p,"lava_rod_conservation");
        if(chance<=0)return;
        int old=event.getRodDamage(),next=GildedLivelihoodPolicy.rodWear(old,chance,ThreadLocalRandom.current().nextDouble());
        if(next!=old)event.damageRodBy(next);
    }
}
