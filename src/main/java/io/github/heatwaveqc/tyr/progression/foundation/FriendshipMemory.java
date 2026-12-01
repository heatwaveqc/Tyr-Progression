package io.github.heatwaveqc.tyr.progression.foundation;

import java.util.UUID;
import net.minecraft.nbt.CompoundTag;

/** Entity-local, permanent, independent player relationships. No owner or Path lookup. */
public final class FriendshipMemory {
    private FriendshipMemory(){}
    private static final String FRIENDS="tyr_progression:personal_friends";
    public static boolean contains(CompoundTag data,UUID player){
        return player!=null&&data.getCompound(FRIENDS).getBoolean(player.toString());
    }
    public static void remember(CompoundTag data,UUID player){
        if(player==null)throw new IllegalArgumentException("Missing friend UUID");
        var friends=data.getCompound(FRIENDS);
        friends.putBoolean(player.toString(),true);
        data.put(FRIENDS,friends);
    }
}
