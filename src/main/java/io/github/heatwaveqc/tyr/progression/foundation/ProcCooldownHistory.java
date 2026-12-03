package io.github.heatwaveqc.tyr.progression.foundation;

import io.github.heatwaveqc.tyr.library.time.DeadlineCooldowns;
import java.util.Map;
import java.util.UUID;

/** Progression's transient occurrence deadlines; retain the original pruning threshold. */
public final class ProcCooldownHistory {
    private final DeadlineCooldowns<UUID,String> history=new DeadlineCooldowns<>(256);
    public Map<String,Long> observe(UUID player,long now){return history.observe(player,now);}
    public void forget(UUID player){history.forget(player);}
    public void clear(){history.clear();}
}
