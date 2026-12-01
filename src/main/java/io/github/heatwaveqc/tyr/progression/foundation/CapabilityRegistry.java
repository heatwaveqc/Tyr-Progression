package io.github.heatwaveqc.tyr.progression.foundation;

import io.github.heatwaveqc.tyr.progression.model.Definition;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Trusted registration, candidate compilation and immutable dispatch snapshot.
 * H is the host's event-handler contract; this component has no game dependency.
 * Bindings are configuration-owned, never player-owned, and must be stateless
 * with respect to players and worlds.
 */
public final class CapabilityRegistry<H> {
    public interface Capability<C,H> {
        C decode(Definition.Effect effect);
        H bind(C configuration);
        default boolean supportsRankValues() { return false; }
    }

    public interface RankedEffect {
        Definition.Effect effect();
        int rank();
    }

    @FunctionalInterface public interface Invoker<H> {
        void call(H handler, Definition.Effect effect, int rank);
    }

    private record Entry<H>(Function<Definition.Effect,H> bind, boolean rankValues) {}

    private final Predicate<String> legacyKnown;
    private final Consumer<Definition.Effect> commonValidation;
    private final Map<String,Entry<H>> entries = new ConcurrentHashMap<>();

    public CapabilityRegistry(Predicate<String> legacyKnown, Consumer<Definition.Effect> commonValidation) {
        this.legacyKnown = Objects.requireNonNull(legacyKnown);
        this.commonValidation = Objects.requireNonNull(commonValidation);
    }

    public void register(String id,H handler) {
        Objects.requireNonNull(handler,"handler");
        insert(id,new Entry<>(effect -> handler,false));
    }

    public <C> void registerCapability(String id,Capability<C,H> capability) {
        Objects.requireNonNull(capability,"capability");
        insert(id,new Entry<>(effect -> {
            C configuration=Objects.requireNonNull(capability.decode(effect),"capability configuration");
            return Objects.requireNonNull(capability.bind(configuration),"bound capability handler");
        },capability.supportsRankValues()));
    }

    private void insert(String id,Entry<H> entry) {
        if(id==null||!id.matches("[a-z0-9_.-]+:[a-z0-9_./-]+"))
            throw new IllegalArgumentException("Custom effect requires namespaced type");
        if(legacyKnown.test(id)||entries.putIfAbsent(id,entry)!=null)
            throw new IllegalArgumentException("Duplicate effect type "+id);
    }

    public boolean known(String id) {
        return id!=null&&(legacyKnown.test(id)||entries.containsKey(id));
    }

    /** Registrations made after this point are visible only to future candidates. */
    public Compilation<H> beginCompilation() {
        return new Compilation<>(Map.copyOf(entries),legacyKnown,commonValidation);
    }

    /**
     * Candidate-local work. The caller discards the entire candidate on a failed
     * Path or cross-reference validation. There is no live/global cache mutation.
     */
    public static final class Compilation<H> {
        private final Map<String,Entry<H>> entries;
        private final Predicate<String> legacyKnown;
        private final Consumer<Definition.Effect> commonValidation;
        private final Map<Definition.Effect,H> bound = new HashMap<>();
        private boolean closed;

        private Compilation(Map<String,Entry<H>> entries,Predicate<String> legacyKnown,
                            Consumer<Definition.Effect> commonValidation) {
            this.entries=entries;
            this.legacyKnown=legacyKnown;
            this.commonValidation=commonValidation;
        }

        public boolean known(String id) {
            return id!=null&&(legacyKnown.test(id)||entries.containsKey(id));
        }

        public boolean supportsRankValues(String id) {
            Entry<H> entry=entries.get(id);
            return entry!=null&&entry.rankValues();
        }

        /** The parser supplies each effective rank value after its common schema checks. */
        public void validate(Definition.Effect effect) {
            if(closed)throw new IllegalStateException("Compilation already finished");
            if(!known(effect.type()))
                throw new IllegalArgumentException("Unregistered effect handler: "+effect.type());
            commonValidation.accept(effect);
            Entry<H> entry=entries.get(effect.type());
            if(entry!=null)bound.computeIfAbsent(effect,entry.bind());
        }

        public Compiled<H> finish() {
            if(closed)throw new IllegalStateException("Compilation already finished");
            closed=true;
            return new Compiled<>(Map.copyOf(bound));
        }
    }

    /** Bounded by the accepted configured effects and effective rank values. */
    public static final class Compiled<H> {
        private final Map<Definition.Effect,H> bound;
        private Compiled(Map<Definition.Effect,H> bound) { this.bound=bound; }

        public static <H> Compiled<H> empty() { return new Compiled<>(Map.of()); }
        public boolean isEmpty() { return bound.isEmpty(); }
        public int size() { return bound.size(); }

        /** No decode, bind, lazy insertion or registration lookup during execution. */
        public void dispatch(Iterable<? extends RankedEffect> activeEffects,Invoker<H> call) {
            for(RankedEffect active:activeEffects) {
                if(active.rank()<1)continue;
                H handler=bound.get(active.effect());
                // Uncompiled or removed configurations fail closed; never bind at runtime.
                if(handler!=null)call.call(handler,active.effect(),active.rank());
            }
        }
    }
}
