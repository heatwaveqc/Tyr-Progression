package io.github.heatwaveqc.tyr.progression.core;

import java.util.Collection;
import java.util.List;

/** Pure stage policy. A graduation decision belongs to NewbieMode, not callers. */
public final class NewbieBoundary {
    private NewbieBoundary(){}
    // Owner 2026-11-30: unify Newbie and Weeping Angels destination policies (#236/#387/#742).
    public static final List<String> DEFAULT_ALLOWED_DIMENSIONS=List.of(
        "minecraft:overworld","aether:the_aether","the_bumblezone:the_bumblezone",
        "twilightforest:twilight_forest","theaurorian:the_aurorian",
        "eternal_starlight:starlight","unicornacademy:unicorn_island");
    public static boolean validAllowedDimension(Object value){
        return value instanceof String id && id.matches("[a-z0-9_.-]+:[a-z0-9_./-]+");
    }
    public static boolean mayEnter(boolean newbie,String destination,Collection<? extends String> allowed){
        // Overworld is the mandatory safe return destination even with an empty list.
        return !newbie || destination.equals("minecraft:overworld") || allowed.contains(destination);
    }
    public static boolean mayTravel(boolean newbie,String origin,String destination,Collection<? extends String> allowed){
        return origin.equals(destination) || mayEnter(newbie,destination,allowed);
    }
    public static boolean mayInitiate(boolean newbie,boolean creative,boolean spectator,boolean alive,boolean fake){
        return !newbie && !creative && !spectator && alive && !fake;
    }
}
