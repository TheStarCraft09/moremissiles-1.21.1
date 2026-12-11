package dev.lumareth.moremissiles;

import dev.lumareth.moremissiles.block.ModBlockEntities;
import dev.lumareth.moremissiles.block.ModBlocks;
import dev.lumareth.moremissiles.client.ModMenuScreens;
import dev.lumareth.moremissiles.compat.cbc.CbcDetonateHandle;
import dev.lumareth.moremissiles.compat.aeroengine.AeroEngineCompat;
import dev.lumareth.moremissiles.compat.aeroengine.PilotHelmetRadarContacts;
import dev.lumareth.moremissiles.compat.warium.WariumCompat;
import dev.lumareth.moremissiles.compat.warium.WariumContent;
import dev.lumareth.moremissiles.item.ModCreativeModeTabs;
import dev.lumareth.moremissiles.item.ModItems;
import dev.lumareth.moremissiles.menu.ModMenuTypes;
import dev.lumareth.moremissiles.network.ModNetworking;
import dev.lumareth.moremissiles.utils.ModDataComponents;
import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;


@Mod(CreateBetterMissiles.MOD_ID)
public class CreateBetterMissiles {
    public static final String MOD_ID = "more_missiles";
    public static final Logger LOGGER = LogUtils.getLogger();


    public CreateBetterMissiles(IEventBus modEventBus, ModContainer modContainer) {
        modEventBus.addListener(ModNetworking::register);
        // Resolve CBC's protected detonate(Position) once, so a missing method shows up at startup
        modEventBus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(CbcDetonateHandle::resolve));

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
        // Radar Control Node contacts on the AeroEngine pilot helmet HUD
        if (AeroEngineCompat.isLoaded()) {
            NeoForge.EVENT_BUS.addListener(PilotHelmetRadarContacts::onPlayerTick);
        }

        modContainer.registerConfig(ModConfig.Type.SERVER, ModServerConfig.SPEC);
    }
}
