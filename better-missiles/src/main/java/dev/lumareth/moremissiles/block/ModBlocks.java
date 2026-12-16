package dev.lumareth.moremissiles.block;

import dev.lumareth.moremissiles.CreateBetterMissiles;
import dev.lumareth.moremissiles.block.block.MissileGuidanceComputer;
import dev.lumareth.moremissiles.block.block.MissileGuidanceFins;
import dev.lumareth.moremissiles.block.block.MissileHardpointBlock;
import dev.lumareth.moremissiles.block.block.MissileMotorBlock;
import dev.lumareth.moremissiles.block.block.MissileWarhead;
import dev.lumareth.moremissiles.block.block.SarhSeekerBlock;
import dev.lumareth.moremissiles.block.block.RadarControlNodeBlock;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(Registries.BLOCK, CreateBetterMissiles.MOD_ID);

    private static Block.Properties missilePart() {
        return Block.Properties.of().strength(1.0f).noOcclusion();
    }

    // Missile parts, nose to tail
    public static final DeferredHolder<Block, Block> SARH_SEEKER = BLOCKS.register("sarh_seeker", () -> new SarhSeekerBlock(missilePart()));
    public static final DeferredHolder<Block, Block> MISSILE_WARHEAD = BLOCKS.register("missile_warhead", () -> new MissileWarhead(missilePart()));
    public static final DeferredHolder<Block, Block> MISSILE_GUIDANCE_FINS = BLOCKS.register("missile_guidance_fins", () -> new MissileGuidanceFins(missilePart()));
    public static final DeferredHolder<Block, Block> MISSILE_GUIDANCE_COMPUTER = BLOCKS.register("missile_guidance_computer", () -> new MissileGuidanceComputer(missilePart()));
    public static final DeferredHolder<Block, Block> MISSILE_MOTOR = BLOCKS.register("missile_motor", () -> new MissileMotorBlock(missilePart()));
    // Hardpoints
    public static final DeferredHolder<Block, Block> DARK_MISSILE_HARDPOINT = BLOCKS.register("dark_missile_hardpoint", () -> new MissileHardpointBlock(Block.Properties.of().strength(1.0f).noOcclusion()));

    public static final DeferredHolder<Block, Block> RADAR_CONTROL_NODE = BLOCKS.register("radar_control_node", () -> new RadarControlNodeBlock(Block.Properties.of().strength(1.0f).noOcclusion()));
}
