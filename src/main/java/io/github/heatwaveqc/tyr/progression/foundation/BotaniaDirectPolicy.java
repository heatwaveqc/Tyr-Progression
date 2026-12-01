package io.github.heatwaveqc.tyr.progression.foundation;

import java.util.Set;

/** Only the audited personal item origins, never an arbitrary mana requester. */
public final class BotaniaDirectPolicy {
    private BotaniaDirectPolicy(){}
    private static final Set<String> ACTIONS=Set.of(
        "botania:dirt_rod","botania:cobble_rod","botania:skydirt_rod","botania:water_rod",
        "botania:tornado_rod","botania:fire_rod","botania:rainbow_rod",
        "botania:smelt_rod","botania:terraform_rod","botania:missile_rod",
        "botania:gravity_rod","botania:exchange_rod","botania:divining_rod","botania:flugel_eye","botania:king_key","botania:infinite_fruit","botania:terra_sword","botania:star_sword","botania:thunder_sword","botania:mana_gun","botania:ender_hand","botania:loki_ring","botania:aesir_ring","botania:astrolabe");
    public static boolean accepted(String id,boolean completed){
        return completed&&id!=null&&ACTIONS.contains(id);
    }
    public static boolean changedMotion(double x,double y,double z,boolean unchanged){
        return Double.isFinite(x)&&Double.isFinite(y)&&Double.isFinite(z)&&!unchanged;
    }
    public static boolean activation(boolean before,boolean after){return !before&&after;}
}
