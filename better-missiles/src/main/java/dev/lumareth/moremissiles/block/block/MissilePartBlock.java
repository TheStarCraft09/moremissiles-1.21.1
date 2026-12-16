package dev.lumareth.moremissiles.block.block;

import dev.lumareth.moremissiles.block.CopycatProcedures;
import dev.lumareth.moremissiles.block.entity.CopycatBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.EnumMap;
import java.util.Map;

/**
 * Base for every block a Missile is built from (seeker, warhead, fins, guidance computer, motor).
 * <p>
 * {@link #FACING} is the direction the Missile's nose points. All models are built pointing north,
 * so shapes are written for north and rotated with {@link #rotateShapes}.
 */
public abstract class MissilePartBlock extends HorizontalDirectionalBlock {

    /** The body tube every part shares, pointing north. Matches the models (x 5.5-10.5, y 0-5). */
    public static final Map<Direction, VoxelShape> BODY_SHAPES = rotateShapes(5.5, 0, 0, 10.5, 5, 16);

    protected MissilePartBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    /** The nose points away from the player who places the block. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    /** Override in a part whose shape differs from the plain body tube. */
    protected Map<Direction, VoxelShape> shapes() {
        return BODY_SHAPES;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return shapes().get(state.getValue(FACING));
    }

    /** Copycat parts copy the full block they are right-clicked with. Subclasses handle their own items first. */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        if (this instanceof CopycatPart) {
            ItemInteractionResult result = CopycatProcedures.use(stack, level, pos, player, hand, hit);
            if (result != ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION) {
                return result;
            }
        }
        return super.useItemOn(stack, state, level, pos, player, hand, hit);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (this instanceof CopycatPart && placer != null) {
            CopycatProcedures.copyFromOffhand(level, pos, placer);
        }
    }

    /** Creative breaking does not drop the copied block. */
    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (player.getAbilities().instabuild && level.getBlockEntity(pos) instanceof CopycatBlockEntity part) {
            part.discardMimickedBlock();
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (state.getBlock() != newState.getBlock()
                && level.getBlockEntity(pos) instanceof CopycatBlockEntity part && part.getMimickedBlock() != null) {
            popResource(level, pos, new ItemStack(part.getMimickedBlock().getBlock()));
        }
        super.onRemove(state, level, pos, newState, isMoving);
    }

    /** True if {@code state} is a Missile part of the given class and points the given way. */
    public static boolean isPart(BlockState state, Class<? extends MissilePartBlock> type, Direction facing) {
        return type.isInstance(state.getBlock()) && state.getValue(FACING) == facing;
    }

    /**
     * Builds the four horizontal shapes from one box written for a north-facing model, in pixels (0-16).
     * Combine several with {@link Shapes#or} per direction if a part needs more than one box.
     */
    public static Map<Direction, VoxelShape> rotateShapes(double x1, double y1, double z1, double x2, double y2, double z2) {
        Map<Direction, VoxelShape> map = new EnumMap<>(Direction.class);
        map.put(Direction.NORTH, box(x1, y1, z1, x2, y2, z2));
        map.put(Direction.EAST, box(16 - z2, y1, x1, 16 - z1, y2, x2));
        map.put(Direction.SOUTH, box(16 - x2, y1, 16 - z2, 16 - x1, y2, 16 - z1));
        map.put(Direction.WEST, box(z1, y1, 16 - x2, z2, y2, 16 - x1));
        return map;
    }
}
