package io.github.heatwaveqc.tyr.progression.runtime;

import io.github.heatwaveqc.tyr.progression.core.ProgressionApi;
import io.github.heatwaveqc.tyr.progression.data.PathRegistry;
import io.github.heatwaveqc.tyr.progression.foundation.EffectIndex;
import io.github.heatwaveqc.tyr.progression.foundation.EffectResolution;
import io.github.heatwaveqc.tyr.progression.model.Definition;
import io.github.heatwaveqc.tyr.progression.state.Track;
import net.minecraft.server.level.ServerPlayer;
import java.util.List;
import java.util.Map;

/** Native host of the live effect resolver. No gameplay implementation or result cache. */
public final class ActiveEffects {
    private ActiveEffects(){}
    public static List<EffectRuntime.Active> all(ServerPlayer player){
        return resolve(player,PathRegistry.snapshot().effectIndex().all());
    }
    static List<EffectRuntime.Active> route(ServerPlayer player,PathRegistry.Snapshot snapshot,String route){
        return resolve(player,snapshot.effectIndex().route(route));
    }
    public static List<EffectRuntime.Active> type(ServerPlayer player,String type){
        return resolve(player,PathRegistry.snapshot().effectIndex().type(type));
    }
    public static boolean has(ServerPlayer player,String type){return !type(player,type).isEmpty();}
    static List<EffectRuntime.Active> all(ServerPlayer player,Map<String,Definition.Path> paths){
        return resolve(player,EffectIndex.build(paths,type->null).all());
    }
    private static List<EffectRuntime.Active> resolve(ServerPlayer p,List<EffectIndex.PathEffects> groups){
        return EffectResolution.resolve(groups,new PlayerState(p),EffectRuntime.Active::new);
    }
    private record PlayerState(ServerPlayer player) implements EffectResolution.Live{
        public Track track(String path){return ProgressionApi.track(player,path);}
        public boolean pathEligible(String path){return PathRegistry.eligible(player,path);}
        public boolean hasActivation(String path,String skill){return PathRegistry.activation(path,skill)!=null;}
        public boolean activationActive(String path,String skill){return SkillActivation.active(player,path,skill);}
        public boolean effectEligible(String path,String skill,int index){return PathRegistry.effectEligible(player,path,skill,index);}
        public boolean sprinting(){return player.isSprinting();}
        public boolean sneaking(){return player.isCrouching();}
        public boolean emptyHand(){return player.getMainHandItem().isEmpty();}
        public boolean unarmored(){return ClothingApi.isUnarmored(player);}
    }
}
