package dev.lumareth.moremissiles.item;

import dev.lumareth.moremissiles.CreateBetterMissiles;
import dev.lumareth.moremissiles.block.ModBlocks;
import dev.lumareth.moremissiles.item.item.RadarToolkitItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Items registered whether or not WariumCE is installed. WariumCE-only items live in
 * {@link dev.lumareth.moremissiles.compat.warium.item.WariumModItems}.
 */
public class ModItems {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(Registries.ITEM, CreateBetterMissiles.MOD_ID);

    public static final DeferredHolder<Item, Item> RADAR_TOOLKIT = ITEMS.register("radar_toolkit", () -> new RadarToolkitItem(new Item.Properties()));
    public static final DeferredHolder<Item, Item> RADAR_CONTROL_NODE = ITEMS.register("radar_control_node", () -> new BlockItem(ModBlocks.RADAR_CONTROL_NODE.get(), new Item.Properties()));
}
