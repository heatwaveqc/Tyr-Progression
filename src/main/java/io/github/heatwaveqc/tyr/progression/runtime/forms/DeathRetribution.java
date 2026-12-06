package io.github.heatwaveqc.tyr.progression.runtime.forms;

import io.github.heatwaveqc.tyr.progression.core.ProgressionApi;
import io.github.heatwaveqc.tyr.progression.foundation.Condition;
import io.github.heatwaveqc.tyr.progression.foundation.DeathRetributionPolicy;
import io.github.heatwaveqc.tyr.progression.foundation.ParameterValues;
import io.github.heatwaveqc.tyr.progression.runtime.EffectRuntime;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/** Native greater-soul receipt is the only writer of a nonempty window. */
public final class DeathRetribution {
    private DeathRetribution(){}
    private static final String TYPE="archlich_death_retribution";
    private static final String KEY="tyr_progression:archlich/death_retribution";
    private static final String EMPTY="0/0/0";
    private static long now(ServerPlayer p){return p.server.overworld().getGameTime();}
    private static DeathRetributionPolicy.Window window(ServerPlayer p){
        return DeathRetributionPolicy.Window.decode(ProgressionApi.mode(p,KEY,EMPTY));
    }
    private static DeathRetributionPolicy.Benefit live(ServerPlayer p){
        if(!p.isAlive()||!LichEffects.eligible(p)||!LichEffects.goety(p)||!LichEffects.forbidden(p)
            ||ProviderFlags.nativeDragon(p)!=Condition.Result.FAIL)
            return new DeathRetributionPolicy.Benefit(0,0);
        int ticks=0;double bonus=0;
        for(var a:EffectRuntime.activeType(p,TYPE)){
            var effect=a.effect();
            var b=DeathRetributionPolicy.benefit(a.rank(),
                ParameterValues.integer(effect.params(),"duration_ticks_per_rank",120,1,DeathRetributionPolicy.MAX_TICKS),
                effect.amountPerRank());
            ticks=Math.max(ticks,b.ticks());bonus=Math.max(bonus,b.bonus());
        }
        return new DeathRetributionPolicy.Benefit(ticks,bonus);
    }
    static void start(ServerPlayer p){
        var benefit=live(p);
        if(!benefit.active())return;
        var next=DeathRetributionPolicy.start(now(p),benefit);
        if(next.active(now(p)))ProgressionApi.setMode(p,KEY,next.encode());
    }
    public static boolean invulnerable(ServerPlayer p){
        if(p.getServer()==null||!p.server.isSameThread())return false;
        var w=window(p);long time=now(p);
        return w.active(time)&&DeathRetributionPolicy.active(w,time,live(p));
    }
    public static void outgoing(LivingIncomingDamageEvent event){
        if(event.isCanceled()||!(event.getSource().getEntity() instanceof ServerPlayer p)
            ||event.getEntity()==p||p.getServer()==null||!p.server.isSameThread())return;
        // Native causing player only: melee, ranged and spell damage carrying
        // actual player attribution; no servant/owner inference or second hit.
        var w=window(p);long time=now(p);
        if(!w.active(time))return;
        float amount=event.getAmount();
        float amplified=DeathRetributionPolicy.damage(amount,w,time,live(p));
        if(amplified!=amount&&Float.isFinite(amplified))event.setAmount(amplified);
    }
    public static void clear(ServerPlayer p){
        if(!EMPTY.equals(ProgressionApi.mode(p,KEY,EMPTY)))ProgressionApi.setMode(p,KEY,EMPTY);
    }
    public static void reconcile(ServerPlayer p){
        if(p.tickCount%10!=0)return;
        String raw=ProgressionApi.mode(p,KEY,EMPTY);
        if(!EMPTY.equals(raw)&&!invulnerable(p))clear(p);
    }
}
