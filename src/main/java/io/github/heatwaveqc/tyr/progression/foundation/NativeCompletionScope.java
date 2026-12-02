package io.github.heatwaveqc.tyr.progression.foundation;

import io.github.heatwaveqc.tyr.library.scope.CompletionReceiptScope;
import java.util.function.Supplier;

/** Native adapter facade; acceptance and reward callback remain Progression policy. */
public final class NativeCompletionScope {
    private final CompletionReceiptScope<Object> scope=new CompletionReceiptScope<>();
    public <T> T around(Object actor,Supplier<T> operation,Runnable completed){
        return scope.around(actor,operation,completed);
    }
    public void accept(Object actor,boolean accepted){scope.accept(actor,accepted);}
}
