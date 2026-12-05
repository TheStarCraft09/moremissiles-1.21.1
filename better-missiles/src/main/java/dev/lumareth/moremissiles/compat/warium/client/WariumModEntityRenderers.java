package dev.lumareth.moremissiles.compat.warium.client;

import dev.lumareth.moremissiles.compat.warium.entity.WariumModEntities;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/**
 * Client-only. Registered from {@link dev.lumareth.moremissiles.compat.warium.WariumContent} instead of through
 * {@code @EventBusSubscriber}, which would run even without WariumCE.
 */
public class WariumModEntityRenderers {
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(WariumModEntityRenderers::registerRenderers);
    }

    private static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(WariumModEntities.HUNTER_SPEAR_MISSILE.get(), HunterSpearMissileRenderer::new);
    }
}
