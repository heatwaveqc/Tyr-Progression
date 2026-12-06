package io.github.heatwaveqc.tyr.progression.runtime;

import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import io.github.heatwaveqc.tyr.library.scope.InvocationScope;
import io.github.heatwaveqc.tyr.progression.foundation.LavaTreasurePolicy;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntry;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntryContainer;
import net.minecraft.world.level.storage.loot.entries.NestedLootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

/** Original legal category selection; native entry, table/entry functions and global loot modifiers remain in place. */
public final class LavaTreasureRuntime {
    private LavaTreasureRuntime(){}
    private static final Map<String,String> ROOTS=Map.of(
        "lavafishing:gameplay/fishing/lava/fishing","lavafishing:gameplay/fishing/lava/",
        "lavafishing:gameplay/fishing/nether/fishing","lavafishing:gameplay/fishing/nether/",
        "aquaculture:gameplay/fishing/lava/fishing","aquaculture:gameplay/fishing/lava/",
        "aquaculture:gameplay/fishing/nether/fishing","aquaculture:gameplay/fishing/nether/",
        "netherdepthsupgrade:gameplay/lava_fishing","netherdepthsupgrade:gameplay/lava_fishing/",
        "netherdepthsupgrade:gameplay/nether_fishing","netherdepthsupgrade:gameplay/nether_fishing/");
    private record Frame(LootPool pool,LootContext context,String prefix,double bonus){}
    private static final InvocationScope<Frame> SCOPE=new InvocationScope<>();
    public static void around(LootTable table,List<LootPool> pools,LootContext context,Runnable original){
        Frame frame=new Frame(null,context,"",0);
        var id=table.getLootTableId();
        String prefix=id==null?null:ROOTS.get(id.toString());
        if(prefix!=null&&pools.size()==1&&context.getParamOrNull(LootContextParams.THIS_ENTITY) instanceof FishingHook hook&&
           context.getParamOrNull(LootContextParams.ATTACKING_ENTITY) instanceof ServerPlayer p&&hook.getPlayerOwner()==p&&
           (((prefix.startsWith("aquaculture:")||prefix.startsWith("lavafishing:"))&&hook.getClass().getName().equals("com.teammetallurgy.aquaculture.entity.AquaFishingBobberEntity"))||
            (prefix.startsWith("netherdepthsupgrade:")&&hook.getClass().getName().equals("com.scouter.netherdepthsupgrade.entity.entities.LavaFishingBobberEntity")))){
            double rate=GildedLavaFishing.treasureChance(hook,p);
            if(rate>0)frame=new Frame(pools.getFirst(),context,prefix,rate);
        }
        // Nested subtable invocations push their own non-eligible frames.
        SCOPE.run(frame,original);
    }
    public static boolean select(LootPool pool,List<LootPoolEntryContainer> entries,LootContext context,Consumer<ItemStack> output){
        Frame f=SCOPE.current();
        if(f==null||f.pool()!=pool||f.context()!=context||entries.size()!=3)return false;
        // Decode the actual loaded pool, never assume the shipped JSON still owns its structure.
        // Restrict to three unconditional native nested tables; unsupported datapack overrides remain untouched.
        List<String> categories;
        try{
            var encoded=LootPool.CODEC.encodeStart(JsonOps.INSTANCE,pool).result();
            if(encoded.isEmpty()||!(encoded.get() instanceof JsonObject json))return false;
            categories=LavaTreasurePolicy.categories(json,f.prefix());
        }catch(RuntimeException|LinkageError unsupported){return false;}
        if(categories.size()!=3||entries.stream().anyMatch(x->x.getClass()!=NestedLootTable.class))return false;
        var choices=new ArrayList<LootPoolEntry>();
        for(var entry:entries){
            var one=new ArrayList<LootPoolEntry>();
            entry.expand(context,one::add);
            if(one.size()!=1)return false;
            choices.add(one.getFirst());
        }
        int[] weights=choices.stream().mapToInt(e->e.getWeight(context.getLuck())).toArray();
        int treasure=categories.indexOf("treasure");
        if(!LavaTreasurePolicy.eligible(weights,treasure))return false;
        int chosen=LavaTreasurePolicy.choose(weights,treasure,f.bonus(),context.getRandom().nextDouble());
        if(chosen<0)return false;
        choices.get(chosen).createItemStack(output,context);
        return true;
    }
}
