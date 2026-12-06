package io.github.heatwaveqc.tyr.progression.runtime.forms;

import io.github.heatwaveqc.tyr.library.compat.NeoForgeProviderVersions;
import io.github.heatwaveqc.tyr.progression.foundation.Condition;
import io.github.heatwaveqc.tyr.progression.foundation.PhylacteryCapacityPolicy;
import io.github.heatwaveqc.tyr.progression.foundation.PhylacteryRescuePlan;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.MxpReflect;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.component.ResolvableProfile;
import java.util.*;

/** Exact 0.5.37 native saved-level attachment survey. No chunk tickets, writes
 * to charge records, persistent mirror or per-tick listener. Call only at a deed
 * observation or rescue preflight; the result is not a live transaction. */
public final class NativePhylacterySurvey {
    private NativePhylacterySurvey(){}
    private static final String ATTACHMENT="dev.sterner.witchery_forbidden_magic.feature.affliction.lich.PhylacteryLevelDataAttachment";
    private static final String BLOCK="dev.sterner.witchery_forbidden_magic.content.block.phylactery.PhylacteryBlockEntity";
    public static Optional<PhylacteryRescuePlan.Snapshot> inspect(ServerPlayer p){
        if(p==null||p.getServer()==null||!p.getServer().isSameThread())return Optional.empty();
        var versions=NeoForgeProviderVersions.runtime();
        if(!PhylacteryCapacityPolicy.supported(versions.apply("witchery"),versions.apply("witchery_forbidden_magic"))
            ||!LichEffects.eligible(p)||!LichEffects.goety(p)||!LichEffects.forbidden(p)
            ||ProviderFlags.nativeDragon(p)!=Condition.Result.FAIL)return Optional.empty();
        try{
            return scan(p);
        }catch(RuntimeException|LinkageError unavailable){return Optional.empty();}
    }
    private static Optional<PhylacteryRescuePlan.Snapshot> scan(ServerPlayer p){
        String local=p.serverLevel().dimension().location().toString();
        var localCharges=EnumSet.noneOf(PhylacteryRescuePlan.Charge.class);
        var result=new ArrayList<PhylacteryRescuePlan.Anchor>();
        for(ServerLevel level:p.getServer().getAllLevels()){
            String dimension=level.dimension().location().toString();
            Object data=MxpReflect.staticCall(ATTACHMENT,"getData",level);
            if(!(MxpReflect.call(data,"getPhylacteries") instanceof List<?> records)
                ||!(MxpReflect.call(data,"getPendingPhylacteryChanges") instanceof List<?> pending))return Optional.empty();
            var pendingPositions=new HashSet<BlockPos>();
            for(Object change:pending){
                if(!(MxpReflect.call(change,"getPos") instanceof BlockPos pos))return Optional.empty();
                pendingPositions.add(pos);
            }
            var positions=new HashSet<BlockPos>();
            for(Object record:records){
                if(!(MxpReflect.call(record,"getPos") instanceof BlockPos pos)||!positions.add(pos))
                    return Optional.empty();
                Object owner=MxpReflect.call(record,"getOwner");
                if(!(owner instanceof ResolvableProfile profile)||profile.gameProfile().getId()==null)
                    return Optional.empty();
                if(!p.getUUID().equals(profile.gameProfile().getId()))continue;
                if(!(MxpReflect.call(record,"getHasSoul") instanceof Boolean charged))return Optional.empty();
                if(!charged)continue;
                if(!(MxpReflect.call(record,"isLesserSoul") instanceof Boolean lesser))return Optional.empty();
                var charge=lesser?PhylacteryRescuePlan.Charge.LESSER:PhylacteryRescuePlan.Charge.GREATER;
                if(dimension.equals(local))localCharges.add(charge);
                if(pendingPositions.contains(pos))continue;
                if(!(MxpReflect.call(record,"getBoundAt") instanceof Long boundAt)||boundAt<0)return Optional.empty();
                boolean loaded=level.hasChunkAt(pos);
                if(loaded){
                    var block=level.getBlockEntity(pos);
                    if(block==null||!block.getClass().getName().equals(BLOCK)
                        ||!(MxpReflect.call(block,"getOwnerProfile") instanceof ResolvableProfile actualOwner)
                        ||!p.getUUID().equals(actualOwner.gameProfile().getId())
                        ||!Boolean.TRUE.equals(MxpReflect.call(block,"getHasSoul")))continue;
                }
                result.add(new PhylacteryRescuePlan.Anchor(dimension,pos.asLong(),boundAt,
                    charge,loaded));
            }
        }
        return Optional.of(new PhylacteryRescuePlan.Snapshot(local,localCharges,result));
    }
}
