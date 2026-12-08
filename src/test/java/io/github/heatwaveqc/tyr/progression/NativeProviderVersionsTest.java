package io.github.heatwaveqc.tyr.progression;

import io.github.heatwaveqc.tyr.progression.foundation.NativeProviderVersions;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class NativeProviderVersionsTest {
    @Test void goetyAndWhiteArenaAdmitOnlyExactAuditedVersions(){
        assertTrue(NativeProviderVersions.goety("3.2.2"));
        assertTrue(NativeProviderVersions.goety("3.2.3"));
        assertFalse(NativeProviderVersions.goety("3.2.30"));
        assertFalse(NativeProviderVersions.goety("3.2.3+other"));
        assertFalse(NativeProviderVersions.goety(null));
        assertTrue(NativeProviderVersions.bumblezoneWhite("7.17.3+1.21.1-neoforge"));
        assertTrue(NativeProviderVersions.bumblezoneWhite("7.20.2+1.21.1-neoforge"));
        assertFalse(NativeProviderVersions.bumblezoneWhite("7.20.2"));
        assertFalse(NativeProviderVersions.bumblezoneWhite("7.20.3+1.21.1-neoforge"));
        assertFalse(NativeProviderVersions.bumblezoneWhite(null));
    }
    @Test void mahouUsesNativeLoaderMetadataRatherThanDisplayRelease(){
        assertTrue(NativeProviderVersions.mahou("1.21.1-v1.36.31"));
        assertFalse(NativeProviderVersions.mahou("1.36.31"));
        assertFalse(NativeProviderVersions.mahou("1.21.1-v1.36.310"));
        assertFalse(NativeProviderVersions.mahou("1.21.4-v1.36.31"));
        assertFalse(NativeProviderVersions.mahou(null));
    }
    @Test void dracolichGeckoLibAdmitsOnlyAuditedReleases(){
        assertTrue(NativeProviderVersions.dracolichGeckoLib("4.9.3"));
        assertTrue(NativeProviderVersions.dracolichGeckoLib("4.9.6"));
        assertFalse(NativeProviderVersions.dracolichGeckoLib("4.9.5"));
        assertFalse(NativeProviderVersions.dracolichGeckoLib("4.9.7"));
        assertFalse(NativeProviderVersions.dracolichGeckoLib(null));
    }
    @Test void forbiddenMagicRequiresAReviewedPair(){
        assertTrue(NativeProviderVersions.forbiddenPair("0.5.39+mc1.21.1","0.5.37+mc1.21.1"));
        assertTrue(NativeProviderVersions.forbiddenPair("0.5.42","0.5.42+mc1.21.1"));
        assertFalse(NativeProviderVersions.forbiddenPair("0.5.39","0.5.42"));
        assertFalse(NativeProviderVersions.forbiddenPair("0.5.42","0.5.37"));
        assertFalse(NativeProviderVersions.forbiddenPair(null,"0.5.42"));
        assertFalse(NativeProviderVersions.forbiddenPair("0.5.42",null));
        assertFalse(NativeProviderVersions.forbiddenPair("0.5.42","0.5.42+mc1.21.4"));
    }
    @Test void witcheryAndDragonUseExactCandidateVersions(){
        assertTrue(NativeProviderVersions.witchery("0.5.39+mc1.21.1"));
        assertTrue(NativeProviderVersions.witchery("0.5.42+mc1.21.1"));
        assertTrue(NativeProviderVersions.witchery("0.5.42"));
        assertFalse(NativeProviderVersions.witchery("0.5.42+mc1.21.4"));
        assertFalse(NativeProviderVersions.witchery("0.5.420"));
        assertFalse(NativeProviderVersions.witchery(null));
        assertTrue(NativeProviderVersions.forbiddenMagic("0.5.37+mc1.21.1"));
        assertTrue(NativeProviderVersions.forbiddenMagic("0.5.42+mc1.21.1"));
        assertFalse(NativeProviderVersions.forbiddenMagic("0.5.39"));
        assertFalse(NativeProviderVersions.forbiddenMagic("0.5.43"));
        assertTrue(NativeProviderVersions.dragon("2.0.74"));
        assertTrue(NativeProviderVersions.dragon("2.0.76"));
        assertFalse(NativeProviderVersions.dragon("2.0.760"));
        assertFalse(NativeProviderVersions.dragon(null));
    }
    @Test void exactElementalPotencyPairsRemainActive(){
        assertTrue(NativeProviderVersions.arsAffinity("5.13.5","ars_elemental","0.7.11.3"));
        assertTrue(NativeProviderVersions.arsAffinity("5.14.0","ars_elemental","0.7.11.3"));
        assertTrue(NativeProviderVersions.arsAffinity("5.14.0","ars_nouveau",null));
        assertFalse(NativeProviderVersions.arsAffinity("5.14.0","ars_elemental",null));
        assertFalse(NativeProviderVersions.arsAffinity("5.14.0","ars_elemental","0.7.11.4"));
        assertFalse(NativeProviderVersions.arsAffinity("5.13.5","ars_elemental","0.7.11.4"));
        assertFalse(NativeProviderVersions.arsAffinity("5.14.0","unknown_addon","0.7.11.3"));
        assertFalse(NativeProviderVersions.arsAffinity("5.14.1","ars_nouveau",null));
        assertFalse(NativeProviderVersions.arsAffinity(null,"ars_elemental","0.7.11.3"));
    }
    @Test void neoRetainsReviewedVersionsOnly(){
        assertFalse(NativeProviderVersions.neoActions("1.1.53"));
        assertTrue(NativeProviderVersions.neoActions("1.1.54"));
        assertTrue(NativeProviderVersions.neoActions("1.1.55"));
        assertTrue(NativeProviderVersions.neoBossAndWell("1.1.53"));
        assertTrue(NativeProviderVersions.neoBossAndWell("1.1.54"));
        assertTrue(NativeProviderVersions.neoBossAndWell("1.1.55"));
        assertFalse(NativeProviderVersions.neoBossAndWell("1.1.56"));
        assertFalse(NativeProviderVersions.neoActions(null));
    }
    @Test void botaniaBaseAndAddonAreIndependent(){
        assertTrue(NativeProviderVersions.botania("2.0.2"));
        assertTrue(NativeProviderVersions.botania("3.0.1"));
        assertFalse(NativeProviderVersions.botania("3.0.2"));
        assertFalse(NativeProviderVersions.botania(null));
        assertTrue(NativeProviderVersions.extraBotaniaActions("2.0.2","1.0.4"));
        assertTrue(NativeProviderVersions.extraBotaniaActions("3.0.1","1.0.4"));
        assertFalse(NativeProviderVersions.extraBotaniaActions("3.0.1","1.0.5"));
        assertFalse(NativeProviderVersions.extraBotaniaActions("3.0.2","1.0.4"));
        assertFalse(NativeProviderVersions.extraBotaniaActions("3.0.1",null));
        assertFalse(NativeProviderVersions.extraBotaniaActions("2.0.2","1.0.5"));
    }
}
