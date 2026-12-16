package dev.lumareth.moremissiles.utils.missile;

import dev.ryanhcode.sable.companion.math.Pose3dc;
import net.minecraft.core.Direction;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaterniond;
import org.joml.Quaterniondc;
import org.joml.Vector3d;
import org.joml.Vector3dc;

import java.util.Optional;

/** The maths for fitting a missile to a hardpoint. Pure functions, no state. */
public final class HardpointGeometry {
    private HardpointGeometry() {}

    /** What a constraint between a hardpoint and a missile needs. */
    public record AttachPlan(Vector3d pos1, Vector3d pos2, Quaterniond orientation) {}

    /**
     * Checks whether the missile is close enough and pointing the right way, and if so works out the constraint.
     *
     * @param pos1        the anchor in the carrier's plot space, or in world space if the carrier is the world
     * @param carrierPose pose of the sublevel the hardpoint is on, or null if the hardpoint is in the world
     * @param noseWorldDir the direction the hardpoint wants the nose to point, as a block facing in the carrier's space
     */
    public static Optional<AttachPlan> plan(Vector3dc pos1, @Nullable Pose3dc carrierPose, Direction noseWorldDir,
                                            Missile missile, double maxDistance, double maxAngleDegrees) {
        Optional<Vector3dc> com = missile.centerOfMass();
        Optional<Vector3d> noseLocal = missile.noseLocal();
        if (com.isEmpty() || noseLocal.isEmpty()) return Optional.empty();

        Pose3dc missilePose = missile.pose();

        // 1. Distance: where the missile's centre of mass is in the world against where the anchor is in the world.
        Vector3d comWorld = missilePose.transformPosition(com.get(), new Vector3d());
        Vector3d anchorWorld = carrierPose == null
                ? new Vector3d(pos1)
                : carrierPose.transformPosition(pos1, new Vector3d());
        if (comWorld.distance(anchorWorld) > maxDistance) return Optional.empty();

        // 2. Directions in world space: what the missile points at now, what the hardpoint wants.
        Quaterniond carrierQ = carrierPose == null ? new Quaterniond() : new Quaterniond(carrierPose.orientation());
        Quaterniond missileQ = new Quaterniond(missilePose.orientation());

        Vector3d noseNow = missileQ.transform(new Vector3d(noseLocal.get()));
        Vector3d noseWanted = carrierQ.transform(new Vector3d(noseWorldDir.getStepX(), noseWorldDir.getStepY(), noseWorldDir.getStepZ()));
        double maxAngle = Math.toRadians(maxAngleDegrees);
        if (noseNow.angle(noseWanted) > maxAngle) return Optional.empty();

        // 3. Turn the nose onto the wanted direction, then turn about the nose so the missile's top matches the
        //    hardpoint's top. Both turns together are the alignment, in world space.
        Quaterniond turnNose = new Quaterniond().rotateTo(noseNow, noseWanted);
        Vector3d upNow = turnNose.transform(missileQ.transform(new Vector3d(0, 1, 0)));
        Vector3d upWanted = carrierQ.transform(new Vector3d(0, 1, 0));
        if (upNow.angle(upWanted) > maxAngle) return Optional.empty();
        Quaterniond turnAboutNose = new Quaterniond().rotateTo(upNow, upWanted);
        Quaterniond align = new Quaterniond(turnAboutNose).mul(turnNose);

        // 4. Same composition as Create's sticker: the missile's wanted world orientation, relative to the carrier.
        Quaterniond wantedWorld = new Quaterniond(align).mul(missileQ);
        Quaterniond relative = carrierQ.conjugate(new Quaterniond()).mul(wantedWorld).normalize();

        return Optional.of(new AttachPlan(new Vector3d(pos1), new Vector3d(com.get()), relative));
    }
}
