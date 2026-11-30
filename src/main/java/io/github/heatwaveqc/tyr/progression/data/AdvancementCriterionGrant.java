package io.github.heatwaveqc.tyr.progression.data;
import com.google.gson.JsonObject;
import io.github.heatwaveqc.tyr.progression.foundation.Condition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import java.util.List;
/** Path-owned alternative advancement criterion. Runtime only accepts impossible triggers. */
public record AdvancementCriterionGrant(ResourceLocation advancement,String criterion,Condition<ServerPlayer> condition) {
    public static List<AdvancementCriterionGrant> read(JsonObject path){
        return RankPurchaseSpec.grants(path).stream().map(g->new AdvancementCriterionGrant(
            ResourceLocation.parse(g.advancement()),g.criterion(),Eligibility.parse(g.when()))).toList();
    }
}
