package dev.lumareth.moremissiles.menu;

import dev.lumareth.moremissiles.CreateBetterMissiles;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModMenuTypes {
    public static final DeferredRegister<MenuType<?>> MENU_TYPES =
            DeferredRegister.create(Registries.MENU, CreateBetterMissiles.MOD_ID);

    public static final DeferredHolder<MenuType<?>, MenuType<RadarControlNodeMenu>> RADAR_CONTROL_NODE = MENU_TYPES.register(
            "radar_control_node",
            () -> IMenuTypeExtension.create((id, inv, buf) -> new RadarControlNodeMenu(ModMenuTypes.RADAR_CONTROL_NODE.get(), id, inv, buf))
    );
}
