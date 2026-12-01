package io.github.heatwaveqc.tyr.progression.foundation;

import java.util.UUID;
import java.util.function.Predicate;
import java.util.function.Consumer;

/** UUID-addressed relationship memory, independent of the entity's storage adapter. */
public final class FriendshipMemory {
    private FriendshipMemory(){}
    public static boolean contains(UUID player,Predicate<String> read){
        return player!=null&&read.test(player.toString());
    }
    public static void remember(UUID player,Consumer<String> write){
        if(player==null)throw new IllegalArgumentException("Missing friend UUID");
        write.accept(player.toString());
    }
}
