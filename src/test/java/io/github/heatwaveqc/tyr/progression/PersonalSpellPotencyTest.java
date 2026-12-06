package io.github.heatwaveqc.tyr.progression;

import io.github.heatwaveqc.tyr.progression.data.MechanicalSpec;
import io.github.heatwaveqc.tyr.progression.data.PathJson;
import com.google.gson.JsonParser;
import io.github.heatwaveqc.tyr.progression.foundation.MagicAffinityMath;
import io.github.heatwaveqc.tyr.progression.model.Definition;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PersonalSpellPotencyTest {
    private static final String GROUP="example:elemental";
    @Test void everyGeneralAndSpecialtyRankStacksOnlyOnce(){
        for(int general=0;general<=10;general++)
            for(int first=0;first<=10;first++)
                for(int second=0;second<=10;second++){
                    double signed=MagicAffinityMath.combine(List.of(
                        new MagicAffinityMath.Contribution("",general*.2),
                        new MagicAffinityMath.Contribution(GROUP,first*.1),
                        new MagicAffinityMath.Contribution(GROUP,second*.1)));
                    assertEquals(10*(1+general*.2+Math.max(first,second)*.1),
                        MagicAffinityMath.apply(10,signed),1e-9);
                }
    }
    @Test void existingSignedEffectsAndPositiveBasePolicy(){
        double rate=MagicAffinityMath.combine(List.of(new MagicAffinityMath.Contribution("",2),
            new MagicAffinityMath.Contribution(GROUP,1),new MagicAffinityMath.Contribution("",-.75)));
        assertEquals(32.5,MagicAffinityMath.apply(10,rate),1e-9);
        assertEquals(40,MagicAffinityMath.apply(10,3),1e-9);
        assertEquals(45,MagicAffinityMath.apply(10,3)+5,1e-9); // Ars flat native bonus afterward
        assertEquals(0,MagicAffinityMath.apply(0,3),1e-9);
        assertEquals(-1,MagicAffinityMath.apply(-1,3),1e-9);
    }
    private Definition.Effect effect(String provider){
        return new Definition.Effect("magic_personal_spell_potency","","add_value",provider,"","",.2,0,false,false,Map.of());
    }
    private Definition.Path parse(String type,String target){
        var source=JsonParser.parseString("""
            {"schema":1,"rank_xp":[0],"skills":[{"id":"test:potency","max_rank":10,
             "effects":[{"type":"%s","target":"%s","per_rank":0.2}]}]}
            """.formatted(type,target)).getAsJsonObject();
        return PathJson.read("test:dragon",source);
    }
    @Test void actualPathParserAcceptsProviderIdAndRetainsItsIdentity(){
        for(String provider:List.of("irons_spellbooks","ars_nouveau")){
            var effect=parse("magic_personal_spell_potency",provider).skills().getFirst().effects().getFirst();
            assertEquals(provider,effect.selector());
            assertEquals(2.0,effect.amountPerRank()*10,1e-9);
        }
    }
    @Test void providerGrammarIsOptInAndRejectsInvalidSelectors(){
        for(String invalid:List.of("*","","#ars_nouveau:all","ars_nouveau:spell","Ars_Nouveau","ars/nouveau"))
            assertThrows(IllegalArgumentException.class,()->parse("magic_personal_spell_potency",invalid));
        assertThrows(IllegalArgumentException.class,()->parse("magic_resource_capacity","ars_nouveau"));
        assertDoesNotThrow(()->parse("magic_resource_capacity","rootsclassic:terra"));
        assertThrows(IllegalArgumentException.class,()->parse("melee_bonus","ars_nouveau"));
    }
    @Test void exactProviderNotDamageTypeOrWildcard(){
        assertTrue(MechanicalSpec.known("magic_personal_spell_potency"));
        assertDoesNotThrow(()->MechanicalSpec.validate(effect("irons_spellbooks")));
        assertDoesNotThrow(()->MechanicalSpec.validate(effect("ars_nouveau")));
        for(String invalid:List.of("*","","#ars_nouveau:all","ars_nouveau:spell"))
            assertThrows(IllegalArgumentException.class,()->MechanicalSpec.validate(effect(invalid)));
    }
}
