package io.github.heatwaveqc.tyr.progression;
import io.github.heatwaveqc.tyr.progression.foundation.SoulHarvestPolicy;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class SoulHarvestPolicyTest {
    @Test void collectionRequiresAllNineAtFiveEach(){
        var counts=new HashMap<String,Integer>();
        assertEquals(9,SoulHarvestPolicy.SPIRITS.size());
        SoulHarvestPolicy.SPIRITS.forEach(id->counts.put(id,5));
        assertTrue(SoulHarvestPolicy.collection(counts));
        counts.put("malum:umbral_spirit",4);assertFalse(SoulHarvestPolicy.collection(counts));
        counts.remove("malum:umbral_spirit");assertFalse(SoulHarvestPolicy.collection(counts));
    }
    @Test void exactFistAndSpellModesNeverBorrowEachOther(){
        var fist=Map.of("attack_mode","fist");
        var spells=Map.of("attack_mode","spell","spells","goety:killing_focus,goety:leeching_focus");
        assertTrue(SoulHarvestPolicy.matches(fist,true,null));
        assertFalse(SoulHarvestPolicy.matches(fist,false,"goety:killing_focus"));
        assertTrue(SoulHarvestPolicy.matches(spells,false,"goety:leeching_focus"));
        assertFalse(SoulHarvestPolicy.matches(spells,true,null));
        assertFalse(SoulHarvestPolicy.matches(spells,false,"goety:zombie_focus"));
        assertNull(SoulHarvestPolicy.nativeSpell("unknown.Spell"));
        assertEquals("goety:killing_focus",SoulHarvestPolicy.nativeSpell("com.Polarice3.Goety.common.magic.spells.necromancy.KillingSpell"));
        assertNull(SoulHarvestPolicy.nativeSpell("com.Polarice3.Goety.common.magic.spells.necromancy.KillingSpellExtension"));
    }
}
