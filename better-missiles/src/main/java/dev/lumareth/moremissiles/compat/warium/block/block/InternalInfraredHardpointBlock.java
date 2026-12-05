package dev.lumareth.moremissiles.compat.warium.block.block;

import dev.lumareth.moremissiles.compat.warium.block.states.Missiletype;
import net.minecraft.core.Direction;

/**
 * Single starboard bay that only takes Seeker Spears.
 */
public class InternalInfraredHardpointBlock extends InternalHardpointBlock {

    public InternalInfraredHardpointBlock(Properties properties) {
        super(properties, 1);
    }

    @Override
    protected boolean accepts(Missiletype missiletype) {
        return missiletype == Missiletype.IR;
    }

    /**
     * The bay opens to the side, so it faces 90° counterclockwise of where the player looks.
     */
    @Override
    protected Direction placementFacing(Direction lookDirection) {
        return lookDirection.getCounterClockWise();
    }
}
