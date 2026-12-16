package dev.lumareth.moremissiles.utils.missile;

import dev.ryanhcode.sable.api.physics.constraint.FixedConstraintHandle;
import net.minecraft.nbt.CompoundTag;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaterniond;
import org.joml.Quaterniondc;
import org.joml.Vector3d;
import org.joml.Vector3dc;

import java.util.UUID;

/**
 * One holding position of a hardpoint. It remembers which missile is held and how, so the constraint can be built
 * again after the world is reloaded: Sable does not save constraints, only we do.
 */
public final class HardpointSlot {
    @Nullable private UUID missileId;
    private final Vector3d pos1 = new Vector3d();
    private final Vector3d pos2 = new Vector3d();
    private final Quaterniond orientation = new Quaterniond();

    /** Created by Sable and never saved. Null after a load until the constraint has been rebuilt. */
    @Nullable private FixedConstraintHandle handle;

    /** Game time at which the missile first could not be found, or -1. Not saved. */
    private long missingSince = -1;
    private int restoreFailures;

    public boolean isEmpty() {
        return missileId == null;
    }

    @Nullable
    public UUID missileId() {
        return missileId;
    }

    public Vector3dc pos1() {
        return pos1;
    }

    public Vector3dc pos2() {
        return pos2;
    }

    public Quaterniondc orientation() {
        return orientation;
    }

    /** True if the constraint exists in the physics engine and is still alive. */
    public boolean hasLiveConstraint() {
        return handle != null && handle.isValid();
    }

    public void hold(UUID missileId, Vector3dc pos1, Vector3dc pos2, Quaterniondc orientation, @Nullable FixedConstraintHandle handle) {
        this.missileId = missileId;
        this.pos1.set(pos1);
        this.pos2.set(pos2);
        this.orientation.set(orientation);
        this.handle = handle;
        this.missingSince = -1;
        this.restoreFailures = 0;
    }

    public void setHandle(@Nullable FixedConstraintHandle handle) {
        this.handle = handle;
    }

    /** Removes the constraint from the physics engine but remembers the missile, so it can be restored later. */
    public void releaseConstraint() {
        if (handle != null) {
            try {
                if (handle.isValid()) handle.remove();
            } catch (RuntimeException ignored) {
                // The physics world may already be shutting down.
            }
            handle = null;
        }
    }

    /** Lets go of the missile for good. */
    public void clear() {
        releaseConstraint();
        missileId = null;
        missingSince = -1;
        restoreFailures = 0;
    }

    public long missingSince() {
        return missingSince;
    }

    public void setMissingSince(long gameTime) {
        this.missingSince = gameTime;
    }

    /** Counts a failed attempt to rebuild the constraint and returns how many there have been. */
    public int countRestoreFailure() {
        return ++restoreFailures;
    }

    public CompoundTag toNbt() {
        CompoundTag tag = new CompoundTag();
        if (missileId == null) return tag;
        tag.putUUID("MissileId", missileId);
        tag.putDouble("X1", pos1.x);
        tag.putDouble("Y1", pos1.y);
        tag.putDouble("Z1", pos1.z);
        tag.putDouble("X2", pos2.x);
        tag.putDouble("Y2", pos2.y);
        tag.putDouble("Z2", pos2.z);
        tag.putDouble("QX", orientation.x);
        tag.putDouble("QY", orientation.y);
        tag.putDouble("QZ", orientation.z);
        tag.putDouble("QW", orientation.w);
        return tag;
    }

    public void fromNbt(CompoundTag tag) {
        releaseConstraint();
        if (!tag.hasUUID("MissileId")) {
            missileId = null;
            return;
        }
        missileId = tag.getUUID("MissileId");
        pos1.set(tag.getDouble("X1"), tag.getDouble("Y1"), tag.getDouble("Z1"));
        pos2.set(tag.getDouble("X2"), tag.getDouble("Y2"), tag.getDouble("Z2"));
        orientation.set(tag.getDouble("QX"), tag.getDouble("QY"), tag.getDouble("QZ"), tag.getDouble("QW"));
        missingSince = -1;
        restoreFailures = 0;
    }
}
