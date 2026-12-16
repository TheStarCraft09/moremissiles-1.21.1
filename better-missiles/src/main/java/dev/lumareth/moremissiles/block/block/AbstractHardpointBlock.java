package dev.lumareth.moremissiles.block.block;

import dev.lumareth.moremissiles.block.entity.AbstractMissileHardpointBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Base for every block that holds a missile and launches it. {@link #FACING} is the direction the held missile's nose
 * points. Concrete hardpoints provide the block entity and, if they differ, the shape.
 */
public abstract class AbstractHardpointBlock extends HorizontalDirectionalBlock implements EntityBlock {
    /** The hardpoint plate and its rails, same hitbox as the Warium wing hardpoint. */
    public static final VoxelShape HITBOX = Block.box(0.0D, -1.0D, 0.0D, 16.0D, 11.0D, 16.0D);

    protected AbstractHardpointBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection());
    }

    @Override
    protected @NotNull VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return HITBOX;
    }

    @Override
    public boolean canConnectRedstone(BlockState state, BlockGetter level, BlockPos pos, @Nullable Direction direction) {
        return true;
    }

    /** Runs the block entity's logic every server tick. The client has nothing to do. */
    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide()) return null;
        return (lvl, pos, st, blockEntity) -> {
            if (blockEntity instanceof AbstractMissileHardpointBlockEntity hardpoint) hardpoint.serverTick();
        };
    }

    /** A signal that turns on fires the hardpoint. The block entity does the edge detection and defers the launch. */
    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos fromPos, boolean isMoving) {
        if (level.isClientSide()) return;
        if (level.getBlockEntity(pos) instanceof AbstractMissileHardpointBlockEntity hardpoint) {
            hardpoint.onRedstone(level.hasNeighborSignal(pos));
        }
    }

    /** When the block is really replaced or broken, any held missile is let go so it does not stay welded to nothing. */
    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof AbstractMissileHardpointBlockEntity hardpoint) {
            hardpoint.releaseAll();
        }
        super.onRemove(state, level, pos, newState, isMoving);
    }

    /**
     * Temporary test trigger: right-click with an empty hand to launch, so a missile can be tested without a redstone
     * link. Runs on the server thread during the interaction, outside Sable's loops, so it can launch directly.
     *
     * @deprecated Test only. Remove once the radar control node can fire hardpoints.
     */
    @Deprecated(forRemoval = true)
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!player.getMainHandItem().isEmpty()) return InteractionResult.PASS;
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof AbstractMissileHardpointBlockEntity hardpoint) {
            String key = switch (hardpoint.fire()) {
                case LAUNCHED -> "message.more_missiles.hardpoint.launched";
                case LAUNCHED_NO_FUEL -> "message.more_missiles.hardpoint.out_of_fuel";
                case NO_MISSILE -> "message.more_missiles.hardpoint.empty";
            };
            player.displayClientMessage(Component.translatable(key), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }
}
