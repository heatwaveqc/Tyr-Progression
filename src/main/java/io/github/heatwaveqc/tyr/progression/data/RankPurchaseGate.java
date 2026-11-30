package io.github.heatwaveqc.tyr.progression.data;

import com.google.gson.JsonObject;
import io.github.heatwaveqc.tyr.progression.foundation.Condition;
import net.minecraft.server.level.ServerPlayer;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Purchase-only conditions for each next rank; never suppress an earned effect. */
public record RankPurchaseGate(String label,Condition<ServerPlayer> condition) {
    public static List<RankPurchaseGate> read(JsonObject skill,int maximum){
        if(!skill.has("rank_purchase_when"))return List.of();
        var raw=skill.getAsJsonArray("rank_purchase_when");
        if(raw.size()!=maximum||skill.has("auto_achievements")||skill.has("auto_ranks"))
            throw new IllegalArgumentException("Rank purchase conditions must cover every paid rank");
        var out=new ArrayList<RankPurchaseGate>();
        for(var row:raw){
            var object=row.getAsJsonObject();
            if(!object.keySet().equals(Set.of("label","when"))||
                !object.get("label").isJsonPrimitive()||!object.get("label").getAsJsonPrimitive().isString())
                throw new IllegalArgumentException("Invalid rank purchase condition fields");
            String label=object.get("label").getAsString();
            if(label.isBlank()||label.length()>240||label.chars().anyMatch(Character::isISOControl))
                throw new IllegalArgumentException("Invalid rank purchase condition label");
            out.add(new RankPurchaseGate(label,Eligibility.parse(object.get("when"))));
        }
        return List.copyOf(out);
    }
}
