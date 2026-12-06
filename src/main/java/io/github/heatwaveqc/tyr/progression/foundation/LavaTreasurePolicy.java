package io.github.heatwaveqc.tyr.progression.foundation;

import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Validate exact supported table shape and add percentage points to one legal category. */
public final class LavaTreasurePolicy {
    private LavaTreasurePolicy(){}
    public static List<String> categories(JsonObject pool,String prefix){
        try{
            if(!pool.get("rolls").isJsonPrimitive()||!pool.get("rolls").getAsJsonPrimitive().isNumber()||
               pool.get("rolls").getAsDouble()!=1||
               (pool.has("bonus_rolls")&&(!pool.get("bonus_rolls").isJsonPrimitive()||
                !pool.get("bonus_rolls").getAsJsonPrimitive().isNumber()||pool.get("bonus_rolls").getAsDouble()!=0))||
               pool.has("conditions")&&!pool.getAsJsonArray("conditions").isEmpty())return List.of();
            var entries=pool.getAsJsonArray("entries");
            if(entries.size()!=3)return List.of();
            var categories=new ArrayList<String>();
            for(var row:entries){
                var e=row.getAsJsonObject();
                if(!e.get("type").getAsString().equals("minecraft:loot_table")||
                   e.has("conditions")&&!e.getAsJsonArray("conditions").isEmpty()||
                   !e.get("value").isJsonPrimitive()||!e.get("value").getAsJsonPrimitive().isString())return List.of();
                String key=e.get("value").getAsString();
                if(!key.startsWith(prefix))return List.of();
                categories.add(key.substring(prefix.length()));
            }
            return new HashSet<>(categories).equals(Set.of("fish","junk","treasure"))?List.copyOf(categories):List.of();
        }catch(RuntimeException malformed){return List.of();}
    }
    public static boolean eligible(int[] weights,int treasure){
        if(weights.length!=3||treasure<0||treasure>=3||weights[treasure]<=0)return false;
        long others=0;for(int i=0;i<3;i++){
            if(weights[i]<0)return false;
            if(i!=treasure)others+=weights[i];
        }
        return others>0;
    }
    public static int choose(int[] weights,int treasure,double bonus,double sample){
        if(!eligible(weights,treasure)||!Double.isFinite(bonus)||bonus<=0||!Double.isFinite(sample)||sample<0||sample>=1)return -1;
        long others=0;for(int i=0;i<3;i++)if(i!=treasure)others+=weights[i];
        double chance=Math.min(1,weights[treasure]/(double)(others+weights[treasure])+Math.min(1,bonus));
        if(sample<chance||chance>=1)return treasure;
        double remaining=(sample-chance)/(1-chance)*others;
        int last=-1;
        for(int i=0;i<3;i++)if(i!=treasure&&weights[i]>0){
            last=i;remaining-=weights[i];if(remaining<0)return i;
        }
        return last;
    }
}
