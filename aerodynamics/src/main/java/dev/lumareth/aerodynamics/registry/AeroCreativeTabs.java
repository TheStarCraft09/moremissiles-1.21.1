package dev.lumareth.aerodynamics.registry;

import dev.lumareth.aerodynamics.Aerodynamics;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * One tab per content category.
 */
public class AeroCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Aerodynamics.MOD_ID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> AIRFOILS = TABS.register("airfoils", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup." + Aerodynamics.MOD_ID + ".airfoils"))
            .icon(() -> AeroItems.ASYMMETRIC_AIRFOIL.get().getDefaultInstance())
            .displayItems((params, output) -> {
                output.accept(AeroItems.ASYMMETRIC_AIRFOIL.get());
            })
            .build());
}
