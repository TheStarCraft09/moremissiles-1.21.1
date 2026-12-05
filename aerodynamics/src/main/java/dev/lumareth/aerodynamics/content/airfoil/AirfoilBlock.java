package dev.lumareth.aerodynamics.content.airfoil;

import com.mojang.serialization.MapCodec;
import dev.lumareth.aerodynamics.physics.AirfoilDebug;
import dev.lumareth.aerodynamics.physics.AirfoilProfile;
import dev.lumareth.aerodynamics.physics.Atmosphere;
import dev.ryanhcode.sable.api.block.BlockSubLevelLiftProvider;
import dev.ryanhcode.sable.companion.math.Pose3d;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3d;
import org.joml.Vector3dc;

/**
 * A wing section. {@link #FACING} is the leading edge (the direction the plane flies), lift acts along the
 * block's up axis, or down when {@link #INVERTED}.
 * <p>
 * Replaces Sable's default lift model (linear in speed, no angle of attack) with
 * {@code L = 0.5 * rho * V^2 * S * C_L(alpha)} and {@code D = 0.5 * rho * V^2 * S * C_D(alpha)}.
 */
public class AirfoilBlock extends HorizontalDirectionalBlock implements BlockSubLevelLiftProvider {
    public static final BooleanProperty INVERTED = BooleanProperty.create("inverted");

    private final AirfoilProfile profile;
    /** Planform area in square blocks. */
    private final double area;

    public AirfoilBlock(AirfoilProfile profile, double area, Properties properties) {
        super(properties);
        this.profile = profile;
        this.area = area;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(INVERTED, false));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        throw new UnsupportedOperationException("Airfoils are not data-driven blocks");
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, INVERTED);
    }

    /**
     * A new airfoil continues the wing it is attached to: it copies the orientation of the airfoil it was placed
     * against, or of any horizontally adjacent one. Only when there is none (or while sneaking) the leading edge
     * points where the player looks, placed upside down when clicking a bottom face or the upper half of a side face,
     * like stairs.
     */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Direction clickedFace = context.getClickedFace();

        if (!context.isSecondaryUseActive()) {
            BlockState neighbour = level.getBlockState(pos.relative(clickedFace.getOpposite()));
            if (neighbour.getBlock() instanceof AirfoilBlock) {
                return copyOrientation(neighbour);
            }
            for (Direction direction : Direction.Plane.HORIZONTAL) {
                neighbour = level.getBlockState(pos.relative(direction));
                if (neighbour.getBlock() instanceof AirfoilBlock) {
                    return copyOrientation(neighbour);
                }
            }
        }

        boolean inverted = clickedFace == Direction.DOWN
                || (clickedFace != Direction.UP && context.getClickLocation().y - pos.getY() > 0.5);
        return defaultBlockState()
                .setValue(FACING, context.getHorizontalDirection())
                .setValue(INVERTED, inverted);
    }

    private BlockState copyOrientation(BlockState other) {
        return defaultBlockState()
                .setValue(FACING, other.getValue(FACING))
                .setValue(INVERTED, other.getValue(INVERTED));
    }

    /**
     * Sneak + right-click with an empty hand turns the leading edge 90 degrees clockwise.
     */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (!player.isShiftKeyDown()) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            level.setBlock(pos, state.setValue(FACING, state.getValue(FACING).getClockWise()), Block.UPDATE_ALL);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public @NotNull Direction sable$getNormal(BlockState state) {
        return state.getValue(INVERTED) ? Direction.DOWN : Direction.UP;
    }

    @Override
    public void sable$contributeLiftAndDrag(
            LiftProviderContext ctx,
            ServerSubLevel subLevel,
            @Nullable Pose3d localPose,
            double timeStep,
            Vector3dc linearVelocity,
            Vector3dc angularVelocity,
            Vector3d linearImpulse,
            Vector3d angularImpulse,
            @Nullable LiftProviderGroup group
    ) {
        BlockState state = ctx.state();
        // Section axes in sub-level space: chord (towards the leading edge), normal (lift side), span
        Vector3d chord = toVector(state.getValue(FACING));
        Vector3d normal = toVector(sable$getNormal(state));
        Vector3d center = new Vector3d(ctx.pos().getX() + 0.5, ctx.pos().getY() + 0.5, ctx.pos().getZ() + 0.5);
        if (localPose != null) {
            localPose.transformNormal(chord);
            localPose.transformNormal(normal);
            localPose.transformPosition(center);
        }
        Vector3d span = chord.cross(normal, new Vector3d());

        Pose3d pose = subLevel.logicalPose();
        Vector3d worldCenter = pose.transformPosition(center, new Vector3d());
        double density = Atmosphere.density(subLevel.getLevel(), worldCenter.y);

        // Velocity of this block through the air: v + w x r in world space, then into sub-level space
        Vector3d arm = worldCenter.sub(pose.position(), new Vector3d());
        Vector3d velocity = angularVelocity.cross(arm, new Vector3d()).add(linearVelocity);
        pose.transformNormalInverse(velocity);

        double spanSpeed = velocity.dot(span);
        Vector3d sectionVelocity = velocity.fma(-spanSpeed, span, new Vector3d());
        double speedSq = sectionVelocity.lengthSquared();

        Vector3d lift = new Vector3d();
        Vector3d drag = new Vector3d();
        double alpha = 0.0;
        if (speedSq > 1.0E-8) {
            // Positive when the air hits the lift side's opposite face, i.e. nose above the flight path
            alpha = Math.atan2(-sectionVelocity.dot(normal), sectionVelocity.dot(chord));
            double dynamicPressure = 0.5 * density * speedSq;

            Vector3d flowDirection = sectionVelocity.div(Math.sqrt(speedSq), new Vector3d());
            // Perpendicular to the flight path, towards the lift side for positive lift coefficients
            span.cross(flowDirection, lift).mul(dynamicPressure * area * profile.liftCoefficient(alpha) * timeStep);
            flowDirection.mul(-dynamicPressure * area * profile.dragCoefficient(alpha) * timeStep, drag);
        }
        // Spanwise flow only sees skin friction
        drag.fma(-0.5 * density * spanSpeed * Math.abs(spanSpeed) * area * profile.zeroLiftDrag() * timeStep, span);

        Vector3d impulse = lift.add(drag, new Vector3d());
        linearImpulse.add(impulse);
        Vector3d leverArm = center.sub(subLevel.getMassTracker().getCenterOfMass(), new Vector3d());
        angularImpulse.add(leverArm.cross(impulse));

        double worldVerticalLift = pose.transformNormal(lift, new Vector3d()).y / timeStep;
        AirfoilDebug.record(subLevel, ctx.pos(), velocity.length(), alpha, worldVerticalLift, spanSpeed * spanSpeed > speedSq);

        // Feeds Sable's force debug view
        if (group != null) {
            double liftStrength = lift.length();
            group.totalLift().add(lift);
            group.liftCenter().fma(liftStrength, center);
            group.totalLiftStrength += liftStrength;

            double dragStrength = drag.length();
            group.totalDrag().add(drag);
            group.dragCenter().fma(dragStrength, center);
            group.totalDragStrength += dragStrength;
        }
    }

    private static Vector3d toVector(Direction direction) {
        return new Vector3d(direction.getStepX(), direction.getStepY(), direction.getStepZ());
    }
}
