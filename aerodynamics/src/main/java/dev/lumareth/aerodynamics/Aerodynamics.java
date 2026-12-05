package dev.lumareth.aerodynamics;

import dev.lumareth.aerodynamics.registry.AeroBlocks;
import dev.lumareth.aerodynamics.registry.AeroCreativeTabs;
import dev.lumareth.aerodynamics.registry.AeroItems;
import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;

@Mod(Aerodynamics.MOD_ID)
public class Aerodynamics {
    public static final String MOD_ID = "aerodynamics";
    public static final Logger LOGGER = LogUtils.getLogger();

    public Aerodynamics(IEventBus modEventBus, ModContainer modContainer) {
        AeroBlocks.BLOCKS.register(modEventBus);
        AeroItems.ITEMS.register(modEventBus);
        AeroCreativeTabs.TABS.register(modEventBus);

        modContainer.registerConfig(ModConfig.Type.SERVER, AeroServerConfig.SPEC);
    }
}
