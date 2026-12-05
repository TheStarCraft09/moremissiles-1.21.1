package dev.lumareth.moremissiles.compat.warium.entity;

import dev.lumareth.moremissiles.WariumBetterMissiles;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.common.world.chunk.RegisterTicketControllersEvent;
import net.neoforged.neoforge.common.world.chunk.TicketController;

import java.util.List;

/**
 * Chunk tickets that keep long-range missiles flying through chunks no player has loaded.
 */
public class MissileChunkLoading {
    // Tickets left over from missiles in flight when the world was saved are dropped on load
    public static final TicketController TICKETS = new TicketController(
            ResourceLocation.fromNamespaceAndPath(WariumBetterMissiles.MOD_ID, "missile"),
            (level, helper) -> List.copyOf(helper.getEntityTickets().keySet()).forEach(helper::removeAllTickets)
    );

    public static void register(RegisterTicketControllersEvent event) {
        event.register(TICKETS);
    }
}
