package io.github.heatwaveqc.tyr.progression.runtime;

import com.mojang.brigadier.arguments.StringArgumentType;
import io.github.heatwaveqc.tyr.progression.core.ProgressionApi;
import io.github.heatwaveqc.tyr.progression.foundation.RegularHomePolicy;
import net.minecraft.commands.Commands;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** Personal graduation receipt only. All selection, preview, and world writes belong to native Prefab/Tyr Prefab. */
public final class RegularHomePower {
    private static final String KEY = "tyr_progression:regular_starter_home";
    private static final ResourceLocation NATIVE_ITEM=ResourceLocation.fromNamespaceAndPath("prefab","item_house");
    private RegularHomePower(){}
    public static void register(){
        NeoForge.EVENT_BUS.addListener(RegularHomePower::onCommands);
        PrefabHomeGrant.register();
        NeoForge.EVENT_BUS.addListener(RegularHomePower::onLegacyPaper);
    }
    private static String state(ServerPlayer player){return ProgressionApi.mode(player,KEY,null);}
    private static void state(ServerPlayer player,String value){
        if(!ProgressionApi.setMode(player,KEY,value)) throw new IllegalStateException("Starter-home receipt rejected: "+value);
    }
    private static boolean regular(ServerPlayer p){return !NewbieMode.isNewbie(p);}
    public static void onGraduated(ServerPlayer player){
        state(player,RegularHomePolicy.graduate(state(player)));
        reconcileLogin(player);
        if(RegularHomePolicy.AVAILABLE.equals(state(player))) message(player,"Claim your Starter House from the personal graduation quest.");
    }
    public static void reconcileLogin(ServerPlayer player){
        String before=state(player);
        String after=RegularHomePolicy.reconcile(before,regular(player),PrefabHomeGrant.nativeGrant(player));
        if(after!=null && !after.equals(before))state(player,after);
    }
    private static boolean eligible(ServerPlayer p){
        reconcileLogin(p);
        return regular(p) && !p.isCreative() && !p.isSpectator()
            && p.getServer()!=null && p.getServer().isSameThread()
            && p.getServer().getPlayerList().getPlayer(p.getUUID())==p
            && PrefabHomeGrant.nativeGrant(p)==RegularHomePolicy.NativeGrant.NOT_GIVEN;
    }
    private static boolean providerReady(){
        return ModList.get().isLoaded("prefab") && ModList.get().isLoaded("tyr_prefab")
            && BuiltInRegistries.ITEM.containsKey(NATIVE_ITEM);
    }
    private static void message(ServerPlayer p,String text){p.sendSystemMessage(Component.literal("[Starter Home] "+text));}
    private static void onCommands(RegisterCommandsEvent event){
        event.getDispatcher().register(Commands.literal("tmmhome").requires(s->s.hasPermission(2))
            .then(Commands.literal("reward")
                .executes(c->reward(c.getSource().getPlayerOrException(),RegularHomePolicy.GENERIC))
                // Old quest reward commands all map to ONE native selector, never a second entitlement.
                .then(Commands.argument("house",StringArgumentType.word()).executes(c->reward(c.getSource().getPlayerOrException(),StringArgumentType.getString(c,"house")))))
            .then(Commands.literal("generic").executes(c->grant(c.getSource().getPlayerOrException())))
            .then(Commands.literal("status").executes(c->status(c.getSource().getPlayerOrException())))
            .then(Commands.literal("list").executes(c->status(c.getSource().getPlayerOrException())))
            .executes(c->status(c.getSource().getPlayerOrException())));
    }
    private static int status(ServerPlayer p){
        reconcileLogin(p);
        String receipt=state(p);
        if(!regular(p))message(p,"Locked until personal Normie graduation.");
        else if(RegularHomePolicy.AVAILABLE.equals(receipt))message(p,"One native Starter House available from your graduation reward.");
        else if(receipt!=null && receipt.startsWith(RegularHomePolicy.SELECTED))message(p,"Right-click your original personal paper blueprint to exchange it for one native Starter House; uncertain claims require operator review.");
        else message(p,"Receipt: "+receipt+". No automatic regrant; contact an operator for uncertain claims.");
        return 1;
    }
    private static int reward(ServerPlayer p,String oldChoice){
        if(!RegularHomePolicy.choice(oldChoice) || p.isCreative() || p.isSpectator())return 0;
        if(!providerReady()){message(p,"Tyr Prefab catalog provider is not installed.");return 0;}
        // Same trusted personal quest-command entrypoint as the old choice table.
        if(NewbieMode.isNewbie(p))NewbieMode.graduate(p);
        return grant(p);
    }
    private static ItemStack nativeItem(ServerPlayer p){
        ItemStack item=new ItemStack(BuiltInRegistries.ITEM.get(NATIVE_ITEM));
        CompoundTag tag=new CompoundTag();
        tag.putUUID("tyr_prefab_reward_owner",p.getUUID());
        item.set(DataComponents.CUSTOM_DATA,CustomData.of(tag));
        return item;
    }
    private static int grant(ServerPlayer p){
        if(!providerReady()){message(p,"Tyr Prefab catalog provider is not installed.");return 0;}
        if(!eligible(p)){status(p);return 0;}
        String reserved=RegularHomePolicy.reserveNative(true,state(p));
        if(reserved==null){status(p);return 0;}
        int slot=p.getInventory().getFreeSlot();
        if(slot<0){message(p,"Free one inventory slot and retry the reward; nothing has been spent.");return 0;}
        ItemStack item=nativeItem(p);
        state(p,reserved);
        p.getInventory().setItem(slot,item);
        p.getInventory().setChanged();
        state(p,RegularHomePolicy.SPENT+RegularHomePolicy.GENERIC);
        message(p,"One native Starter House issued. Choose your design in Prefab's own interface.");
        return 1;
    }
    private static void onLegacyPaper(PlayerInteractEvent.RightClickBlock event){
        if(!(event.getEntity() instanceof ServerPlayer p))return;
        ItemStack item=event.getItemStack();
        if(!item.is(Items.PAPER))return;
        CustomData data=item.get(DataComponents.CUSTOM_DATA);
        if(data==null)return;
        CompoundTag tag=data.copyTag();
        if(!tag.contains("tmm_starter_home"))return;
        event.setCanceled(true);event.setCancellationResult(InteractionResult.SUCCESS);
        String house=tag.getString("tmm_starter_home");
        boolean owner=tag.hasUUID("tmm_starter_home_owner") && p.getUUID().equals(tag.getUUID("tmm_starter_home_owner"));
        if(!providerReady() || !eligible(p)){message(p,"Legacy exchange unavailable; no item changed.");return;}
        String reserved=RegularHomePolicy.reserveLegacyExchange(true,state(p),house,owner && item.getCount()==1,PrefabHomeGrant.nativeBuildAbsent(p));
        if(reserved==null){message(p,"Legacy blueprint is not eligible for automatic exchange. Contact an operator.");return;}
        ItemStack nativeItem=nativeItem(p);
        state(p,reserved);
        p.setItemInHand(event.getHand(),nativeItem);
        state(p,RegularHomePolicy.SPENT+RegularHomePolicy.GENERIC);
        p.containerMenu.broadcastChanges();
        message(p,"Exchanged your unused legacy blueprint for one native Starter House. No house has been built.");
    }
}
