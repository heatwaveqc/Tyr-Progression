package io.github.heatwaveqc.tyr.progression.data;
import com.google.gson.JsonObject;
import io.github.heatwaveqc.tyr.progression.foundation.Condition;
import net.minecraft.server.level.ServerPlayer;
import java.util.List;
/** Purchase-only conditions for each next rank; never suppress an earned effect. */
public record RankPurchaseGate(String label,Condition<ServerPlayer> condition) {
    public static List<RankPurchaseGate> read(JsonObject skill,int maximum){
        return RankPurchaseSpec.gates(skill,maximum).stream()
            .map(g->new RankPurchaseGate(g.label(),Eligibility.parse(g.when()))).toList();
    }
}
