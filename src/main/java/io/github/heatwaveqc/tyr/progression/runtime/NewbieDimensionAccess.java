package io.github.heatwaveqc.tyr.progression.runtime;

import io.github.heatwaveqc.tyr.progression.core.NewbieBoundary;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.portal.DimensionTransition;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityTravelToDimensionEvent;
import net.neoforged.neoforge.event.entity.player.PlayerRespawnPositionEvent;
import net.neoforged.bus.api.EventPriority;
import java.util.List;

/** One server-owned destination check shared by ordinary and direct travel. */
public final class NewbieDimensionAccess {
    private NewbieDimensionAccess(){}
    private static final ModConfigSpec SPEC;
    private static final ModConfigSpec.ConfigValue<List<? extends String>> ALLOWED;
    static {
        var builder=new ModConfigSpec.Builder();
        ALLOWED=builder.comment("Exact dimension IDs allowed to Newbie players. Overworld is always available.",
            "Defaults follow the unified Newbie/Weeping Angels whitelist (#236/#387/#742). Every unlisted dimension requires graduation.",
            "Same-dimension travel, returning to an allowed dimension and all graduate travel remain allowed.")
            .defineListAllowEmpty("allowed_dimensions",NewbieBoundary.DEFAULT_ALLOWED_DIMENSIONS,
                ()->"minecraft:overworld",NewbieBoundary::validAllowedDimension);
        SPEC=builder.build();
    }
    public static void register(ModContainer container){
        container.registerConfig(ModConfig.Type.SERVER,SPEC,"tyr_progression-newbie-server.toml");
        NeoForge.EVENT_BUS.addListener(NewbieDimensionAccess::travel);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST,NewbieDimensionAccess::respawn);
    }
    public static boolean permitTravel(ServerPlayer player,ResourceKey<Level> destination){
        if(NewbieBoundary.mayTravel(NewbieMode.isNewbie(player),
            player.level().dimension().location().toString(),destination.location().toString(),ALLOWED.get()))return true;
        player.displayClientMessage(Component.literal("Complete the Introduction graduation quest to enter "+destination.location()+"."),true);
        return false;
    }
    private static void travel(EntityTravelToDimensionEvent event){
        if(event.getEntity() instanceof ServerPlayer player && !permitTravel(player,event.getDimension()))
            event.setCanceled(true);
    }
    private static void respawn(PlayerRespawnPositionEvent event){
        if(!(event.getEntity() instanceof ServerPlayer player))return;
        var destination=event.getDimensionTransition().newLevel().dimension();
        if(NewbieBoundary.mayEnter(NewbieMode.isNewbie(player),destination.location().toString(),ALLOWED.get()))return;
        // Choose a safe vanilla Overworld spawn, not the blocked dimension's coordinates.
        // Preserve the original respawn-point copy policy; do not rewrite player data.
        event.setDimensionTransition(new DimensionTransition(player.server.overworld(),player,DimensionTransition.DO_NOTHING));
    }
}
