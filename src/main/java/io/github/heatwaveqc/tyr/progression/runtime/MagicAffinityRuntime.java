package io.github.heatwaveqc.tyr.progression.runtime;

import io.github.heatwaveqc.tyr.progression.data.MagicAffinityCatalog;
import io.github.heatwaveqc.tyr.progression.data.MagicAffinityEffect;
import io.github.heatwaveqc.tyr.progression.data.MagicAffinityRegistry;
import io.github.heatwaveqc.tyr.progression.foundation.MagicAffinityMath;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.MxpPlayerPolicy;
import net.minecraft.server.level.ServerPlayer;
import java.util.Set;
import java.util.ArrayList;

/** Native action adapters own attribution and choose a single potency boundary.
 * Do not also apply a generic damage multiplier to the same spell. */
public final class MagicAffinityRuntime {
    private MagicAffinityRuntime(){}
    public static double potency(ServerPlayer p,Set<String> tags,double nativeValue){
        if(p==null||!MxpPlayerPolicy.eligible(p)||NewbieMode.isNewbie(p)||tags==null||tags.isEmpty())return nativeValue;
        var contributions=new ArrayList<MagicAffinityMath.Contribution>();
        for(var a:EffectRuntime.active(p)){
            if(!a.effect().type().equals("magic_affinity_potency"))continue;
            var spec=MagicAffinityEffect.read(a.effect());
            var match=MagicAffinityMath.classify(tags,spec.favorable(),spec.opposed());
            double signed=a.rank()*MagicAffinityMath.contribution(match,spec.favoredRate(),spec.opposedRate(),spec.neutralRate());
            contributions.add(new MagicAffinityMath.Contribution(spec.maximumGroup(),signed));
        }
        return MagicAffinityMath.apply(nativeValue,MagicAffinityMath.combine(contributions));
    }
    public static double potency(ServerPlayer p,String verifiedProvider,Iterable<MagicAffinityCatalog.Action> actions,double nativeValue){
        return potency(p,MagicAffinityRegistry.tagsForProvider(verifiedProvider,actions),nativeValue);
    }
}
