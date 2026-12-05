package dev.lumareth.moremissiles.client;

import dev.lumareth.moremissiles.menu.ModMenuTypes;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

/**
 * Client-only menu screen registration. Only called on the client.
 */
public class ModMenuScreens {
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(ModMenuScreens::registerScreens);
    }

    private static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenuTypes.RADAR_CONTROL_NODE.get(), RadarControlNodeScreen::new);
    }
}
