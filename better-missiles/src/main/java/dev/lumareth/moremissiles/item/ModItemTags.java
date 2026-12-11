package dev.lumareth.moremissiles.item;

import dev.lumareth.moremissiles.CreateBetterMissiles;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

public class ModItemTags {
    public static final TagKey<Item> WARHEAD_AVAILABLE = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath(CreateBetterMissiles.MOD_ID, "warhead_eligible"));
}
