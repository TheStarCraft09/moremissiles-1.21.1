package dev.lumareth.moremissiles.block.monitor;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.Vec3;

/**
 * Screen geometry of a Create Radars monitor, including the vertical (floor/ceiling) monitors this mod adds.
 * <p>
 * Create Radars' horizontal {@code FACING} stays on every monitor. Upright monitors keep Create Radars' own geometry:
 * the screen faces {@code FACING} and its top points up. A vertical monitor faces up or down, and {@code FACING} points
 * back toward where the player stood when placing it, so the screen reads the right way round from the player's camera:
 * a floor screen's top edge points away from that spot, a ceiling screen's top edge toward it. The radar picture itself
 * is computed from {@code FACING} alone, so it needs no changes.
 * <p>
 * Vertical monitors are always single blocks; they never join multiblock screens.
 */
public final class MonitorOrientation {
    public static final EnumProperty<MonitorVertical> VERTICAL = EnumProperty.create("vertical", MonitorVertical.class);

    private MonitorOrientation() {}

    public static MonitorVertical vertical(BlockState state) {
        return state.hasProperty(VERTICAL) ? state.getValue(VERTICAL) : MonitorVertical.NONE;
    }

    public static boolean isVertical(BlockState state) {
        return vertical(state) != MonitorVertical.NONE;
    }

    /**
     * @return the direction the screen faces (the block face it is drawn on)
     */
    public static Direction normal(BlockState state) {
        return switch (vertical(state)) {
            case NONE -> facing(state);
            case UP -> Direction.UP;
            case DOWN -> Direction.DOWN;
        };
    }

    /**
     * @return the direction of the screen's top edge
     */
    public static Direction screenUp(BlockState state) {
        return switch (vertical(state)) {
            case NONE -> Direction.UP;
            case UP -> facing(state).getOpposite();
            case DOWN -> facing(state);
        };
    }

    /**
     * @return the direction of the screen's right edge, as seen by someone looking at the screen
     */
    public static Vec3 screenRight(BlockState state) {
        return step(screenUp(state)).cross(step(normal(state)));
    }

    public static Vec3 step(Direction direction) {
        return new Vec3(direction.getStepX(), direction.getStepY(), direction.getStepZ());
    }

    private static Direction facing(BlockState state) {
        return state.getValue(HorizontalDirectionalBlock.FACING);
    }
}
