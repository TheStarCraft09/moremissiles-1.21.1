package dev.lumareth.moremissiles.block.entity;

import dev.lumareth.moremissiles.block.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/** Holds only the copied block of the fin section. */
public class MissileFinsBlockEntity extends CopycatBlockEntity {
    public MissileFinsBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.MISSILE_FINS.get(), pos, state);
    }
}
