package dev.lumareth.moremissiles.utils.callbacks;

import dev.lumareth.moremissiles.CreateBetterMissiles;
import dev.lumareth.moremissiles.block.entity.MissileSeekerBlockEntity;
import dev.ryanhcode.sable.api.physics.callback.BlockSubLevelCollisionCallback;
import dev.ryanhcode.sable.sublevel.system.SubLevelPhysicsSystem;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3d;

import java.util.concurrent.atomic.AtomicInteger;

public final class SeekerCollisionCallback implements BlockSubLevelCollisionCallback {
    public static final SeekerCollisionCallback INSTANCE = new SeekerCollisionCallback();

    /** Temporary debugging: how many calls and failures have been logged so far, to keep the log readable. */
    private static final int MAX_LOGGED = 20;
    private static final AtomicInteger loggedCalls = new AtomicInteger();
    private static final AtomicInteger loggedFailures = new AtomicInteger();

    private SeekerCollisionCallback() {}

    @Override
    public CollisionResult sable$onCollision(BlockPos hitBlockPos, @Nullable BlockPos otherHitBlockPos, Vector3d impactPosition, double impactVelocity) {
        try {
            if (loggedCalls.getAndIncrement() < MAX_LOGGED) {
                CreateBetterMissiles.LOGGER.info("[seeker-collision] hit={} other={} at={} v={}",
                        hitBlockPos, otherHitBlockPos, impactPosition, impactVelocity);
            }
            SubLevelPhysicsSystem system = SubLevelPhysicsSystem.getCurrentlySteppingSystem();
            ServerLevel serverLevel = system.getLevel();
            if (serverLevel.getBlockEntity(hitBlockPos) instanceof MissileSeekerBlockEntity seeker) {
                seeker.triggerImpactDetonation();
            }
        } catch (Throwable t) {
            // Never let an exception escape into Sable's native physics step.
            if (loggedFailures.getAndIncrement() < MAX_LOGGED) {
                CreateBetterMissiles.LOGGER.error("[seeker-collision] callback failed at {}", hitBlockPos, t);
            }
        }
        return CollisionResult.NONE;
    }
}
