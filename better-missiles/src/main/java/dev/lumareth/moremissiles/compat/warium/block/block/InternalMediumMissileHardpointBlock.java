package dev.lumareth.moremissiles.compat.warium.block.block;

import dev.lumareth.moremissiles.compat.warium.block.states.Missiletype;
import net.minecraft.core.Direction;

/**
 * Double starboard bay for the radar and command guided spears. Slot 1 (missile_1) is the east side of the model.
 */
public class InternalMediumMissileHardpointBlock extends InternalHardpointBlock {

    public InternalMediumMissileHardpointBlock(Properties properties) {
        super(properties, 2);
    }

    @Override
    protected boolean accepts(Missiletype missiletype) {
        return missiletype == Missiletype.SARH || missiletype == Missiletype.SACLOCS;
    }

    /**
     * The bay opens to the side, so it faces 90° counterclockwise of where the player looks.
     */
    @Override
    protected Direction placementFacing(Direction lookDirection) {
        return lookDirection.getCounterClockWise();
    }
}
