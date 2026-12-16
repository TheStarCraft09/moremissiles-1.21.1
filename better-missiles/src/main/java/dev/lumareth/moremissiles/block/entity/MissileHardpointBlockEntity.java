package dev.lumareth.moremissiles.block.entity;

import dev.lumareth.moremissiles.block.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Block entity of the dark wing hardpoint: one missile slot. */
public class MissileHardpointBlockEntity extends AbstractMissileHardpointBlockEntity {
    public MissileHardpointBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.MISSILE_HARDPOINT.get(), pos, state);
    }

    /**
     * The missile hangs centred under the plate. y is a little below the block, taken from the Warium model: the
     * missile body sits about 0.22 blocks below the block's bottom face, and a missile's centre of mass is on its body.
     */
    @Override
    protected Vec3 getAnchorLocal(int slot) {
        return new Vec3(0.5, -0.22, 0.5);
    }
}
