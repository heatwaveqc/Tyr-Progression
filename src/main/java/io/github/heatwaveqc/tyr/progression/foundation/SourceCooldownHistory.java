package io.github.heatwaveqc.tyr.progression.foundation;

import io.github.heatwaveqc.tyr.library.time.TimestampCooldowns;
import java.util.Set;
import java.util.UUID;

/** Progression source timestamps; lifecycle and keys remain product-owned. */
public final class SourceCooldownHistory {
    private final TimestampCooldowns<UUID,String> history=new TimestampCooldowns<>();
    public boolean claim(UUID player,String key,long now,int ticks){return history.claim(player,key,now,ticks);}
    public Set<String> keys(UUID player){return history.keys(player);}
    public Long last(UUID player,String key){return history.last(player,key);}
    public void reset(UUID player,String key,Long expected){history.reset(player,key,expected);}
    public void forget(UUID player){history.forget(player);}
    public void clear(){history.clear();}
}
