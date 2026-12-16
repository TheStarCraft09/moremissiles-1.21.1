package dev.lumareth.moremissiles.utils.missile;

import dev.lumareth.moremissiles.block.block.MissilePartBlock;
import dev.lumareth.moremissiles.block.entity.MissileMotorBlockEntity;
import dev.ryanhcode.sable.api.block.BlockEntitySubLevelActor;
import dev.ryanhcode.sable.api.physics.handle.RigidBodyHandle;
import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.server.level.ServerLevel;
import org.joml.Vector3d;
import org.joml.Vector3dc;

import java.util.Optional;
import java.util.UUID;

/**
 * A view of an assembled missile, which is a Sable sublevel that contains a missile motor. It only wraps the sublevel:
 * nothing is registered with Sable and nothing is saved. Create one when needed with {@link #of}, use it, drop it.
 * Anything that has to remember a missile stores its {@link #id() UUID} and wraps it again later.
 */
public final class Missile {
    private final ServerSubLevel subLevel;

    private Missile(ServerSubLevel subLevel) {
        this.subLevel = subLevel;
    }

    /** Wraps the sublevel if it is a live missile: a server sublevel that has not been removed and has a motor. */
    public static Optional<Missile> of(SubLevel sub) {
        if (!(sub instanceof ServerSubLevel serverSubLevel) || serverSubLevel.isRemoved()) {
            return Optional.empty();
        }
        for (BlockEntitySubLevelActor actor : serverSubLevel.getPlot().getBlockEntityActors()) {
            if (actor instanceof MissileMotorBlockEntity) {
                return Optional.of(new Missile(serverSubLevel));
            }
        }
        return Optional.empty();
    }

    public ServerSubLevel subLevel() {
        return subLevel;
    }

    public UUID id() {
        return subLevel.getUniqueId();
    }

    /** False once the sublevel has been removed, for example after the missile exploded. */
    public boolean isValid() {
        return !subLevel.isRemoved();
    }

    public Pose3dc pose() {
        return subLevel.logicalPose();
    }

    public double mass() {
        return subLevel.getMassTracker().getMass();
    }

    /** The centre of mass in the missile's own plot coordinates. Empty if Sable has not computed it. */
    public Optional<Vector3dc> centerOfMass() {
        return Optional.ofNullable(subLevel.getMassTracker().getCenterOfMass());
    }

    /** The motor, found by looking through the sublevel's block entities that tick with it. */
    public Optional<MissileMotorBlockEntity> motor() {
        for (BlockEntitySubLevelActor actor : subLevel.getPlot().getBlockEntityActors()) {
            if (actor instanceof MissileMotorBlockEntity motor) {
                return Optional.of(motor);
            }
        }
        return Optional.empty();
    }

    /** The direction the nose points, in the missile's own coordinates (not world space). */
    public Optional<Vector3d> noseLocal() {
        return motor().map(motor -> {
            Direction facing = motor.getBlockState().getValue(MissilePartBlock.FACING);
            Vec3i n = facing.getNormal();
            return new Vector3d(n.getX(), n.getY(), n.getZ());
        });
    }

    /** Lights the motor. False if there is no motor or no fuel. */
    public boolean ignite() {
        return motor().map(MissileMotorBlockEntity::ignite).orElse(false);
    }

    /** Adds {@code metersPerSecond} to the missile's speed along its nose. */
    public void launchSpeed(double metersPerSecond) {
        Optional<Vector3d> nose = noseLocal();
        if (nose.isEmpty()) return;
        ServerSubLevelContainer container = SubLevelContainer.getContainer((ServerLevel) subLevel.getLevel());
        if (container == null) return;
        RigidBodyHandle handle = container.physicsSystem().getPhysicsHandle(subLevel);
        // The impulse is in the missile's own frame, so it points along the nose whatever the missile's rotation is.
        handle.applyLinearImpulse(nose.get().mul(mass() * metersPerSecond));
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Missile missile && missile.id().equals(id());
    }

    @Override
    public int hashCode() {
        return id().hashCode();
    }
}
