package io.github.heatwaveqc.tyr.progression.client;

import io.github.heatwaveqc.tyr.progression.ProgressionMod;
import io.github.heatwaveqc.tyr.progression.runtime.ClientNightVision;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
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

/** Persistent Night Vision; other visual powers retain their existing 40-tick lease. */
@EventBusSubscriber(modid=ProgressionMod.MOD_ID,value=Dist.CLIENT)
public final class ClientVision {
    private ClientVision(){}
    private static WeakReference<LocalPlayer> owner=new WeakReference<>(null);
    private static int lava,otherworld,receivedTick,astralStage;
    public static void accept(String dimension,int nightAmplifier,int range,int astral,int otherworldTier){
        LocalPlayer player=Minecraft.getInstance().player;
        if(player==null||!player.level().dimension().location().toString().equals(dimension))return;
        ClientNightVision.accept(player,dimension,nightAmplifier);
        owner=new WeakReference<>(player);lava=Math.max(0,Math.min(128,range));
        astralStage=Math.max(-1,Math.min(4,astral));
        otherworld=Math.max(0,Math.min(2,otherworldTier));
        receivedTick=player==null?0:player.tickCount;
    }
    private static boolean lease(LivingEntity entity){
        var player=Minecraft.getInstance().player;
        return player!=null&&entity==player&&owner.get()==player&&player.isAlive()&&!player.isSpectator()
            &&player.tickCount>=receivedTick&&player.tickCount-receivedTick<=40;
    }
    private static boolean valid(LivingEntity entity){
        return lease(entity)&&!entity.hasEffect(MobEffects.BLINDNESS)&&!entity.hasEffect(MobEffects.DARKNESS);
    }
    public static int otherworldTier(LivingEntity entity){return lease(entity)?otherworld:0;}
    public static boolean night(LivingEntity entity){return ClientNightVision.amplifier(entity)>=0;}
    private static void clear(){
        ClientNightVision.clear();owner=new WeakReference<>(null);lava=otherworld=astralStage=0;receivedTick=-1;
    }
    @SubscribeEvent public static void login(ClientPlayerNetworkEvent.LoggingIn event){clear();}
    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut event){clear();}
    @SubscribeEvent public static void clonePlayer(ClientPlayerNetworkEvent.Clone event){clear();}
    /** A lease-bound server-projected stage, never inferred from local Astral UI. */
    public static int astralStage(){
        LocalPlayer player=Minecraft.getInstance().player;
        return player!=null&&valid(player)?astralStage:0;
    }
    @SubscribeEvent public static void lavaFog(ViewportEvent.RenderFog event){
        if(event.getCamera().getEntity() instanceof LivingEntity entity&&lava>0&&valid(entity))
            LavaFogHook.apply(event,true,lava);
    }
}
