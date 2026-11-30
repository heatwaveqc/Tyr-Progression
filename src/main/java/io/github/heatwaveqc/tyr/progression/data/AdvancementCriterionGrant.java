package io.github.heatwaveqc.tyr.progression.data;

import com.google.gson.JsonObject;
import io.github.heatwaveqc.tyr.progression.foundation.Condition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Path-owned alternative advancement criterion. Runtime only accepts impossible triggers. */
public record AdvancementCriterionGrant(ResourceLocation advancement,String criterion,Condition<ServerPlayer> condition) {
    public static List<AdvancementCriterionGrant> read(JsonObject path){
        if(!path.has("advancement_criterion_grants"))return List.of();
        var raw=path.getAsJsonArray("advancement_criterion_grants");
        if(raw.size()>16)throw new IllegalArgumentException("Too many advancement criterion grants");
        var out=new ArrayList<AdvancementCriterionGrant>();
        var seen=new HashSet<String>();
        for(var row:raw){
            var j=row.getAsJsonObject();
            if(!j.keySet().equals(Set.of("advancement","criterion","when")))
                throw new IllegalArgumentException("Invalid advancement criterion grant fields");
            var id=ResourceLocation.parse(j.get("advancement").getAsString());
            String criterion=j.get("criterion").getAsString();
            if(!criterion.matches("tyr_progression_[a-z0-9_]{1,80}")||!seen.add(id+"/"+criterion))
                throw new IllegalArgumentException("Invalid or duplicate Path criterion grant");
            out.add(new AdvancementCriterionGrant(id,criterion,Eligibility.parse(j.get("when"))));
        }
        return List.copyOf(out);
    }
}
