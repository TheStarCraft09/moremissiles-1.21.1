package dev.lumareth.moremissiles.block.block;

import com.mojang.serialization.MapCodec;

/** Semi-active radar homing: homes on the target the launching radar (RCN) has locked. */
public class SarhSeekerBlock extends MissileSeekerBlock {
    public static final MapCodec<SarhSeekerBlock> CODEC = simpleCodec(SarhSeekerBlock::new);

    public SarhSeekerBlock(Properties props) {
        super(props);
    }

    @Override
    protected MapCodec<SarhSeekerBlock> codec() {
        return CODEC;
    }
}
