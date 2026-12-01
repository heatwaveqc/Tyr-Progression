package io.github.heatwaveqc.tyr.progression.foundation;

import java.util.Set;

/** Only the audited personal item origins, never an arbitrary mana requester. */
public final class BotaniaDirectPolicy {
    private BotaniaDirectPolicy(){}
    private static final Set<String> RODS=Set.of(
        "botania:dirt_rod","botania:cobble_rod","botania:skydirt_rod","botania:water_rod",
        "botania:tornado_rod","botania:fire_rod","botania:rainbow_rod",
        "botania:smelt_rod","botania:terraform_rod","botania:missile_rod");
    public static boolean accepted(String id,boolean completed){
        return completed&&id!=null&&RODS.contains(id);
    }
    public static boolean activation(boolean before,boolean after){return !before&&after;}
}
