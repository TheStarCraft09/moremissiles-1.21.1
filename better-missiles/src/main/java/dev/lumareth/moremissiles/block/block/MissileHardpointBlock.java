package dev.lumareth.moremissiles.block.block;

import com.mojang.serialization.MapCodec;
import dev.lumareth.moremissiles.block.entity.MissileHardpointBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** The dark wing hardpoint: holds one Missile under the block. */
public class MissileHardpointBlock extends AbstractHardpointBlock {
    public static final MapCodec<MissileHardpointBlock> CODEC = simpleCodec(MissileHardpointBlock::new);

    public MissileHardpointBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<MissileHardpointBlock> codec() {
        return CODEC;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MissileHardpointBlockEntity(pos, state);
    }
}
