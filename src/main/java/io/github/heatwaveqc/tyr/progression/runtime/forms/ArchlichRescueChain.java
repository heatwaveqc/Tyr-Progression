package io.github.heatwaveqc.tyr.progression.runtime.forms;

import io.github.heatwaveqc.tyr.library.compat.NeoForgeProviderVersions;
import io.github.heatwaveqc.tyr.progression.ProgressionMod;
import io.github.heatwaveqc.tyr.progression.core.ProgressionApi;
import io.github.heatwaveqc.tyr.progression.data.PathRegistry;
import io.github.heatwaveqc.tyr.progression.foundation.Condition;
import io.github.heatwaveqc.tyr.progression.foundation.PhylacteryCapacityPolicy;
import io.github.heatwaveqc.tyr.progression.foundation.PhylacteryRescuePlan;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.MxpReflect;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.component.ResolvableProfile;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import java.lang.reflect.InvocationTargetException;
import java.util.*;
import static io.github.heatwaveqc.tyr.progression.foundation.PhylacteryRescuePlan.Charge.*;

/** Greater at HIGHEST; native Goety at NORMAL; lesser at LOWEST. */
public final class ArchlichRescueChain {
    private ArchlichRescueChain(){}
    private static final String NATIVE="dev.sterner.witchery_forbidden_magic.feature.affliction.lich.";
    private static final String DEED="tyr_progression:lich/death_knows_no_borders_deed";
    private static final String PATH="tyr_progression:lich";
    private static final Map<LivingDeathEvent,Boolean> MANAGED=new WeakHashMap<>();
    private static final ThreadLocal<Scope> ACTIVE=new ThreadLocal<>();
    public static final class Scope {
        final LivingDeathEvent event; final ServerPlayer player; final ServerLevel level;
        final PhylacteryRescuePlan.Anchor anchor;
        boolean entered,draining,counting,debitAttempted,spent,repositioned;
        Scope(LivingDeathEvent e,ServerPlayer p,ServerLevel l,PhylacteryRescuePlan.Anchor a){
            event=e;player=p;level=l;anchor=a;
        }
        BlockPos pos(){return BlockPos.of(anchor.position());}
    }
    public static final class FailedRescue extends RuntimeException {
        public FailedRescue(String reason){super(reason,null,false,false);}
    }
    private static boolean compatible(ServerPlayer p){
        var v=NeoForgeProviderVersions.runtime();
        return PhylacteryCapacityPolicy.supported(v.apply("witchery"),v.apply("witchery_forbidden_magic"))
            &&LichEffects.eligible(p)&&LichEffects.goety(p)&&LichEffects.forbidden(p)
            &&ProviderFlags.nativeDragon(p)==Condition.Result.FAIL;
    }
    private static boolean remote(ServerPlayer p){return LichEffects.rate(p,"archlich_remote_phylactery")>0;}
    public static boolean begin(LivingDeathEvent e,ServerPlayer p){
        if(!compatible(p)||e.isCanceled()||ACTIVE.get()!=null)return false;
        synchronized(MANAGED){
            if(MANAGED.containsKey(e))return true;
            MANAGED.put(e,false);
        }
        attempt(e,p,GREATER);
        return true;
    }
    public static void lesser(LivingDeathEvent e){
        if(e.isCanceled()||!(e.getEntity() instanceof ServerPlayer p)||!compatible(p))return;
        synchronized(MANAGED){
            if(!Boolean.FALSE.equals(MANAGED.get(e)))return;
            MANAGED.put(e,true);
        }
        attempt(e,p,LESSER);
    }
    public static void nativeDeath(LivingDeathEvent e,LivingEntity entity,Runnable original){
        var s=ACTIVE.get();
        boolean managed;
        synchronized(MANAGED){managed=MANAGED.containsKey(e);}
        if(managed){
            if(s==null||s.event!=e||s.player!=entity||s.entered)return;
            s.entered=true;original.run();return;
        }
        // An unrelated nested death must not inherit another player's anchor.
        if(s!=null)ACTIVE.remove();
        try{original.run();}finally{if(s!=null)ACTIVE.set(s);}
    }
    private static void attempt(LivingDeathEvent e,ServerPlayer p,PhylacteryRescuePlan.Charge charge){
        var snapshot=NativePhylacterySurvey.inspect(p).orElse(null);
        if(snapshot==null)return;
        var candidates=snapshot.candidates(charge,remote(p));
        if(candidates.isEmpty())return;
        var a=candidates.getFirst();
        ServerLevel destination=null;
        for(var l:p.getServer().getAllLevels())
            if(l.dimension().location().toString().equals(a.dimension())){destination=l;break;}
        if(destination==null)return;
        try{
            destination.getChunkAt(BlockPos.of(a.position()));
            var fresh=NativePhylacterySurvey.inspect(p).orElse(null);
            if(fresh==null||fresh.candidates(charge,remote(p)).stream().noneMatch(b->
                b.dimension().equals(a.dimension())&&b.position()==a.position()&&b.boundAt()==a.boundAt()
                &&b.charge()==a.charge()&&b.loadedConfirmed()))return;
            var s=new Scope(e,p,destination,a);
            ACTIVE.set(s);
            try{
                Class.forName(NATIVE+"LichdomEvents").getMethod("onDeath",LivingDeathEvent.class,LivingEntity.class)
                    .invoke(null,e,p);
                if(s.debitAttempted&&!e.isCanceled())log(s,"native handler did not cancel death");
                if(e.isCanceled()&&charge==LESSER){
                    Object pool=MxpReflect.field(Class.forName(NATIVE+"LichdomSoulPoolHandler"),"INSTANCE");
                    MxpReflect.call(pool,"syncToClient",p);
                }
            }catch(InvocationTargetException ex){
                log(s,ex.getCause() instanceof FailedRescue f?f.getMessage():ex.getCause().getClass().getSimpleName());
            }finally{ACTIVE.remove();}
        }catch(ReflectiveOperationException|RuntimeException|LinkageError ex){
            ProgressionMod.LOGGER.warn("Archlich rescue preflight failed: player={}, stage={}, dimension={}, cause={}",
                p.getUUID(),charge,a.dimension(),ex.getClass().getSimpleName());
        }
    }
    private static void log(Scope s,String reason){
        ProgressionMod.LOGGER.warn("Archlich rescue incomplete: player={}, type={}, dimension={}, anchor={}, debitAttempted={}, debitConfirmed={}, reason={}",
            s.player.getUUID(),s.anchor.charge(),s.anchor.dimension(),s.pos(),s.debitAttempted,s.spent,reason);
    }
    public static Scope scope(){return ACTIVE.get();}
    /** True only inside the exact native dispatch whose debit was confirmed. */
    public static boolean confirmedGreater(LivingDeathEvent event,ServerPlayer player){
        var s=ACTIVE.get();
        return s!=null&&s.event==event&&s.player==player&&s.entered&&s.spent
            &&s.anchor.charge()==GREATER&&!s.repositioned&&event.isCanceled()&&player.isAlive();
    }
    /** Native greater possession-host reposition is not an in-place resurrection. */
    public static void repositioned(LivingEntity player){
        var s=ACTIVE.get();if(s!=null&&s.player==player&&s.entered)s.repositioned=true;
    }
    public static ServerLevel selectedLevel(ServerPlayer p,ServerLevel original){
        var s=ACTIVE.get();return s!=null&&s.player==p&&s.draining?s.level:original;
    }
    public static ServerLevel countLevel(ServerPlayer p,ServerLevel original){
        var s=ACTIVE.get();return s!=null&&s.player==p&&s.counting?s.level:original;
    }
    public static List<?> admission(List<?> records,UUID owner){
        var s=ACTIVE.get();return s==null||!s.player.getUUID().equals(owner)?records:onlySelected(records);
    }
    public static List<?> drainRecords(ServerPlayer p,List<?> records){
        var s=ACTIVE.get();return s!=null&&s.player==p&&s.draining?onlySelected(records):records;
    }
    private static List<?> onlySelected(List<?> records){
        var s=ACTIVE.get();
        var matches=records.stream().filter(record->
            s.pos().equals(MxpReflect.call(record,"getPos"))
            &&MxpReflect.call(record,"getOwner") instanceof ResolvableProfile profile
            &&s.player.getUUID().equals(profile.gameProfile().getId())
            &&Boolean.TRUE.equals(MxpReflect.call(record,"getHasSoul"))
            &&Boolean.valueOf(s.anchor.charge()==LESSER).equals(MxpReflect.call(record,"isLesserSoul"))
            &&Long.valueOf(s.anchor.boundAt()).equals(MxpReflect.call(record,"getBoundAt"))).toList();
        return matches.size()==1?matches:List.of();
    }
    public static ServerLevel admissionLevel(UUID owner,ServerLevel nativeLevel){
        var s=ACTIVE.get();return s!=null&&s.player.getUUID().equals(owner)?s.level:nativeLevel;
    }
    public static void startDrain(ServerPlayer p){
        var s=ACTIVE.get();if(s==null||s.player!=p)return;
        if(s.draining||s.debitAttempted)throw new FailedRescue("invalid or repeated drain");
        s.draining=true;
    }
    public static void endDrain(ServerPlayer p){var s=ACTIVE.get();if(s!=null&&s.player==p)s.draining=false;}
    public static void startCount(ServerPlayer p){var s=ACTIVE.get();if(s!=null&&s.player==p&&s.draining)s.counting=true;}
    public static void endCount(ServerPlayer p){var s=ACTIVE.get();if(s!=null&&s.player==p)s.counting=false;}
    private static List<?> nativeRecords(ServerLevel level){
        Object data=MxpReflect.staticCall(NATIVE+"PhylacteryLevelDataAttachment","getData",level);
        if(!(MxpReflect.call(data,"getPhylacteries") instanceof List<?> records))
            throw new FailedRescue("native records unavailable");
        return records;
    }
    public static void verifyDebit(ServerPlayer p,ServerLevel level,BlockPos pos,boolean hasSoul){
        var s=ACTIVE.get();if(s==null||s.player!=p||!s.draining)return;
        if(s.debitAttempted||hasSoul||s.level!=level||!s.pos().equals(pos)
            ||onlySelected(nativeRecords(level)).size()!=1)
            throw new FailedRescue("native debit did not match selected charged anchor");
        s.debitAttempted=true;
    }
    public static void confirmDebit(ServerPlayer p,ServerLevel level,BlockPos pos){
        var s=ACTIVE.get();if(s==null||s.player!=p||!s.draining)return;
        var records=nativeRecords(level).stream().filter(record->pos.equals(MxpReflect.call(record,"getPos"))).toList();
        if(!s.debitAttempted||s.spent||records.size()!=1
            ||!(MxpReflect.call(records.getFirst(),"getOwner") instanceof ResolvableProfile owner)
            ||!p.getUUID().equals(owner.gameProfile().getId())
            ||!Boolean.FALSE.equals(MxpReflect.call(records.getFirst(),"getHasSoul")))
            throw new FailedRescue("native charge debit not confirmed");
        s.spent=true;
    }
    public static void teleport(ServerPlayer player,double x,double y,double z){
        var s=ACTIVE.get();
        if(s==null||s.player!=player||s.anchor.charge()!=LESSER||!s.spent)
            throw new FailedRescue("unexpected native teleport");
        boolean arrived=player.teleportTo(s.level,x,y,z,Set.of(),player.getYRot(),player.getXRot());
        if(!arrived||player.serverLevel()!=s.level||player.distanceToSqr(x,y,z)>1)
            throw new FailedRescue("lesser teleport failed; native soul lost");
    }
    /** Bounded reconciliation only while the configured deed is incomplete. */
    public static void observeDeed(ServerPlayer p){
        if(p.tickCount%100!=0||!p.isAlive())return;
        var path=PathRegistry.get(PATH);
        if(path==null||path.milestones().stream().noneMatch(m->m.id().equals(DEED))||!compatible(p))return;
        var track=ProgressionApi.track(p,PATH);
        if(!track.joined()||track.completed(DEED))return;
        NativePhylacterySurvey.inspect(p).filter(s->s.deedReady(5)).ifPresent(s->
            ProgressionApi.recordExternal(p,"tyr_progression:five_charged_phylactery_dimensions"));
    }
}
