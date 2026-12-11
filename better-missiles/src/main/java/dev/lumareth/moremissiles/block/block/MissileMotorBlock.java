package dev.lumareth.moremissiles.block.block;

import com.mojang.serialization.MapCodec;
import dev.lumareth.moremissiles.block.entity.MissileMotorBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** Tail of the missile. Thrust and steering live in {@link MissileMotorBlockEntity}. */
public class MissileMotorBlock extends MissilePartBlock implements EntityBlock, CopycatPart {
    public static final MapCodec<MissileMotorBlock> CODEC = simpleCodec(MissileMotorBlock::new);

    public MissileMotorBlock(Properties props) {
        super(props);
    }

    @Override
    protected MapCodec<MissileMotorBlock> codec() {
        return CODEC;
    }

    /** Test ignition: a redstone signal next to the motor turns it on. */
    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block,
                                   BlockPos fromPos, boolean isMoving) {
        if (level.isClientSide()) return;
        if (level.getBlockEntity(pos) instanceof MissileMotorBlockEntity motor) {
            motor.setBurning(level.hasNeighborSignal(pos));
        }
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MissileMotorBlockEntity(pos, state);
    }
}
