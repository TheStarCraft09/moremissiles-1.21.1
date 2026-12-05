package dev.lumareth.moremissiles.compat.warium.block;

import dev.lumareth.moremissiles.WariumBetterMissiles;
import dev.lumareth.moremissiles.compat.warium.block.block.DarkHardpointBlock;
import dev.lumareth.moremissiles.compat.warium.block.block.ExternalHunterMissileHardpoint;
import dev.lumareth.moremissiles.compat.warium.block.block.HardpointBlock;
import dev.lumareth.moremissiles.compat.warium.block.block.InternalInfraredHardpointBlock;
import dev.lumareth.moremissiles.compat.warium.block.block.InternalMediumMissileHardpointBlock;
import dev.lumareth.moremissiles.compat.warium.block.block.WingtipHardpointBlock;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;


public class WariumModBlocks {
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(Registries.BLOCK, WariumBetterMissiles.MOD_ID);

    public static final DeferredHolder<Block, Block> DARK_WING_HARDPOINT = BLOCKS.register("dark_wing_hardpoint", () -> new DarkHardpointBlock(Block.Properties.of().strength(1.0f).noOcclusion()));
    public static final DeferredHolder<Block, Block> WING_HARDPOINT = BLOCKS.register("wing_hardpoint", () -> new HardpointBlock(Block.Properties.of().strength(1.0f).noOcclusion()));
    public static final DeferredHolder<Block, Block> EMPTY_WINGTIP_MISSILE_HARDPOINT = BLOCKS.register("empty_wingtip_missile_hardpoint", () -> new WingtipHardpointBlock(Block.Properties.of().strength(1.0f).noOcclusion()));
    public static final DeferredHolder<Block, Block> EXTERNAL_HUNTER_MISSILE_HARDPOINT = BLOCKS.register("external_hunter_spear_missile_hardpoint", () -> new ExternalHunterMissileHardpoint(Block.Properties.of().strength(1.0f).noOcclusion()));
    public static final DeferredHolder<Block, Block> STARBOARD_INTERNAL_INFRARED_HARDPOINT = BLOCKS.register("starboard_internal_infrared_hardpoint", () -> new InternalInfraredHardpointBlock(Block.Properties.of().strength(1.0f).noOcclusion()));
    public static final DeferredHolder<Block, Block> STARBOARD_INTERNAL_MEDIUM_MISSILE_HARDPOINT = BLOCKS.register("starboard_internal_medium_missile_hardpoint", () -> new InternalMediumMissileHardpointBlock(Block.Properties.of().strength(1.0f).noOcclusion()));
}
