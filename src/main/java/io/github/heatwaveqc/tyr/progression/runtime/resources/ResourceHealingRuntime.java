package io.github.heatwaveqc.tyr.progression.runtime.resources;

import io.github.heatwaveqc.tyr.progression.foundation.ResourceHealingPolicy;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.MxpPlayerPolicy;
import io.github.heatwaveqc.tyr.progression.runtime.ActiveEffects;
import io.github.heatwaveqc.tyr.progression.runtime.EffectRuntime;
import io.github.heatwaveqc.tyr.progression.runtime.FeignDeath;
import io.github.heatwaveqc.tyr.progression.runtime.NewbieMode;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Native heal-event authorization followed by one verified personal-resource debit.
 * Skill ownership, native form gates and toggles use the ordinary effect resolver. */
public final class ResourceHealingRuntime {
    private ResourceHealingRuntime(){}
    public static void register(){
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST,ResourceHealingRuntime::tick);
    }
    private static boolean eligible(ServerPlayer p){
        return p.isAlive()&&p.getHealth()>0&&p.getHealth()<p.getMaxHealth()
            &&p.getServer()!=null&&p.getServer().isSameThread()&&MxpPlayerPolicy.eligible(p)
            &&!NewbieMode.isNewbie(p)&&!FeignDeath.active(p)
            &&!(p instanceof net.neoforged.neoforge.common.util.FakePlayer);
    }
    private static void tick(PlayerTickEvent.Post event){
        if(!(event.getEntity() instanceof ServerPlayer p)||!eligible(p))return;
        for(var active:ActiveEffects.type(p,ResourceHealingPolicy.TYPE)){
            if(!eligible(p))break;
            var spec=ResourceHealingPolicy.read(active.effect());
            if(p.tickCount%spec.intervalTicks()!=0)continue;
            heal(p,active,spec);
        }
    }
    private static void heal(ServerPlayer p,EffectRuntime.Active active,ResourceHealingPolicy.Spec spec){
        double pulse=ResourceHealingPolicy.pulse(active.effect().amountPerRank()*active.rank(),
            spec.intervalTicks(),spec.maximumRate());
        var payer=PersonalManaRegistry.selectExact(p,spec.provider()).orElse(null);
        if(payer==null||pulse<=0)return;
        var initial=PersonalManaRegistry.current(p,payer).orElse(null);
        if(initial==null)return;
        float before=p.getHealth();
        float candidate=ResourceHealingPolicy.target(before,p.getMaxHealth(),
            Math.min(pulse,initial.current()/spec.costPerHp()));
        if(candidate<=before||ResourceHealingPolicy.request(candidate-before,spec.costPerHp(),
            initial.current(),initial.quantum())<=0)return;

        // Run the same NeoForge healing event used by vanilla heal before paying.
        // Do not invoke heal() a second time and duplicate the event; commit the
        // event-approved, funded change directly to the native health field.
        var event=NeoForge.EVENT_BUS.post(new LivingHealEvent(p,candidate-before));
        if(event.isCanceled()||!Float.isFinite(event.getAmount())||event.getAmount()<=0||!eligible(p))return;
        // Callbacks may change ownership/toggle/form, balance or health.
        if(!ActiveEffects.type(p,ResourceHealingPolicy.TYPE).contains(active))return;
        before=p.getHealth();
        var snapshot=PersonalManaRegistry.current(p,payer).orElse(null);
        if(snapshot==null)return;
        float approved=ResourceHealingPolicy.target(before,p.getMaxHealth(),
            Math.min(Math.min(pulse,event.getAmount()),snapshot.current()/spec.costPerHp()));
        double hp=(double)approved-before;
        double request=ResourceHealingPolicy.request(hp,spec.costPerHp(),snapshot.current(),snapshot.quantum());
        if(request<=0||ResourceHealingPolicy.target(before,p.getMaxHealth(),request/spec.costPerHp())<=before)return;
        var receipt=PersonalManaRegistry.debitUncredited(p,payer,request).orElse(null);
        if(receipt==null)return;
        // No free healing for partial, failed, or unverified native payment.
        // Adapters are synchronous and never invoke a spell or alternate payer.
        if(!p.isAlive()||p.getHealth()!=before)return;
        float target=ResourceHealingPolicy.target(before,p.getMaxHealth(),
            ResourceHealingPolicy.fundedHp(hp,receipt.nativeDebit(),spec.costPerHp()));
        if(target>before)p.setHealth(target);
    }
}
