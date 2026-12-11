package dev.lumareth.moremissiles.block.block;

import com.mojang.serialization.MapCodec;
import dev.lumareth.moremissiles.block.entity.MissileFinsBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** Fin section between warhead and guidance computer. Optional in the chain. */
public class MissileGuidanceFins extends MissilePartBlock implements EntityBlock, CopycatPart {
    public static final MapCodec<MissileGuidanceFins> CODEC = simpleCodec(MissileGuidanceFins::new);

    public MissileGuidanceFins(Properties props) {
        super(props);
    }

    @Override
    protected MapCodec<MissileGuidanceFins> codec() {
        return CODEC;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MissileFinsBlockEntity(pos, state);
    }
}
