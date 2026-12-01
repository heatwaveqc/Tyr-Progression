package io.github.heatwaveqc.tyr.progression;

import io.github.heatwaveqc.tyr.progression.foundation.FriendshipMemory;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class FriendshipMemoryTest {
    @Test void individualFriendsArePersistentIndependentAndIdempotent(){
        var data=new CompoundTag();
        UUID a=UUID.randomUUID(),b=UUID.randomUUID(),stranger=UUID.randomUUID();
        assertFalse(FriendshipMemory.contains(data,a));
        FriendshipMemory.remember(data,a);
        FriendshipMemory.remember(data,a);
        FriendshipMemory.remember(data,b);
        var loaded=data.copy();
        assertTrue(FriendshipMemory.contains(loaded,a));
        assertTrue(FriendshipMemory.contains(loaded,b));
        assertFalse(FriendshipMemory.contains(loaded,stranger));
        assertFalse(FriendshipMemory.contains(loaded,null));
        assertFalse(FriendshipMemory.contains(new CompoundTag(),a));
    }
    @Test void missingOrMalformedMemoryFailsClosedAndCanBeRepaired(){
        var data=new CompoundTag();
        UUID a=UUID.randomUUID();
        data.putString("tyr_progression:personal_friends","invalid");
        assertFalse(FriendshipMemory.contains(data,a));
        FriendshipMemory.remember(data,a);
        assertTrue(FriendshipMemory.contains(data,a));
        assertThrows(IllegalArgumentException.class,()->FriendshipMemory.remember(data,null));
    }
}
