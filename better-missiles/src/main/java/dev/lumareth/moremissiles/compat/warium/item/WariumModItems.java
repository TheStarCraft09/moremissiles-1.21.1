package dev.lumareth.moremissiles.compat.warium.item;

import dev.lumareth.moremissiles.CreateBetterMissiles;
import dev.lumareth.moremissiles.compat.warium.block.WariumModBlocks;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.checkerframework.checker.index.qual.PolyUpperBound;

public class WariumModItems {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(Registries.ITEM, CreateBetterMissiles.MOD_ID);

    public static final DeferredHolder<Item, Item> HUNTER_MISSILE = ITEMS.register("hunter_missile", () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, Item> DARK_WING_HARDPOINT = ITEMS.register("dark_wing_hardpoint", () -> new BlockItem(WariumModBlocks.DARK_WING_HARDPOINT.get(), new Item.Properties()));
    public static final DeferredHolder<Item, Item> WING_HARDPOINT = ITEMS.register("wing_hardpoint", () -> new BlockItem(WariumModBlocks.WING_HARDPOINT.get(), new Item.Properties()));
    public static final DeferredHolder<Item, Item> EMPTY_WINGTIP_MISSILE_HARDPOINT = ITEMS.register("empty_wingtip_missile_hardpoint", () -> new BlockItem(WariumModBlocks.EMPTY_WINGTIP_MISSILE_HARDPOINT.get(), new Item.Properties()));
    public static final DeferredHolder<Item, Item> EXTERNAL_HUNTER_MISSILE_HARDPOINT = ITEMS.register("external_hunter_spear_missile_hardpoint", () -> new BlockItem(WariumModBlocks.EXTERNAL_HUNTER_MISSILE_HARDPOINT.get(), new Item.Properties()));
    public static final DeferredHolder<Item, Item> STARBOARD_INTERNAL_INFRARED_HARDPOINT = ITEMS.register("starboard_internal_infrared_hardpoint", () -> new BlockItem(WariumModBlocks.STARBOARD_INTERNAL_INFRARED_HARDPOINT.get(), new Item.Properties()));
    public static final DeferredHolder<Item, Item> STARBOARD_INTERNAL_MEDIUM_MISSILE_HARDPOINT = ITEMS.register("starboard_internal_medium_missile_hardpoint", () -> new BlockItem(WariumModBlocks.STARBOARD_INTERNAL_MEDIUM_MISSILE_HARDPOINT.get(), new Item.Properties()));
}
