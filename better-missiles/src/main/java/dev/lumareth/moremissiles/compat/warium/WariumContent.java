package dev.lumareth.moremissiles.compat.warium;

import dev.lumareth.moremissiles.WariumBetterMissiles;
import dev.lumareth.moremissiles.compat.warium.block.WariumModBlockEntities;
import dev.lumareth.moremissiles.compat.warium.block.WariumModBlocks;
import dev.lumareth.moremissiles.compat.warium.client.WariumModEntityRenderers;
import dev.lumareth.moremissiles.compat.warium.entity.MissileChunkLoading;
import dev.lumareth.moremissiles.compat.warium.entity.WariumModEntities;
import dev.lumareth.moremissiles.compat.warium.item.WariumModItems;
import com.wariumce.init.CrustyChunksModItems;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.loading.FMLEnvironment;

/**
 * Registers the hardpoints, the Hunter Spear and everything else that is built on WariumCE.
 * Only call after {@link WariumCompat#isLoaded()} returned true.
 */
public final class WariumContent {
    private WariumContent() {}

    public static void register(IEventBus modEventBus) {
        WariumBetterMissiles.LOGGER.info("WariumCE is loaded, registering hardpoints and missiles.");
        modEventBus.addListener(MissileChunkLoading::register);
        WariumModBlocks.BLOCKS.register(modEventBus);
        WariumModItems.ITEMS.register(modEventBus);
        WariumModBlockEntities.BLOCK_ENTITIES.register(modEventBus);
        WariumModEntities.ENTITY_TYPES.register(modEventBus);
        if (FMLEnvironment.dist == Dist.CLIENT) {
            WariumModEntityRenderers.register(modEventBus);
        }
    }

    public static ItemStack tabIcon() {
        return CrustyChunksModItems.EMPTY_MISSILE_HARDPOINT.get().getDefaultInstance();
    }

    public static void addCreativeTabItems(CreativeModeTab.Output output) {
        output.accept(WariumModItems.EMPTY_WINGTIP_MISSILE_HARDPOINT.get());
        output.accept(WariumModItems.WING_HARDPOINT.get());
        output.accept(WariumModItems.DARK_WING_HARDPOINT.get());
        output.accept(WariumModItems.HUNTER_MISSILE.get());
        output.accept(WariumModItems.EXTERNAL_HUNTER_MISSILE_HARDPOINT.get());
        output.accept(WariumModItems.STARBOARD_INTERNAL_INFRARED_HARDPOINT.get());
        output.accept(WariumModItems.STARBOARD_INTERNAL_MEDIUM_MISSILE_HARDPOINT.get());
    }
}
