package io.github.heatwaveqc.tyr.progression.mxp.hooks;

import io.github.heatwaveqc.tyr.progression.data.MagicActionIdentity;
import io.github.heatwaveqc.tyr.progression.data.MagicActionIdentity.Evidence;
import io.github.heatwaveqc.tyr.progression.data.MagicAffinityCatalog.Action;
import io.github.heatwaveqc.tyr.progression.foundation.DirectMagicPolicy;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.ModList;
import java.util.List;

/** No provider class linkage, native mutations, or dependency on MXP awards. */
public final class DirectMagicActions {
    private DirectMagicActions(){}
    private static boolean pinned(String provider,String version){
        return ModList.get().getModContainerById(provider)
            .map(m->m.getModInfo().getVersion().toString().equals(version)).orElse(false);
    }
    private static String id(Object nativeAction,String accessor,String provider){
        Object raw=MxpReflect.call(nativeAction,accessor);
        return raw instanceof ResourceLocation key&&key.getNamespace().equals(provider)?key.toString():null;
    }
    private static void emit(ServerPlayer p,String provider,String kind,String id,Evidence evidence){
        if(id!=null)MagicAffinityReceipts.observe(p,new MagicActionIdentity(provider,List.of(new Action(kind,id)),evidence));
    }
    /** Return null on uncertain sustained state, true for ordinary casts or inactive sustained effects. */
    public static Boolean unicornActivating(Object ability,Object context){
        try{
            if(!pinned("unicornacademy","1.0.0"))return null;
            for(Class<?> c=ability.getClass();c!=null;c=c.getSuperclass()){
                if(!c.getName().equals("com.unicornacademy.magic.abilities.SustainedAbility"))continue;
                Object effect=MxpReflect.field(ability,"effect"),mount=MxpReflect.call(context,"unicorn");
                Object active=effect==null?null:MxpReflect.call(mount,"isEffectActive",effect);
                return active instanceof Boolean b?!b:null;
            }
            return true;
        }catch(RuntimeException|LinkageError unavailable){return null;}
    }
    public static void unicorn(Object ability,Object context,boolean accepted,Boolean activating){
        if(!accepted||!Boolean.TRUE.equals(activating))return;
        try{
            if(!pinned("unicornacademy","1.0.0"))return;
            Object rider=MxpReflect.call(context,"rider"),mount=MxpReflect.call(context,"unicorn");
            if(!(rider instanceof ServerPlayer p)||!(mount instanceof Entity e))return;
            if(!DirectMagicPolicy.unicornEffect(accepted,e.getControllingPassenger()==p&&e.level()==p.level(),true)
                ||MxpReflect.call(context,"ability")!=ability)return;
            emit(p,"unicornacademy","ability",id(ability,"id","unicornacademy"),Evidence.NATIVE_EFFECT_ACCEPTED);
        }catch(RuntimeException|LinkageError unavailable){/* classification fails closed */}
    }
    public static void jawrActivation(Player player,Object ability,boolean result){
        if(!result||!(player instanceof ServerPlayer p))return;
        try{
            if(!pinned("witchery","0.5.39+mc1.21.1"))return;
            String key=id(ability,"getId","witchery");
            if(DirectMagicPolicy.jawrActivation(key,result))
                emit(p,"witchery","ability",key,Evidence.NATIVE_EFFECT_ACCEPTED);
        }catch(RuntimeException|LinkageError unavailable){/* classification fails closed */}
    }
    public static void symbology(ServerPlayer player,Object spell){
        try{
            if(pinned("witchery","0.5.39+mc1.21.1"))
                emit(player,"witchery","spell",id(spell,"getId","witchery"),Evidence.NATIVE_EFFECT_RETURN);
        }catch(RuntimeException|LinkageError unavailable){/* classification fails closed */}
    }
}
