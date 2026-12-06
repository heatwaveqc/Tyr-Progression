package io.github.heatwaveqc.tyr.progression.runtime;

import io.github.heatwaveqc.tyr.progression.ProgressionMod;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.ICancellableEvent;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.NeoForge;
import java.lang.reflect.Method;
import java.util.List;
import java.util.function.Consumer;

/** Optional HWE 9.4.0 public drop event, after native seed deduction and
 * before native delivery. No hard dependency, replacement interaction or
 * second loot calculation. Version-aligned source 2d6b386b767787e7526f0b11aca4bde8e537dff4. */
public final class HarvestWithEaseBridge {
    private HarvestWithEaseBridge(){}
    private static final String MOD="harvest_with_ease";
    private static boolean warned;
    public static void register(){
        if(ModList.get().getModContainerById(MOD)
            .filter(c->c.getModInfo().getVersion().toString().equals("9.4.0")).isEmpty())return;
        try{
            Class<?> type=Class.forName("it.crystalnest.harvest_with_ease.api.event.HarvestEvents$HarvestDropsEvent");
            if(!Event.class.isAssignableFrom(type)||!ICancellableEvent.class.isAssignableFrom(type))
                throw new IllegalStateException("Unexpected HWE event");
            // Resolve the actual public contract once, before registering.
            Method player=type.getMethod("getEntity"),level=type.getMethod("getLevel"),
                crop=type.getMethod("getCrop"),pos=type.getMethod("getPos"),
                hand=type.getMethod("getHand"),drops=type.getMethod("getDrops");
            Class<?> utils=Class.forName("it.crystalnest.harvest_with_ease.api.HarvestUtils");
            Method mature=utils.getMethod("isMature",BlockState.class);
            subscribe(type,event->{
                if(((ICancellableEvent)event).isCanceled())return;
                try{
                    if(!(player.invoke(event) instanceof ServerPlayer p)||
                        !(level.invoke(event) instanceof ServerLevel world)||p.level()!=world||
                        !(crop.invoke(event) instanceof BlockState state)||
                        !(pos.invoke(event) instanceof BlockPos at)||!world.hasChunkAt(at)||
                        !world.mayInteract(p,at)||world.getBlockState(at)!=state||
                        !(hand.invoke(event) instanceof InteractionHand used)||
                        !Boolean.TRUE.equals(mature.invoke(null,state))||
                        !(drops.invoke(event) instanceof List<?> list)||
                        list.stream().anyMatch(x->!(x instanceof ItemStack)))return;
                    UtilityEffects.harvestedProduce(p,state,p.getItemInHand(used),stacks(list));
                }catch(ReflectiveOperationException|RuntimeException failure){
                    if(!warned){warned=true;ProgressionMod.LOGGER.warn("HWE yield adapter rejected native event",failure);}
                }
            });
            ProgressionMod.LOGGER.info("Installed optional Harvest with Ease 9.4.0 produce-yield adapter");
        }catch(ReflectiveOperationException|LinkageError|RuntimeException failure){
            ProgressionMod.LOGGER.warn("Harvest with Ease API unsupported; native harvesting unchanged",failure);
        }
    }
    @SuppressWarnings({"rawtypes","unchecked"})
    private static void subscribe(Class<?> type,Consumer<Event> listener){
        NeoForge.EVENT_BUS.addListener((Class)type,(Consumer)listener);
    }
    @SuppressWarnings("unchecked")
    private static List<ItemStack> stacks(List<?> list){return (List<ItemStack>)list;}
}
