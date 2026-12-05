package dev.lumareth.moremissiles;

import dev.lumareth.moremissiles.block.ModBlockEntities;
import dev.lumareth.moremissiles.block.ModBlocks;
import dev.lumareth.moremissiles.client.ModMenuScreens;
import dev.lumareth.moremissiles.compat.warium.WariumCompat;
import dev.lumareth.moremissiles.compat.warium.WariumContent;
import dev.lumareth.moremissiles.item.ModCreativeModeTabs;
import dev.lumareth.moremissiles.item.ModItems;
import dev.lumareth.moremissiles.menu.ModMenuTypes;
import dev.lumareth.moremissiles.network.ModNetworking;
import dev.lumareth.moremissiles.utils.ModDataComponents;
import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStartingEvent;


@Mod(WariumBetterMissiles.MOD_ID)
public class WariumBetterMissiles {
    public static final String MOD_ID = "more_missiles";
    public static final Logger LOGGER = LogUtils.getLogger();


    public WariumBetterMissiles(IEventBus modEventBus, ModContainer modContainer) {
        modEventBus.addListener(this::commonSetup);
        modEventBus.addListener(ModNetworking::register);

        ModBlocks.BLOCKS.register(modEventBus);
        ModItems.ITEMS.register(modEventBus);
        ModBlockEntities.BLOCK_ENTITIES.register(modEventBus);
        ModMenuTypes.MENU_TYPES.register(modEventBus);
        ModCreativeModeTabs.WARIUM_MORE_MISSILES.register(modEventBus);
        ModDataComponents.DATA_COMPONENTS.register(modEventBus);
        if (FMLEnvironment.dist == Dist.CLIENT) {
            ModMenuScreens.register(modEventBus);
        }
        // Hardpoints and missiles are built on WariumCE; WariumContent must not be touched without it
        if (WariumCompat.isLoaded()) {
            WariumContent.register(modEventBus);
        }

        NeoForge.EVENT_BUS.register(this);

        modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC);
        modContainer.registerConfig(ModConfig.Type.SERVER, ModServerConfig.SPEC);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        LOGGER.info("HELLO FROM COMMON SETUP");

        if (Config.LOG_DIRT_BLOCK.getAsBoolean()) {
            LOGGER.info("DIRT BLOCK >> {}", BuiltInRegistries.BLOCK.getKey(Blocks.DIRT));
        }

        LOGGER.info("{}{}", Config.MAGIC_NUMBER_INTRODUCTION.get(), Config.MAGIC_NUMBER.getAsInt());

        Config.ITEM_STRINGS.get().forEach((item) -> LOGGER.info("ITEM >> {}", item));
    }


    @SubscribeEvent
    public void onServerStarting(ServerStartingEvent event) {
        LOGGER.info("HELLO from server starting");
    }
}
