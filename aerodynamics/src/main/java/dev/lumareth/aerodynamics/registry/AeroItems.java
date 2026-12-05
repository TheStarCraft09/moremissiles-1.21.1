package dev.lumareth.aerodynamics.registry;

import dev.lumareth.aerodynamics.Aerodynamics;
import net.minecraft.world.item.BlockItem;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public class AeroItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Aerodynamics.MOD_ID);

    public static final DeferredItem<BlockItem> ASYMMETRIC_AIRFOIL = ITEMS.registerSimpleBlockItem(AeroBlocks.ASYMMETRIC_AIRFOIL);
}
