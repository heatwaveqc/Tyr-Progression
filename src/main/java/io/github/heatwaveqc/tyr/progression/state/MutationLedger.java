package io.github.heatwaveqc.tyr.progression.state;

import com.mojang.serialization.Codec;
import io.github.heatwaveqc.tyr.library.state.ImmutableState;
import java.util.Map;

/** Each configured mutation policy owns a separate persistent state. */
public record MutationLedger(Map<String,HunterMutationState> paths){
    public MutationLedger{paths=Map.copyOf(paths);}
    public static MutationLedger empty(){return new MutationLedger(Map.of());}
    public static Codec<MutationLedger> codec(){return Codec.unboundedMap(Codec.STRING,HunterMutationState.codec()).xmap(MutationLedger::new,MutationLedger::paths);}
    public MutationLedger with(String id,HunterMutationState state){
        return new MutationLedger(ImmutableState.with(paths,id,state));
    }
}
