package io.github.heatwaveqc.tyr.progression;
import io.github.heatwaveqc.tyr.progression.mxp.core.AnsThriftMath;
import io.github.heatwaveqc.tyr.progression.mxp.core.AnsThriftMath.Leg;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class AnsPaymentOwnershipTest{
    @Test void onlySharedNativeSchoolsAreHeld(){
        assertTrue(AnsThriftMath.nativeQuoteHeld("ars_nouveau:spell",true));
        assertTrue(AnsThriftMath.nativeQuoteHeld("irons_spellbooks:spell",true));
        assertFalse(AnsThriftMath.nativeQuoteHeld("ars_nouveau:spell",false));
        for(String source:List.of("psi:cad_cast","rootsclassic:terra","goety:soul_energy","hexcasting:media","mahoutsukai:personal_mana"))
            assertFalse(AnsThriftMath.nativeQuoteHeld(source,true));
    }
    @Test void receiptUsesTypedActualPaymentNotVisiblePool(){
        var split=List.of(new Leg("ARS_MANA",7),new Leg("IRONS_MANA",11));
        assertEquals(18,AnsThriftMath.settledMana(split,List.of(new Leg("IRONS_MANA",11),new Leg("ARS_MANA",7))));
        assertEquals(0,AnsThriftMath.settledMana(split,List.of(new Leg("ARS_MANA",18))));
        assertEquals(0,AnsThriftMath.settledMana(split,List.of(new Leg("ARS_MANA",7),new Leg("IRONS_MANA",10))));
        assertEquals(0,AnsThriftMath.settledMana(split,List.of(new Leg("ARS_MANA",7),new Leg("IRONS_MANA",11),new Leg("LP",1))));
        assertEquals(7,AnsThriftMath.settledMana(List.of(new Leg("ARS_MANA",7),new Leg("IRONS_MANA",0)),List.of(new Leg("ARS_MANA",7))));
        assertEquals(0,AnsThriftMath.settledMana(List.of(new Leg("ARS_MANA",0)),List.of()));
        assertEquals(0,AnsThriftMath.settledMana(split,null));
    }
}
