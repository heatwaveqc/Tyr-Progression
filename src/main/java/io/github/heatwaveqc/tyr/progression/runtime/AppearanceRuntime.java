package io.github.heatwaveqc.tyr.progression.runtime;

import io.github.heatwaveqc.tyr.progression.network.AppearanceNetwork;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import java.util.Map;
import java.util.WeakHashMap;

/** Derived from current server skill activation; no independent cosmetic ownership. */
public final class AppearanceRuntime {
    private AppearanceRuntime(){}
    public static final int HORNS=1, ALTERNATE_TORSO=2;
    private static final Map<ServerPlayer,Integer> LAST=new WeakHashMap<>();
    public static void register(){
        NeoForge.EVENT_BUS.addListener(AppearanceRuntime::tick);
        NeoForge.EVENT_BUS.addListener(AppearanceRuntime::track);
    }
    public static int flags(ServerPlayer p){
        if(!p.isAlive()||p.isSpectator()||NewbieMode.isNewbie(p))return 0;
        int bits=0;
        for(var a:EffectRuntime.active(p)){
            if(a.effect().type().equals("cosmetic_horns"))bits|=HORNS;
            if(a.effect().type().equals("cosmetic_torso"))bits|=ALTERNATE_TORSO;
        }
        return bits;
    }
    public static void reconcile(ServerPlayer p,boolean force){
        int next=flags(p),old=LAST.getOrDefault(p,0);
        if(next==0) LAST.remove(p);else LAST.put(p,next);
        if(force||old!=next||next!=0&&p.tickCount%20==0)AppearanceNetwork.broadcast(p,next);
    }
    private static void tick(PlayerTickEvent.Post event){
        if(event.getEntity() instanceof ServerPlayer p&&(p.tickCount%10==0))reconcile(p,false);
    }
    private static void track(PlayerEvent.StartTracking event){
        if(event.getEntity() instanceof ServerPlayer observer&&event.getTarget() instanceof ServerPlayer target)
            AppearanceNetwork.send(observer,target,flags(target));
    }
}
