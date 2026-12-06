package io.github.heatwaveqc.tyr.progression.runtime.capabilities;

import io.github.heatwaveqc.tyr.progression.foundation.EquippedManaRepairPolicy;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.MxpPlayerPolicy;
import io.github.heatwaveqc.tyr.progression.runtime.ActiveEffects;
import io.github.heatwaveqc.tyr.progression.runtime.NewbieMode;
import io.github.heatwaveqc.tyr.progression.runtime.Selectors;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;

/** Optional Botania Revived 3.0.1 adapter. Native loop owns payment and writes. */
public final class EquippedManaRepair {
    private EquippedManaRepair(){}
    private static final class Provider {
        static final boolean SUPPORTED=ModList.get().getModContainerById("botania")
            .filter(c->"3.0.1".equals(c.getModInfo().getVersion().toString())).isPresent();
        static final Class<?> CUSTOM_DAMAGE=customDamageType();
        private static Class<?> customDamageType(){
            if(!SUPPORTED)return null;
            try{return Class.forName("velrondevs.botania.common.item.equipment.CustomDamageItem",false,
                EquippedManaRepair.class.getClassLoader());}
            catch(ClassNotFoundException|LinkageError|SecurityException unavailable){return null;}
        }
    }
    public static boolean extendsRepair(Player actor,ItemStack stack){
        if(!Provider.SUPPORTED || Provider.CUSTOM_DAMAGE==null ||
            !(actor instanceof ServerPlayer p)||!p.isAlive()||!MxpPlayerPolicy.eligible(p)||
            NewbieMode.isNewbie(p)||stack.isEmpty()||!stack.isDamageableItem()||!stack.isDamaged())return false;
        if(Provider.CUSTOM_DAMAGE.isInstance(stack.getItem()))return false;
        boolean equipped=EquippedManaRepairPolicy.equipped(stack,List.of(p.getMainHandItem(),p.getOffhandItem(),
            p.getItemBySlot(EquipmentSlot.HEAD),p.getItemBySlot(EquipmentSlot.CHEST),
            p.getItemBySlot(EquipmentSlot.LEGS),p.getItemBySlot(EquipmentSlot.FEET)));
        if(!equipped)return false;
        boolean granted=ActiveEffects.type(p,EquippedManaRepairPolicy.TYPE).stream()
            .anyMatch(a->a.rank()>0&&("*".equals(a.effect().selector())||Selectors.item(a.effect().selector(),stack)));
        return EquippedManaRepairPolicy.eligible(false,true,true,true,equipped,false,granted);
    }
}
