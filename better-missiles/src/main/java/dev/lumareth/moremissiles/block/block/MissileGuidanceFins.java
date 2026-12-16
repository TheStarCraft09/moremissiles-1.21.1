package dev.lumareth.moremissiles.block.block;

import com.mojang.serialization.MapCodec;
import dev.lumareth.moremissiles.block.entity.MissileFinsBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** Fin section between warhead and guidance computer. Optional in the chain. */
public class MissileGuidanceFins extends MissilePartBlock implements EntityBlock, CopycatPart, CrossedPlateLiftProvider {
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

    /**
     * The lift is split between the fins and the motor, so a missile without fins still glides, just worse. Each block
     * provides half: together with the motor the fins reach the full weight, the motor alone reaches half of it.
     * The weight cap below is per block, which is why it is 0.5 and not 1.0. The fins' scalar is higher than the
     * motor's so they reach their half of the lift at a lower speed (about 36 m/s for a missile of mass 11).
     */
    @Override
    public float sable$getCenterLiftScalar() {
        return 1.5f;
    }

    @Override
    public float sable$getCenterLiftMaxWeightFraction() {
        return 0.5f;
    }
}
