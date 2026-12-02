package io.github.heatwaveqc.tyr.progression.foundation;

import io.github.heatwaveqc.tyr.library.scope.InvocationScope;
import java.util.Objects;

/** Synchronous per-block sight context, separate from native loot attribution. */
public final class ScopedFellActor<A,L,P> {
    private record Frame<A,L,P>(A actor,L level,P pos){}
    private final InvocationScope<Frame<A,L,P>> current=new InvocationScope<>();
    public void run(A actor,L level,P pos,Runnable original){
        current.run(new Frame<>(Objects.requireNonNull(actor),Objects.requireNonNull(level),Objects.requireNonNull(pos)),original);
    }
    public A actor(A nativeActor,L level,P pos){
        if(nativeActor!=null)return nativeActor;
        var frame=current.current();
        return frame!=null&&frame.level()==level&&frame.pos().equals(pos)?frame.actor():null;
    }
}
