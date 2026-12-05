package dev.lumareth.aerodynamics.registry;

import dev.lumareth.aerodynamics.Aerodynamics;
import dev.lumareth.aerodynamics.content.airfoil.AirfoilBlock;
import dev.lumareth.aerodynamics.physics.AirfoilProfile;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public class AeroBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Aerodynamics.MOD_ID);

    public static final DeferredBlock<AirfoilBlock> ASYMMETRIC_AIRFOIL = BLOCKS.register("asymmetric_airfoil",
            () -> new AirfoilBlock(AirfoilProfile.ASYMMETRIC, 1.0, airfoilProperties()));

    private static Block.Properties airfoilProperties() {
        return Block.Properties.of()
                .mapColor(MapColor.METAL)
                .strength(2.0f, 6.0f)
                .sound(SoundType.METAL)
                .requiresCorrectToolForDrops()
                .noOcclusion();
    }
}
