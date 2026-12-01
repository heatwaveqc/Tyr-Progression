package io.github.heatwaveqc.tyr.progression;

import io.github.heatwaveqc.tyr.progression.foundation.FriendshipMemory;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class FriendshipMemoryTest {
    @Test void individualFriendsAreIndependentAndIdempotent(){
        Set<String> data=new HashSet<>();
        UUID a=UUID.randomUUID(),b=UUID.randomUUID(),stranger=UUID.randomUUID();
        assertFalse(FriendshipMemory.contains(a,data::contains));
        FriendshipMemory.remember(a,data::add);
        FriendshipMemory.remember(a,data::add);
        FriendshipMemory.remember(b,data::add);
        assertEquals(2,data.size());
        var loaded=Set.copyOf(data);
        assertTrue(FriendshipMemory.contains(a,loaded::contains));
        assertTrue(FriendshipMemory.contains(b,loaded::contains));
        assertFalse(FriendshipMemory.contains(stranger,loaded::contains));
        assertFalse(FriendshipMemory.contains(null,loaded::contains));
        assertFalse(FriendshipMemory.contains(a,Set.of()::contains));
    }
    @Test void rejectsMissingIdentityAndUsesCanonicalKeys(){
        Set<String> data=new HashSet<>();
        UUID a=UUID.randomUUID();
        assertThrows(IllegalArgumentException.class,()->FriendshipMemory.remember(null,data::add));
        assertTrue(data.isEmpty());
        FriendshipMemory.remember(a,data::add);
        assertEquals(Set.of(a.toString()),data);
    }
}
