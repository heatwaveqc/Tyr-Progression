package io.github.heatwaveqc.tyr.progression;

import io.github.heatwaveqc.tyr.progression.data.MagicActionIdentity.Evidence;
import io.github.heatwaveqc.tyr.progression.data.MagicAffinityCatalog.Action;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.NativeMagicIdentity;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** Dependency-free stand-ins for the exact reflective component shape, not loaded Primal tests. */
public class PrimalDirectIdentityTest {
    public record Source(String id){public String getId(){return id;}}
    public record Component(boolean active,Source source){
        public boolean isActive(){return active;}
        public Source getSource(){return source;}
    }
    public record Configured(Component component){public Component getComponent(){return component;}}
    public record Package(Configured vehicle,Configured payload){}
    private static Package spell(boolean vehicle,boolean payload,String source){
        return new Package(new Configured(new Component(vehicle,new Source("primalmagick:earth"))),
            new Configured(new Component(payload,new Source(source))));
    }
    @Test void activePayloadRatherThanVehicleDeterminesDirectIdentity(){
        for(String source:List.of("earth","sea","sky","sun","moon","blood","infernal","void","hallowed")){
            var action=NativeMagicIdentity.primalDirect(spell(true,true,"primalmagick:"+source));
            assertNotNull(action);
            assertEquals("primalmagick",action.provider());
            assertEquals(Evidence.NATIVE_EFFECT_RETURN,action.evidence());
            assertEquals(List.of(new Action("payload_source","primalmagick:"+source)),action.actions());
        }
    }
    @Test void inactiveAndIncompletePackagesNeverObserve(){
        assertNull(NativeMagicIdentity.primalDirect(spell(false,true,"primalmagick:holy")));
        assertNull(NativeMagicIdentity.primalDirect(spell(true,false,"primalmagick:hallowed")));
        assertNull(NativeMagicIdentity.primalDirect(new Package(null,null)));
        assertNull(NativeMagicIdentity.primalDirect(spell(true,true,"not an id")));
        assertNull(NativeMagicIdentity.primalDirect(null));
        // Existing paid classification remains unchanged.
        assertEquals(Evidence.PAID_EFFECT_RETURN,NativeMagicIdentity.primal(spell(true,false,"primalmagick:hallowed")).evidence());
    }
}
