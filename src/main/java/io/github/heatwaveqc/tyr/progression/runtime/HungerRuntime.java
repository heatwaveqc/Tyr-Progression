package io.github.heatwaveqc.tyr.progression.runtime;

import io.github.heatwaveqc.tyr.progression.foundation.HungerExhaustion;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

/** One settlement and one history entry per player, not per bound handler. */
public final class HungerRuntime {
    private HungerRuntime(){}
    private static final HungerExhaustion HISTORY=new HungerExhaustion();

    static void tick(ServerPlayer player){
        var food=player.getFoodData();
        HISTORY.observe(player.getUUID(),food.getExhaustionLevel(),player.isCreative()||player.isSpectator(),()->{
            var contributions=new HungerExhaustion.Contributions();
            EffectHandlers.dispatch(player,EffectHandlers.EXHAUSTION,(handler,effect,rank)->
                handler.contributeExhaustion(contributions,rank));
            return contributions;
        }).ifPresent(food::setExhaustion);
    }
    /** Invoked only when vanilla is about to spend a saturation or food point. */
    public static boolean preventConsumption(ServerPlayer player){
        if(!player.isAlive()||player.isCreative()||player.isSpectator()||NewbieMode.isNewbie(player)
            ||player instanceof net.neoforged.neoforge.common.util.FakePlayer)return false;
        double chance=0;
        for(var a:ActiveEffects.type(player,"hunger_consumption_prevention"))
            chance+=a.effect().amountPerRank()*a.rank();
        return chance>0&&HungerExhaustion.preventsConsumption(chance,player.getRandom().nextDouble());
    }
    static void forget(ServerPlayer player){HISTORY.forget(player.getUUID());}
    static void serverStopped(ServerStoppedEvent event){HISTORY.clear();}
}
