package io.github.heatwaveqc.tyr.progression.client;

import io.github.heatwaveqc.tyr.progression.ProgressionMod;
import io.github.heatwaveqc.tyr.progression.core.PassivePowerLease;
import io.github.heatwaveqc.tyr.progression.foundation.client.LavaFogHook;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.effect.MobEffects;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ViewportEvent;
import java.lang.ref.WeakReference;

/** Lease tied to the local player instance; night vision has a longer freshness window than other visual powers. */
@EventBusSubscriber(modid=ProgressionMod.MOD_ID,value=Dist.CLIENT)
public final class ClientVision {
    private ClientVision(){}
    private static WeakReference<LocalPlayer> owner=new WeakReference<>(null);
    private static boolean night;
    private static int lava,otherworld,receivedTick,astralStage;
    public static void accept(boolean enhanced,int range,int astral,int otherworldTier){
        LocalPlayer player=Minecraft.getInstance().player;
        owner=new WeakReference<>(player);night=enhanced;lava=Math.max(0,Math.min(128,range));
        astralStage=Math.max(-1,Math.min(4,astral));
        otherworld=Math.max(0,Math.min(2,otherworldTier));
        receivedTick=player==null?0:player.tickCount;
    }
    private static boolean lease(LivingEntity entity,boolean nightVision){
        var player=Minecraft.getInstance().player;
        return player!=null&&entity==player&&owner.get()==player&&player.isAlive()&&!player.isSpectator()
            &&PassivePowerLease.valid(receivedTick,player.tickCount,nightVision);
    }
    private static boolean valid(LivingEntity entity,boolean nightVision){
        return lease(entity,nightVision)&&!entity.hasEffect(MobEffects.BLINDNESS)&&!entity.hasEffect(MobEffects.DARKNESS);
    }
    public static int otherworldTier(LivingEntity entity){return lease(entity,false)?otherworld:0;}
    public static boolean night(LivingEntity entity){return night&&valid(entity,true);}
    /** A lease-bound server-projected stage, never inferred from local Astral UI. */
    public static int astralStage(){
        LocalPlayer player=Minecraft.getInstance().player;
        return player!=null&&valid(player,false)?astralStage:0;
    }
    @SubscribeEvent public static void lavaFog(ViewportEvent.RenderFog event){
        if(event.getCamera().getEntity() instanceof LivingEntity entity&&lava>0&&valid(entity,false))
            LavaFogHook.apply(event,true,lava);
    }
}
