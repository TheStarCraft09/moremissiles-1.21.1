package dev.lumareth.moremissiles.compat.warium.entity;

import com.wariumce.init.CrustyChunksModParticleTypes;
import com.wariumce.procedures.TankFireProjectileHitsBlockProcedure;
import dev.lumareth.moremissiles.ModServerConfig;
import dev.lumareth.moremissiles.compat.warium.item.WariumModItems;
import dev.lumareth.moremissiles.utils.MissileWarningRegistry;
import dev.lumareth.moremissiles.utils.SelfGuidedMissile;
import dev.ryanhcode.sable.companion.SableCompanion;
import dev.ryanhcode.sable.companion.SubLevelAccess;
import dev.ryanhcode.sable.companion.math.BoundingBox3d;
import dev.ryanhcode.sable.companion.math.BoundingBox3dc;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3d;
import org.joml.Vector3dc;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Active radar homing missile. The target is handed over once at launch; after that the missile tracks it with its
 * own seeker and never contacts the launcher again. Without a hand-off it picks the nearest aircraft in its field of
 * view (maddog). Once the target is lost it stays dumb and flies straight until its fuel runs out.
 */
public class HunterSpearMissileEntity extends AbstractArrow implements GeoEntity, SelfGuidedMissile {
    // Flight, in blocks per tick. The Radar Spear tops out at about 8
    private static final double LAUNCH_SPEED = 4.0;
    private static final double MAX_SPEED = 10.0;
    private static final double ACCELERATION = 1.03;
    private static final int LIFETIME_TICKS = 260;
    // Boost phase before the seeker and proximity fuse become active, like WariumCE's missiles
    private static final int ARMING_TICKS = 10;

    // Seeker
    private static final double TURN_RATE_DEG_PER_TICK = 21.0 / 20.0;
    private static final double SEEKER_HALF_ANGLE_DEG = 30.0;
    private static final int MADDOG_SEARCH_TICKS_AT_MAX_SPEED = 30;
    // Size of the box searched around the expected target position while tracking
    private static final double TRACKING_GATE = 64.0;
    // Assumed upper bound for aircraft speed in blocks per tick, to widen the gate while the target is unseen
    private static final double MAX_TARGET_SPEED = 5.0;
    private static final double PROXIMITY_FUSE_RANGE = 6.0;
    // Added on top of WariumCE's warhead (block blast 3, damage blast 7) for a slightly bigger explosion
    private static final float EXTRA_BLOCK_BLAST_POWER = 4.0F;
    private static final float EXTRA_DAMAGE_BLAST_POWER = 9.0F;
    // How far ahead along the flight path chunks are kept loaded
    private static final int CHUNK_LOOKAHEAD_TICKS = 5;

    private enum SeekerState { SEARCHING, GUIDED, DUMB }

    private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);
    private final Set<Long> forcedChunks = new HashSet<>();

    private SeekerState seekerState = SeekerState.SEARCHING;
    @Nullable
    private UUID targetShip;
    @Nullable
    private UUID launcherShip;
    private Vec3 lastKnownTargetPos = Vec3.ZERO;
    private int lastSeenAge = 0;
    private int age = 0;
    private int ticksAtMaxSpeed = 0;
    private boolean exploded = false;
    // Not saved: a missile loaded from disk registers itself again
    private boolean registeredForWarnings = false;

    public HunterSpearMissileEntity(EntityType<? extends HunterSpearMissileEntity> type, Level level) {
        super(type, level);
        this.pickup = Pickup.DISALLOWED;
        this.setNoGravity(true);
        this.setSilent(true);
    }

    /**
     * @param carrierVelocity velocity of the aircraft the missile is launched from, per tick
     * @param launcherShip    the launching aircraft, never targeted by the seeker
     * @param target          the aircraft locked at launch, or null to search for one (maddog)
     * @param targetPos       last known position of {@code target}
     */
    public void launch(Vec3 direction, Vec3 carrierVelocity, @Nullable UUID launcherShip, @Nullable UUID target, Vec3 targetPos) {
        Vec3 heading = direction.normalize();
        this.setDeltaMovement(heading.scale(LAUNCH_SPEED).add(carrierVelocity));
        this.setYRot((float) (Mth.atan2(heading.x, heading.z) * Mth.RAD_TO_DEG));
        this.setXRot((float) (Mth.atan2(heading.y, heading.horizontalDistance()) * Mth.RAD_TO_DEG));
        this.yRotO = this.getYRot();
        this.xRotO = this.getXRot();
        this.launcherShip = launcherShip;
        if (target != null && !targetPos.equals(Vec3.ZERO)) {
            this.targetShip = target;
            this.lastKnownTargetPos = targetPos;
            this.seekerState = SeekerState.GUIDED;
        }
    }

    /**
     * @return the aircraft this missile is currently homing on, or null if it isn't guided
     */
    @Nullable
    public UUID getGuidedTarget() {
        return seekerState == SeekerState.GUIDED ? targetShip : null;
    }

    @Override
    public void tick() {
        if (level() instanceof ServerLevel serverLevel) {
            serverTick(serverLevel);
            if (isRemoved()) {
                return;
            }
        }
        super.tick();
        if (level().isClientSide()) {
            spawnExhaust();
        }
    }

    private void serverTick(ServerLevel level) {
        age++;
        if (!registeredForWarnings) {
            MissileWarningRegistry.registerSelfGuided(level, this);
            registeredForWarnings = true;
        }
        if (age > LIFETIME_TICKS || isInWater()) {
            explode();
            return;
        }

        Vec3 motion = getDeltaMovement();
        double speed = Math.min(MAX_SPEED, Math.max(motion.length(), LAUNCH_SPEED) * ACCELERATION);
        if (speed >= MAX_SPEED * 0.98) {
            ticksAtMaxSpeed++;
        }
        Vec3 heading = motion.lengthSqr() > 1.0E-6 ? motion.normalize() : Vec3.directionFromRotation(getXRot(), getYRot());

        if (age >= ARMING_TICKS) {
            heading = updateSeeker(level, heading);
            if (isRemoved()) {
                return;
            }
        }

        setDeltaMovement(heading.scale(speed));
        // Arrows are only synced occasionally on their own; this one steers every tick
        hasImpulse = true;
        playFlightSound(level);
        level.sendParticles(ParticleTypes.FLASH, getX(), getY(), getZ(), 1, 0.1, 0.1, 0.1, 0.01);
        keepChunksLoaded(level);
    }

    /**
     * @return the new heading
     */
    private Vec3 updateSeeker(ServerLevel level, Vec3 heading) {
        switch (seekerState) {
            case GUIDED -> {
                SubLevelAccess target = findTrackedTarget(level);
                if (target == null) {
                    seekerState = SeekerState.DUMB;
                    return heading;
                }
                // Before the view check: when passing close, the target swings out of view right before impact
                if (distanceToBox(position(), target.boundingBox()) <= PROXIMITY_FUSE_RANGE) {
                    explode();
                    return heading;
                }
                Vec3 targetPos = targetCenter(target);
                if (!isInSeekerView(heading, targetPos)) {
                    seekerState = SeekerState.DUMB;
                    return heading;
                }
                lastKnownTargetPos = targetPos;
                lastSeenAge = age;
                return rotateTowards(heading, interceptDirection(targetPos, targetVelocity(target)), TURN_RATE_DEG_PER_TICK * Mth.DEG_TO_RAD);
            }
            case SEARCHING -> {
                SubLevelAccess candidate = findNearestInView(level, heading);
                if (candidate != null) {
                    targetShip = candidate.getUniqueId();
                    lastKnownTargetPos = targetCenter(candidate);
                    lastSeenAge = age;
                    seekerState = SeekerState.GUIDED;
                } else if (ticksAtMaxSpeed > MADDOG_SEARCH_TICKS_AT_MAX_SPEED) {
                    seekerState = SeekerState.DUMB;
                }
                return heading;
            }
            default -> {
                return heading;
            }
        }
    }

    /**
     * Looks for the tracked aircraft near where it is expected, like a seeker following its target.
     */
    @Nullable
    private SubLevelAccess findTrackedTarget(ServerLevel level) {
        // The target may have moved since it was last seen, e.g. during the boost phase right after launch
        double size = TRACKING_GATE + (age - lastSeenAge) * MAX_TARGET_SPEED;
        BoundingBox3d gate = new BoundingBox3d(
                lastKnownTargetPos.x - size, lastKnownTargetPos.y - size, lastKnownTargetPos.z - size,
                lastKnownTargetPos.x + size, lastKnownTargetPos.y + size, lastKnownTargetPos.z + size);
        for (SubLevelAccess subLevel : SableCompanion.INSTANCE.getAllIntersecting(level, gate)) {
            if (subLevel.getUniqueId().equals(targetShip)) {
                return subLevel;
            }
        }
        return null;
    }

    @Nullable
    private SubLevelAccess findNearestInView(ServerLevel level, Vec3 heading) {
        double range = ModServerConfig.hunterSeekerRange();
        BoundingBox3d searchBox = new BoundingBox3d(
                getX() - range, getY() - range, getZ() - range,
                getX() + range, getY() + range, getZ() + range);
        SubLevelAccess nearest = null;
        double nearestDistance = Double.MAX_VALUE;
        for (SubLevelAccess subLevel : SableCompanion.INSTANCE.getAllIntersecting(level, searchBox)) {
            if (subLevel.getUniqueId().equals(launcherShip)) {
                continue;
            }
            Vec3 center = targetCenter(subLevel);
            double distance = center.distanceTo(position());
            if (distance < nearestDistance && isInSeekerView(heading, center)) {
                nearest = subLevel;
                nearestDistance = distance;
            }
        }
        return nearest;
    }

    private boolean isInSeekerView(Vec3 heading, Vec3 targetPos) {
        Vec3 lineOfSight = targetPos.subtract(position());
        double distance = lineOfSight.length();
        if (distance > ModServerConfig.hunterSeekerRange()) {
            return false;
        }
        if (distance < 1.0E-3) {
            return true;
        }
        double cos = Mth.clamp(heading.dot(lineOfSight.scale(1.0 / distance)), -1.0, 1.0);
        return Math.acos(cos) <= SEEKER_HALF_ANGLE_DEG * Mth.DEG_TO_RAD;
    }

    /**
     * Leads the target: aims where it will be when the missile arrives at its current speed.
     */
    private Vec3 interceptDirection(Vec3 targetPos, Vec3 targetVelocity) {
        double speed = Math.max(getDeltaMovement().length(), 1.0);
        double timeToGo = targetPos.distanceTo(position()) / speed;
        return targetPos.add(targetVelocity.scale(timeToGo)).subtract(position()).normalize();
    }

    /**
     * Turns {@code from} towards {@code to} by at most {@code maxAngle} radians (both unit vectors).
     */
    private static Vec3 rotateTowards(Vec3 from, Vec3 to, double maxAngle) {
        double angle = Math.acos(Mth.clamp(from.dot(to), -1.0, 1.0));
        if (angle <= maxAngle) {
            return to;
        }
        Vec3 axis = from.cross(to);
        if (axis.lengthSqr() < 1.0E-9) {
            return from;
        }
        axis = axis.normalize();
        // Rodrigues' rotation; the axis is perpendicular to from, so the axis*(axis.from) term vanishes
        return from.scale(Math.cos(maxAngle)).add(axis.cross(from).scale(Math.sin(maxAngle))).normalize();
    }

    private static Vec3 targetCenter(SubLevelAccess subLevel) {
        Vector3d center = subLevel.boundingBox().center();
        return new Vec3(center.x, center.y, center.z);
    }

    private static Vec3 targetVelocity(SubLevelAccess subLevel) {
        Vector3dc now = subLevel.logicalPose().position();
        Vector3dc before = subLevel.lastPose().position();
        return new Vec3(now.x() - before.x(), now.y() - before.y(), now.z() - before.z());
    }

    private static double distanceToBox(Vec3 point, BoundingBox3dc box) {
        double dx = Math.max(Math.max(box.minX() - point.x, 0.0), point.x - box.maxX());
        double dy = Math.max(Math.max(box.minY() - point.y, 0.0), point.y - box.maxY());
        double dz = Math.max(Math.max(box.minZ() - point.z, 0.0), point.z - box.maxZ());
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        if (!level().isClientSide()) {
            explode();
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        if (!level().isClientSide()) {
            explode();
        }
    }

    private void explode() {
        if (exploded) {
            return;
        }
        exploded = true;
        // WariumCE's missile warhead (shrapnel, effects, explosions), plus a slightly larger blast of our own.
        // Overlapping explosions don't stack damage on an entity, so the stronger one decides
        TankFireProjectileHitsBlockProcedure.execute(level(), getX(), getY(), getZ(), this);
        level().explode(this, getX(), getY(), getZ(), EXTRA_BLOCK_BLAST_POWER, Level.ExplosionInteraction.TNT);
        level().explode(this, getX(), getY(), getZ(), EXTRA_DAMAGE_BLAST_POWER, Level.ExplosionInteraction.NONE);
        discard();
    }

    // Exhaust and sound, done the same way as WariumCE's Radar Spear

    private void spawnExhaust() {
        for (int i = 0; i < 2; i++) {
            level().addParticle(CrustyChunksModParticleTypes.ROCKET_SMOKE.get(),
                    getX() + Mth.nextDouble(random, -0.05, 0.05),
                    getY() + Mth.nextDouble(random, -0.05, 0.05),
                    getZ() + Mth.nextDouble(random, -0.05, 0.05),
                    Mth.nextDouble(random, -0.05, 0.05),
                    Mth.nextDouble(random, -0.05, 0.05),
                    Mth.nextDouble(random, -0.05, 0.05));
        }
        Vec3 motion = getDeltaMovement();
        level().addParticle(CrustyChunksModParticleTypes.ROCKET_FLAME.get(), getX(), getY(), getZ(), motion.x, motion.y, motion.z);
    }

    private void playFlightSound(ServerLevel level) {
        if (age % 5 != 0) {
            return;
        }
        float pitch = (float) (2.0 - age / (double) (LIFETIME_TICKS + 10));
        BlockPos pos = blockPosition();
        playWariumSound(level, pos, "rocketflight", 10.0F, pitch);
        playWariumSound(level, pos, "rocketfar", 25.0F, pitch);
    }

    private static void playWariumSound(ServerLevel level, BlockPos pos, String name, float volume, float pitch) {
        SoundEvent sound = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("wariumce", name));
        if (sound != null) {
            level.playSound(null, pos, sound, SoundSource.NEUTRAL, volume, pitch);
        }
    }

    // Chunk loading: keep the current chunk and the next few ticks of flight path loaded

    private void keepChunksLoaded(ServerLevel level) {
        Set<Long> wanted = new HashSet<>();
        Vec3 motion = getDeltaMovement();
        for (int ticksAhead = 0; ticksAhead <= CHUNK_LOOKAHEAD_TICKS; ticksAhead++) {
            Vec3 pos = position().add(motion.scale(ticksAhead));
            wanted.add(ChunkPos.asLong(BlockPos.containing(pos)));
        }
        for (long chunk : wanted) {
            if (forcedChunks.add(chunk)) {
                MissileChunkLoading.TICKETS.forceChunk(level, this, ChunkPos.getX(chunk), ChunkPos.getZ(chunk), true, true);
            }
        }
        forcedChunks.removeIf(chunk -> {
            if (wanted.contains(chunk)) {
                return false;
            }
            MissileChunkLoading.TICKETS.forceChunk(level, this, ChunkPos.getX(chunk), ChunkPos.getZ(chunk), false, true);
            return true;
        });
    }

    @Override
    public void remove(RemovalReason reason) {
        if (level() instanceof ServerLevel serverLevel) {
            for (long chunk : forcedChunks) {
                MissileChunkLoading.TICKETS.forceChunk(serverLevel, this, ChunkPos.getX(chunk), ChunkPos.getZ(chunk), false, true);
            }
            forcedChunks.clear();
        }
        super.remove(reason);
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        // The model is 3 blocks long; the hitbox only 0.5
        return getBoundingBox().inflate(1.5);
    }

    @Override
    protected ItemStack getDefaultPickupItem() {
        return new ItemStack(WariumModItems.HUNTER_MISSILE.get());
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("SeekerState", seekerState.name());
        if (targetShip != null) {
            tag.putUUID("TargetShip", targetShip);
        }
        if (launcherShip != null) {
            tag.putUUID("LauncherShip", launcherShip);
        }
        tag.putDouble("LastTargetX", lastKnownTargetPos.x);
        tag.putDouble("LastTargetY", lastKnownTargetPos.y);
        tag.putDouble("LastTargetZ", lastKnownTargetPos.z);
        tag.putInt("Age", age);
        tag.putInt("LastSeenAge", lastSeenAge);
        tag.putInt("TicksAtMaxSpeed", ticksAtMaxSpeed);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        try {
            seekerState = SeekerState.valueOf(tag.getString("SeekerState"));
        } catch (IllegalArgumentException e) {
            seekerState = SeekerState.DUMB;
        }
        targetShip = tag.hasUUID("TargetShip") ? tag.getUUID("TargetShip") : null;
        launcherShip = tag.hasUUID("LauncherShip") ? tag.getUUID("LauncherShip") : null;
        lastKnownTargetPos = new Vec3(tag.getDouble("LastTargetX"), tag.getDouble("LastTargetY"), tag.getDouble("LastTargetZ"));
        age = tag.getInt("Age");
        lastSeenAge = tag.getInt("LastSeenAge");
        ticksAtMaxSpeed = tag.getInt("TicksAtMaxSpeed");
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return animationCache;
    }
}
