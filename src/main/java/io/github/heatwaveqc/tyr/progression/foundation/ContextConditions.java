package io.github.heatwaveqc.tyr.progression.foundation;

import io.github.heatwaveqc.tyr.library.condition.NativeContextConditions;
import io.github.heatwaveqc.tyr.progression.data.PathRegistry;
import io.github.heatwaveqc.tyr.progression.core.ProgressionApi;
import net.minecraft.server.level.ServerPlayer;
import static io.github.heatwaveqc.tyr.progression.foundation.Condition.Result.*;

/** Product eligibility and compatibility facade for shared native conditions. */
public final class ContextConditions {
    private ContextConditions(){}
    private static Condition.Result truth(boolean value){return value?PASS:FAIL;}
    public static Condition<ServerPlayer> meter(String type,Comparison comparison,double value){
        return Condition.fromShared(NativeContextConditions.meter(type,comparison.shared(),value));
    }
    public static Condition<ServerPlayer> time(int start,int end){
        return Condition.fromShared(NativeContextConditions.time(start,end));
    }
    public static Condition<ServerPlayer> moon(int phase){
        return Condition.fromShared(NativeContextConditions.moon(phase));
    }
    public static Condition<ServerPlayer> nearbyBlock(String target,int radius,int minimum){
        return Condition.fromShared(NativeContextConditions.nearbyBlock(target,radius,minimum));
    }
    public static Condition<ServerPlayer> standingOn(String target){
        return Condition.fromShared(NativeContextConditions.standingOn(target));
    }
    public static Condition<ServerPlayer> sunlight(Comparison comparison,double value){
        return Condition.fromShared(NativeContextConditions.sunlight(comparison.shared(),value));
    }
    public static Condition<ServerPlayer> weather(String value){
        return Condition.fromShared(NativeContextConditions.weather(value));
    }
    public static Condition<ServerPlayer> state(String name,boolean expected){
        if("curios_empty".equals(name))return p->truth(expected==emptyCurios(p));
        return Condition.fromShared(NativeContextConditions.state(name,expected));
    }
    /** Player-owned equipment predicate; never requires the retired Tyz bridge. */
    private static boolean emptyCurios(ServerPlayer player) {
        if (!net.neoforged.fml.ModList.get().isLoaded("curios")) return true;
        try {
            Class<?> api = Class.forName("top.theillusivec4.curios.api.CuriosApi");
            Object raw = api.getMethod("getCuriosInventory",
                    net.minecraft.world.entity.LivingEntity.class).invoke(null, player);
            if (!(raw instanceof java.util.Optional<?> optional) || optional.isEmpty())
                return false;
            Object inventory = optional.get();
            Object rawMap = inventory.getClass().getMethod("getCurios").invoke(inventory);
            if (!(rawMap instanceof java.util.Map<?, ?> entries)) return false;
            for (Object slotHandler : entries.values()) {
                Object stacks = slotHandler.getClass().getMethod("getStacks").invoke(slotHandler);
                int count = ((Number) stacks.getClass().getMethod("getSlots").invoke(stacks)).intValue();
                for (int slot = 0; slot < count; slot++) {
                    Object stack = stacks.getClass().getMethod("getStackInSlot", int.class).invoke(stacks, slot);
                    if (stack instanceof net.minecraft.world.item.ItemStack item && !item.isEmpty())
                        return false;
                }
            }
            return true;
        } catch (ReflectiveOperationException | RuntimeException failure) {
            return false; // Never claim empty inventory after an unknown provider ABI.
        }
    }


    public static Condition<ServerPlayer> equipped(String slot,String target){
        return Condition.fromShared(NativeContextConditions.equipped(slot,target));
    }
    public static Condition<ServerPlayer> skill(String path,String id,int minimum){
        if(minimum<1||minimum>100)throw new IllegalArgumentException("Invalid skill rank");
        return p->{
            var definition=PathRegistry.get(path);
            if(definition==null||definition.skill(id)==null)return UNAVAILABLE;
            return truth(ProgressionApi.track(p,path).skillRank(id)>=minimum);
        };
    }
    public static Condition<ServerPlayer> milestone(String path,String id){
        return p->{
            var definition=PathRegistry.get(path);
            if(definition==null||definition.milestones().stream().noneMatch(m->m.id().equals(id)))return UNAVAILABLE;
            return truth(ProgressionApi.track(p,path).completed(id));
        };
    }
}
