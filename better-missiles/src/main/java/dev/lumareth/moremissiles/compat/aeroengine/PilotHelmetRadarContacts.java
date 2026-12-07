package dev.lumareth.moremissiles.compat.aeroengine;

import com.cxw.aeroengineering.content.item.EngineMonitorHelmetItem;
import dev.lumareth.moremissiles.block.entity.RadarControlNodeBlockEntity;
import dev.lumareth.moremissiles.network.RcnContactsPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Sends each player wearing an AeroEngine pilot helmet the contacts of every Radar Control Node bound to it, so the
 * helmet HUD can show them (see {@code EngineMonitorHelmetHudMixin}). Only registered when AeroEngine is installed.
 */
public final class PilotHelmetRadarContacts {
    // Create Radars updates its tracks every 5 ticks, so sending more often adds nothing
    private static final int SEND_INTERVAL_TICKS = 5;

    private PilotHelmetRadarContacts() {}

    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !(player.level() instanceof ServerLevel level)
                || level.getGameTime() % SEND_INTERVAL_TICKS != 0) {
            return;
        }
        ItemStack helmet = player.getItemBySlot(EquipmentSlot.HEAD);
        if (!(helmet.getItem() instanceof EngineMonitorHelmetItem)) {
            return;
        }
        for (BlockPos target : EngineMonitorHelmetItem.getTargets(helmet)) {
            if (EngineMonitorHelmetItem.isTargetEnabled(helmet, target) && level.isLoaded(target)
                    && level.getBlockEntity(target) instanceof RadarControlNodeBlockEntity node) {
                PacketDistributor.sendToPlayer(player, new RcnContactsPayload(target, node.getHudContacts()));
            }
        }
    }
}
