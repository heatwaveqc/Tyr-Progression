package io.github.heatwaveqc.tyr.progression.data;

import io.github.heatwaveqc.tyr.progression.foundation.ConfigurationPublication;
import java.util.Objects;

/** Single live publication for the server configuration and its pure economy projection.
 * The null path snapshot is the standalone/no-server state used by pure engine callers.
 */
public final class ConfigurationRuntime {
    private ConfigurationRuntime(){}
    private record Generation(PathRegistry.Snapshot snapshot,ExperienceEconomyConfig.Catalog economy){
        Generation{Objects.requireNonNull(economy);}
    }
    private static Generation empty(){return new Generation(null,ExperienceEconomyConfig.tmmDefault());}
    private static final ConfigurationPublication<Generation> ACTIVE=new ConfigurationPublication<>(empty());
    public static PathRegistry.Snapshot snapshot(){return ACTIVE.current().snapshot();}
    static ExperienceEconomyConfig.Catalog economy(){return ACTIVE.current().economy();}
    static void publish(PathRegistry.Snapshot next){
        ACTIVE.publish(new Generation(Objects.requireNonNull(next),next.economy().catalog()));
    }
    static void clear(){ACTIVE.publish(empty());}
    /** Preserve pure ChannelEngine fixture/standalone configuration; never partially replace a live server generation. */
    static void installStandaloneEconomy(ExperienceEconomyConfig.Catalog next){
        if(ACTIVE.current().snapshot()!=null)throw new IllegalStateException("Live economy must be reloaded with the complete configuration");
        ACTIVE.publish(new Generation(null,Objects.requireNonNull(next)));
    }
}
