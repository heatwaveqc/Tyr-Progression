package io.github.heatwaveqc.tyr.progression.compat.physiology;

import io.github.heatwaveqc.tyr.progression.compat.physiology.NativePhysiologyPolicy.Form;
import io.github.heatwaveqc.tyr.progression.compat.physiology.NativePhysiologyPolicy.Presence;
import io.github.heatwaveqc.tyr.progression.compat.physiology.NativePhysiologyPolicy.Snapshot;
import io.github.heatwaveqc.tyr.library.compat.physiology.NativePhysiologyState;
import java.util.EnumMap;
import net.minecraft.server.level.ServerPlayer;

/** Compatibility facade; all authoritative provider observations come from Tyr Library. */
public final class NativePhysiologyObservations {
    private NativePhysiologyObservations(){}
    public static Snapshot observe(ServerPlayer player){
        var shared=io.github.heatwaveqc.tyr.library.compat.physiology.NativePhysiologyObservations.observe(player);
        var found=new EnumMap<Form,Presence>(Form.class);
        for(var form:Form.values())
            found.put(form,Presence.valueOf(shared.get(NativePhysiologyState.Form.valueOf(form.name())).name()));
        return new Snapshot(found);
    }
}
