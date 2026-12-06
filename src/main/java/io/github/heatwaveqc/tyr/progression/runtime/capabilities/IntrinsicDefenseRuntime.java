package io.github.heatwaveqc.tyr.progression.runtime.capabilities;

import io.github.heatwaveqc.tyr.library.attribute.OwnedAttributeModifiers;
import io.github.heatwaveqc.tyr.progression.foundation.IntrinsicDefensePolicy;
import io.github.heatwaveqc.tyr.progression.runtime.ActiveEffects;
import io.github.heatwaveqc.tyr.progression.runtime.NewbieMode;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingEquipmentChangeEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Reconcile two owned transient offsets, never remove native gear or affix modifiers. */
public final class IntrinsicDefenseRuntime {
    private IntrinsicDefenseRuntime(){}
    private static final ResourceLocation ARMOR=ResourceLocation.fromNamespaceAndPath("tyr_progression","intrinsic_defense_equipment_armor");
    private static final ResourceLocation TOUGHNESS=ResourceLocation.fromNamespaceAndPath("tyr_progression","intrinsic_defense_equipment_toughness");
    private static final List<EquipmentSlot> SLOTS=List.of(EquipmentSlot.HEAD,EquipmentSlot.CHEST,EquipmentSlot.LEGS,EquipmentSlot.FEET);
    public static void register(){
        NeoForge.EVENT_BUS.addListener(IntrinsicDefenseRuntime::tick);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST,IntrinsicDefenseRuntime::equipment);
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST,IntrinsicDefenseRuntime::incoming);
        NeoForge.EVENT_BUS.addListener(IntrinsicDefenseRuntime::logout);
    }
    private static void tick(PlayerTickEvent.Post e){if(e.getEntity() instanceof ServerPlayer p)reconcile(p);}
    private static void equipment(LivingEquipmentChangeEvent e){if(e.getEntity() instanceof ServerPlayer p)reconcile(p);}
    private static void incoming(LivingIncomingDamageEvent e){if(e.getEntity() instanceof ServerPlayer p)reconcile(p);}
    private static void logout(PlayerEvent.PlayerLoggedOutEvent e){if(e.getEntity() instanceof ServerPlayer p)clear(p);}
    private static void clear(ServerPlayer p){
        write(p.getAttribute(Attributes.ARMOR),ARMOR,0);
        write(p.getAttribute(Attributes.ARMOR_TOUGHNESS),TOUGHNESS,0);
    }
    private static void write(AttributeInstance instance,ResourceLocation id,double amount){
        if(instance!=null)OwnedAttributeModifiers.reconcileTransient(instance,id,amount,AttributeModifier.Operation.ADD_VALUE);
    }
    public static void reconcile(ServerPlayer p){
        if(p.getServer()==null||!p.getServer().isSameThread())return;
        if(!p.isAlive()||p.isCreative()||p.isSpectator()||NewbieMode.isNewbie(p)||
            !ActiveEffects.has(p,IntrinsicDefensePolicy.TYPE)){clear(p);return;}
        var armor=p.getAttribute(Attributes.ARMOR);
        var toughness=p.getAttribute(Attributes.ARMOR_TOUGHNESS);
        write(armor,ARMOR,offset(p,Attributes.ARMOR,armor));
        write(toughness,TOUGHNESS,offset(p,Attributes.ARMOR_TOUGHNESS,toughness));
    }
    private static double offset(ServerPlayer p,Holder<Attribute> attribute,AttributeInstance instance){
        if(instance==null)return 0;
        double[] sum={0};
        Set<ResourceLocation> seen=new HashSet<>();
        for(EquipmentSlot slot:SLOTS){
            var stack=p.getItemBySlot(slot);
            if(stack.isEmpty())continue;
            var defaults=stack.getItem().getDefaultInstance().get(DataComponents.ATTRIBUTE_MODIFIERS);
            var worn=stack.get(DataComponents.ATTRIBUTE_MODIFIERS);
            if(defaults==null||worn==null)continue;
            defaults.forEach(slot,(attr,base)->{
                if(!attr.equals(attribute)||base.operation()!=AttributeModifier.Operation.ADD_VALUE||
                    base.id().equals(ARMOR)||base.id().equals(TOUGHNESS)||seen.contains(base.id()))return;
                AttributeModifier applied=instance.getModifier(base.id());
                if(applied==null||!applied.equals(base))return;
                worn.forEach(slot,(actualAttr,actual)->{
                    if(!actualAttr.equals(attr)||!actual.equals(base)||!seen.add(base.id()))return;
                    sum[0]+=IntrinsicDefensePolicy.offset(base.amount(),actual.amount(),applied.amount(),true);
                });
            });
        }
        return Double.isFinite(sum[0])?sum[0]:0;
    }
}
