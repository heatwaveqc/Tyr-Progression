package io.github.heatwaveqc.tyr.progression.core;

import java.util.Collection;
import java.util.List;

/** Pure stage policy. A graduation decision belongs to NewbieMode, not callers. */
public final class NewbieBoundary {
    private NewbieBoundary(){}
    public static final List<String> DEFAULT_DENIED_DIMENSIONS=List.of("minecraft:the_nether","minecraft:the_end");
    public static boolean validDeniedDimension(Object value){
        return value instanceof String id && !id.equals("minecraft:overworld")
            && id.matches("[a-z0-9_.-]+:[a-z0-9_./-]+");
    }
    public static boolean mayEnter(boolean newbie,String destination,Collection<? extends String> denied){
        return !newbie || destination.equals("minecraft:overworld") || !denied.contains(destination);
    }
    public static boolean mayTravel(boolean newbie,String origin,String destination,Collection<? extends String> denied){
        return origin.equals(destination) || mayEnter(newbie,destination,denied);
    }
    public static boolean mayInitiate(boolean newbie,boolean creative,boolean spectator,boolean alive,boolean fake){
        return !newbie && !creative && !spectator && alive && !fake;
    }
}
