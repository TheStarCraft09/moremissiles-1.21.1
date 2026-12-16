package dev.lumareth.moremissiles.block.block;

import dev.ryanhcode.sable.api.block.BlockSubLevelLiftProvider;
import dev.ryanhcode.sable.companion.math.Pose3d;
import dev.ryanhcode.sable.physics.config.dimension_physics.DimensionPhysicsData;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3d;
import org.joml.Vector3dc;

/**
 * Makes a Missile part act like two crossed flat plates along the Missile: one resists up and down motion, the other
 * sideways motion. Placed behind the centre of mass, this makes the Missile turn into the airflow, like fins do.
 * Only works on blocks that extend {@link MissilePartBlock}, because it reads the nose direction from FACING.
 * <p>
 * Each implementing block can override the scalars to tune how strongly it stabilises.
 */
public interface CrossedPlateLiftProvider extends BlockSubLevelLiftProvider {

    /** Sable stores one normal per block. The real normals are set per plate in {@link #sable$contributeLiftAndDrag}. */
    @Override
    default @NotNull Direction sable$getNormal(BlockState state) {
        return Direction.UP;
    }

    @Override
    default float sable$getParallelDragScalar() {
        return 1.75f;
    }

    /**
     * General drag, applied once per plate, so twice per block. Sable's drag is linear in speed, so this sets the top
     * speed: speed ~ thrust / (blocks x 2 x scalar x air pressure). With the fins and the motor (2 blocks), a thrust
     * of 200 and a scalar of 1/6, that is about 300 m/s at sea level. The air is thinner higher up, so the top speed
     * is higher there. A Missile without fins has only the motor's drag and tops out at roughly double.
     */
    @Override
    default float sable$getDirectionlessDragScalar() {
        return 1f / 6f;
    }

    @Override
    default float sable$getLiftScalar() {
        return 0f;
    }

    /**
     * Lift applied at the centre of mass, along the Missile's local up axis and proportional to the speed along the
     * Missile. Applied there it holds the Missile up without pitching it. 0 means none.
     * <p>
     * Without any lift, the stabilising plates make the nose follow the path, which gravity bends downwards, so a
     * Missile always ends up in a dive. Do not put this lift on the plates themselves: they sit behind the centre of
     * mass, so lift there pushes the nose down.
     */
    default float sable$getCenterLiftScalar() {
        return 0f;
    }

    /**
     * The centre lift never exceeds this fraction of the Missile's weight, so it can hold the Missile up but never
     * lift it. Without the cap, lift grows with speed and a Missile at 300 m/s would climb.
     */
    default float sable$getCenterLiftMaxWeightFraction() {
        return 1.0f;
    }

    @Override
    default void sable$contributeLiftAndDrag(LiftProviderContext ctx, ServerSubLevel subLevel, @NotNull Pose3d localPose,
                                             double timeStep, Vector3dc linearVelocity, Vector3dc angularVelocity,
                                             Vector3d linearImpulse, Vector3d angularImpulse, @Nullable LiftProviderGroup group) {
        Direction facing = ctx.state().getValue(MissilePartBlock.FACING);
        for (Direction normal : new Direction[]{Direction.UP, facing.getClockWise()}) {
            LiftProviderContext plate = new LiftProviderContext(ctx.pos(), ctx.state(), Vec3.atLowerCornerOf(normal.getNormal()));
            BlockSubLevelLiftProvider.super.sable$contributeLiftAndDrag(plate, subLevel, localPose, timeStep,
                    linearVelocity, angularVelocity, linearImpulse, angularImpulse, group);
        }

        float centerLift = sable$getCenterLiftScalar();
        if (centerLift > 0f) {
            Pose3d pose = subLevel.logicalPose();
            Vector3d localVelocity = pose.transformNormalInverse(linearVelocity, new Vector3d());
            Vec3 axis = Vec3.atLowerCornerOf(facing.getNormal());
            double axialSpeed = Math.abs(localVelocity.x * axis.x + localVelocity.y * axis.y + localVelocity.z * axis.z);
            Vector3d worldPos = pose.transformPosition(new Vector3d(ctx.pos().getX() + 0.5, ctx.pos().getY() + 0.5, ctx.pos().getZ() + 0.5), new Vector3d());
            double pressure = DimensionPhysicsData.getAirPressure(subLevel.getLevel(), worldPos);
            double weight = subLevel.getMassTracker().getMass()
                    * DimensionPhysicsData.getGravity(subLevel.getLevel(), worldPos, new Vector3d()).length();
            double lift = Math.min(axialSpeed * centerLift * pressure, weight * sable$getCenterLiftMaxWeightFraction());
            linearImpulse.add(0.0, lift * timeStep, 0.0);
        }
    }
}
