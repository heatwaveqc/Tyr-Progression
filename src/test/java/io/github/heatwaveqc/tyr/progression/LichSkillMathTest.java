package io.github.heatwaveqc.tyr.progression;
import io.github.heatwaveqc.tyr.progression.foundation.LichSkillMath;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class LichSkillMathTest{
 @Test void soulGainAndCapacityDoNotChangeNativeBase(){
    assertEquals(1200,LichSkillMath.capacity(1000,.2));assertEquals(1000,LichSkillMath.capacity(1000,0));
    assertEquals(120,LichSkillMath.gain(100,.2));assertEquals(0,LichSkillMath.gain(0,1));
 }
 @Test void soulSpecialistRanksReachTripleNativeReference(){
    for(int rank=0;rank<=5;rank++){
        assertEquals(1000+400*rank,LichSkillMath.capacity(1000,(40*rank)/100.0));
        assertEquals(100+40*rank,LichSkillMath.gain(100,(40*rank)/100.0));
    }
    assertEquals(3000,LichSkillMath.capacity(1000,LichSkillMath.soulRate(99,99,false)));
    assertEquals(300,LichSkillMath.gain(100,LichSkillMath.soulRate(99,99,false)));
    assertEquals(100,LichSkillMath.gain(100,Double.NaN));
    assertEquals(Integer.MAX_VALUE-1,LichSkillMath.capacity(Integer.MAX_VALUE-1,2));
 }
 @Test void soulDominionRespectsSeparateTierCeilingsAndEligibility(){
    for(int rank=0;rank<=5;rank++){
        assertEquals(1000*(1+rank),LichSkillMath.capacity(1000,LichSkillMath.soulRate(0,rank,true)));
        assertEquals(3000*(1+rank),LichSkillMath.capacity(1000,LichSkillMath.soulRate(2,rank,true)));
    }
    for(int rank=0;rank<=10;rank++){
        assertEquals(100+50*rank,LichSkillMath.gain(100,LichSkillMath.soulRate(0,rank*.5,true)));
        assertEquals(300+150*rank,LichSkillMath.gain(100,LichSkillMath.soulRate(2,rank*.5,true)));
    }
    assertEquals(3000,LichSkillMath.capacity(1000,LichSkillMath.soulRate(2,5,false)));
    assertEquals(300,LichSkillMath.gain(100,LichSkillMath.soulRate(99,99,false)));
    assertEquals(1800,LichSkillMath.gain(100,LichSkillMath.soulRate(99,99,true)));
    assertEquals(18_000,LichSkillMath.capacity(1000,LichSkillMath.soulRate(2,5,true)));
    assertEquals(18_000,LichSkillMath.capacity(1000,99));
    assertEquals(0,LichSkillMath.soulRate(Double.NaN,Double.POSITIVE_INFINITY,true));
    assertEquals(0,LichSkillMath.soulRate(-2,-5,true));
    assertEquals(0,LichSkillMath.gain(0,7));
    assertEquals(-1,LichSkillMath.capacity(-1,7));
    assertEquals(Integer.MAX_VALUE/2,LichSkillMath.capacity(Integer.MAX_VALUE/4,17));
    assertEquals(Integer.MAX_VALUE,LichSkillMath.gain(Integer.MAX_VALUE,7));
 }
 @Test void servantLimitNeverBypassesDisabledOrReducesNativeLimit(){
    assertEquals(12,LichSkillMath.servantLimit(10,2.9));
    assertEquals(64,LichSkillMath.servantLimit(60,16));
    assertEquals(80,LichSkillMath.servantLimit(80,16));
    assertEquals(0,LichSkillMath.servantLimit(0,16));
    assertEquals(10,LichSkillMath.servantLimit(10,Double.NaN));
 }
 @Test void rebateNeverFundsItself(){assertEquals(25,LichSkillMath.rebate(100,.25));assertEquals(25,LichSkillMath.rebate(100,1));assertEquals(0,LichSkillMath.rebate(1,1));}
 @Test void combatAndRescueBoundaries(){assertEquals(12,LichSkillMath.damage(10,.2,0),1e-5);assertEquals(5,LichSkillMath.damage(10,0,1),1e-5);
    assertTrue(LichSkillMath.rescue(false,true,true,true,1));assertFalse(LichSkillMath.rescue(true,true,true,true,1));assertFalse(LichSkillMath.rescue(false,true,false,true,1));assertFalse(LichSkillMath.rescue(false,true,true,false,1));}
 @Test void graveRegimentMatchesNativeUndeadFamiliesOnly(){
    String base="com.Polarice3.Goety.common.magic.spells.necromancy.";
    for(String name:java.util.List.of("ZombieSpell","SkeletonSpell","BlackguardSpell","VanguardSpell","ReaperSpell","WraithSpell","PhantomSpell","HauntedSkullSpell"))
        assertTrue(LichSkillMath.undeadSummonSpell(base+name));
    assertFalse(LichSkillMath.undeadSummonSpell(base+"KillingSpell"));
    assertFalse(LichSkillMath.undeadSummonSpell(base+"IceBouquetSpell"));
    assertFalse(LichSkillMath.undeadSummonSpell("other.ZombieSpell"));
    assertFalse(LichSkillMath.undeadSummonSpell(base+"ZombieSpellChild"));
    assertFalse(LichSkillMath.undeadSummonSpell(null));
    for(int rank=0;rank<=10;rank++){
        assertEquals(32+rank,LichSkillMath.servantLimit(32,rank));
        assertEquals(8+rank,LichSkillMath.servantLimit(8,rank));
    }
 }
 @Test void graveRegimentLifetimePreservesNativeSentinelsAndLongBounds(){
    for(int rank=0;rank<=10;rank++)
        assertEquals(1000L+100L*rank,LichSkillMath.servantLifetime(1000,rank/10.0));
    assertEquals(0,LichSkillMath.servantLifetime(0,1));
    assertEquals(-1,LichSkillMath.servantLifetime(-1,1));
    assertEquals(2000,LichSkillMath.servantLifetime(1000,2));
    assertEquals(1000,LichSkillMath.servantLifetime(1000,Double.NaN));
    assertEquals(Long.MAX_VALUE,LichSkillMath.servantLifetime(Long.MAX_VALUE,1));
 }
}
