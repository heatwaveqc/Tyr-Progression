package io.github.heatwaveqc.tyr.progression.runtime;

import net.minecraft.server.level.ServerPlayer;
import java.util.Map;
import java.util.Set;

/** Trusted action catalog; command and packet delivery share the compiled route. */
public final class ActiveActions {
    private ActiveActions(){}
    public record Spec(String success,String unavailable){}
    private static final Map<String,Spec> ACTIONS=Map.of(
        "blink",new Spec("Blink","Blink blocked, unavailable or cooling down"));
    public static Set<String> keys(){return ACTIONS.keySet();}
    public static boolean known(String action){return ACTIONS.containsKey(action);}
    public static Spec spec(String action){return ACTIONS.get(action);}
    static String route(String action){return "action:"+action;}
    public static boolean invoke(ServerPlayer p,String action){
        if(!known(action))return false;
        boolean[] result={false};
        EffectHandlers.dispatch(p,route(action),(handler,e,rank)->{if(!result[0])result[0]=handler.invoke(p,e,rank);});
        return result[0];
    }
}
