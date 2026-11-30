package io.github.heatwaveqc.tyr.progression.data;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Pure authored schedule and criterion shape validation; no Minecraft types. */
public final class RankPurchaseSpec {
    private RankPurchaseSpec(){}
    public record Gate(String label,JsonElement when){}
    public record Grant(String advancement,String criterion,JsonElement when){}
    public static List<Gate> gates(JsonObject skill,int maximum){
        if(!skill.has("rank_purchase_when"))return List.of();
        var raw=skill.getAsJsonArray("rank_purchase_when");
        if(raw.size()!=maximum||skill.has("auto_achievements")||skill.has("auto_ranks"))
            throw new IllegalArgumentException("Rank purchase conditions must cover every paid rank");
        var out=new ArrayList<Gate>();
        for(var row:raw){
            var object=row.getAsJsonObject();
            if(!object.keySet().equals(Set.of("label","when"))||
                !object.get("label").isJsonPrimitive()||!object.get("label").getAsJsonPrimitive().isString()
                ||!object.get("when").isJsonObject())
                throw new IllegalArgumentException("Invalid rank purchase condition fields");
            String label=object.get("label").getAsString();
            if(label.isBlank()||label.length()>240||label.chars().anyMatch(Character::isISOControl))
                throw new IllegalArgumentException("Invalid rank purchase condition label");
            out.add(new Gate(label,object.get("when").deepCopy()));
        }
        return List.copyOf(out);
    }
    public static List<Grant> grants(JsonObject path){
        if(!path.has("advancement_criterion_grants"))return List.of();
        var raw=path.getAsJsonArray("advancement_criterion_grants");
        if(raw.size()>16)throw new IllegalArgumentException("Too many advancement criterion grants");
        var out=new ArrayList<Grant>();var seen=new HashSet<String>();
        for(var row:raw){
            var j=row.getAsJsonObject();
            if(!j.keySet().equals(Set.of("advancement","criterion","when"))||!j.get("when").isJsonObject())
                throw new IllegalArgumentException("Invalid advancement criterion grant fields");
            String id=j.get("advancement").getAsString(),criterion=j.get("criterion").getAsString();
            if(!id.matches("[a-z0-9_.-]+:[a-z0-9_./-]+")||id.length()>256
                ||!criterion.matches("tyr_progression_[a-z0-9_]{1,80}")||!seen.add(id+"/"+criterion))
                throw new IllegalArgumentException("Invalid or duplicate Path criterion grant");
            out.add(new Grant(id,criterion,j.get("when").deepCopy()));
        }
        return List.copyOf(out);
    }
}
