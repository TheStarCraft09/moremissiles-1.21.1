package dev.lumareth.moremissiles.utils;

import dev.lumareth.moremissiles.CreateBetterMissiles;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

/**
 * Runs detonations at the very end of the server tick. An explosion destroys the Missile's sublevel, and removing a
 * sublevel while Sable is looping over all of them crashes the server, so no detonation may run during a level tick.
 */
@EventBusSubscriber(modid = CreateBetterMissiles.MOD_ID)
public final class DetonationQueue {
    private static final ArrayDeque<Runnable> PENDING = new ArrayDeque<>();

    private DetonationQueue() {}

    /** Server thread only. */
    public static void enqueue(Runnable detonation) {
        PENDING.add(detonation);
    }

    @SubscribeEvent
    public static void onServerTickPost(ServerTickEvent.Post event) {
        if (PENDING.isEmpty()) return;
        // Copy first: a detonation could enqueue another one, which then waits for the next tick.
        List<Runnable> batch = new ArrayList<>(PENDING);
        PENDING.clear();
        for (Runnable detonation : batch) {
            try {
                detonation.run();
            } catch (Throwable t) {
                CreateBetterMissiles.LOGGER.error("[detonation-queue] detonation failed", t);
            }
        }
    }
}
