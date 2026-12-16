package dev.lumareth.moremissiles.item;


import dev.lumareth.moremissiles.CreateBetterMissiles;
import dev.lumareth.moremissiles.compat.warium.WariumCompat;
import dev.lumareth.moremissiles.compat.warium.WariumContent;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredHolder;

public class ModCreativeModeTabs {
    public static final DeferredRegister<CreativeModeTab> WARIUM_MORE_MISSILES = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, CreateBetterMissiles.MOD_ID);
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MORE_MISSILES_TAB = WARIUM_MORE_MISSILES.register("more_missiles_creative_tab", () -> CreativeModeTab.builder()
            .title(Component.translatable("item_groups." + CreateBetterMissiles.MOD_ID + ".more_missiles"))
            .icon(() -> WariumCompat.isLoaded() ? WariumContent.tabIcon() : ModItems.RADAR_CONTROL_NODE.get().getDefaultInstance())
            .displayItems((params, output) -> {
            if (WariumCompat.isLoaded()) {
                WariumContent.addCreativeTabItems(output);
            }
            output.accept(ModItems.RADAR_TOOLKIT.get());
            output.accept(ModItems.RADAR_CONTROL_NODE.get());
            output.accept(ModItems.SARH_SEEKER.get());
            output.accept(ModItems.MISSILE_WARHEAD.get());
            output.accept(ModItems.MISSILE_GUIDANCE_FINS.get());
            output.accept(ModItems.MISSILE_GUIDANCE_COMPUTER.get());
            output.accept(ModItems.MISSILE_MOTOR.get());
            output.accept(ModItems.DARK_MISSILE_HARDPOINT.get());
            })
            .build()
    );
}
