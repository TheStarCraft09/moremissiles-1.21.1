package dev.lumareth.moremissiles.block.entity;

import dev.lumareth.moremissiles.ModServerConfig;
import dev.lumareth.moremissiles.block.ModBlockEntities;
import dev.lumareth.moremissiles.block.block.MissileSeekerBlock;
import dev.lumareth.moremissiles.utils.MissileSeekerFuzeState;
import dev.ryanhcode.sable.api.block.BlockEntitySubLevelActor;
import dev.ryanhcode.sable.api.physics.handle.RigidBodyHandle;
import dev.ryanhcode.sable.companion.SableCompanion;
import dev.ryanhcode.sable.mixinterface.clip_overwrite.ClipContextExtension;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Position;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.joml.Vector3d;

/** Stores the fuze mode and arming state of the seeker. Shared by all seeker types. */
public class MissileSeekerBlockEntity extends BlockEntity implements BlockEntitySubLevelActor {
    public MissileSeekerFuzeState fuzeState = MissileSeekerFuzeState.NONE;

    /** Set by shift-right-clicking the seeker with an empty hand. A disarmed Missile never detonates. */
    private boolean armed;

    /** Speed at the start of the latest physics substep, in blocks per second. Not saved. */
    private double speedAtSubstepStart;

    /** Speed before the substep in which a hit was reported, or -1 if no hit is waiting to be judged. */
    private double speedBeforeHit = -1;

    /** The hit slowed the Missile enough to count. Handled on the next server tick. Not saved. */
    private boolean impactConfirmed;

    private final Vector3d velocityScratch = new Vector3d();

    /** Only sweep when the seeker moved at least a block since the last substep. */
    private static final double MIN_SWEEP_DISTANCE_SQR = 1.0;
    /** After a swept hit, skip sweeping for a moment so a Missile stuck in a wall does not roll the chance every substep. */
    private static final int SWEEP_COOLDOWN_SUBSTEPS = 10;

    /** World position of the seeker at the previous substep. Not saved. */
    private Vec3 lastWorldPos;
    private int sweepCooldown;

    public MissileSeekerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.MISSILE_SEEKER.get(), pos, state);
    }

    public MissileSeekerFuzeState getFuze() {
        return fuzeState;
    }

    public void setFuzeState(MissileSeekerFuzeState fuzeState) {
        this.fuzeState = fuzeState;
        setChanged();
    }

    public boolean isArmed() {
        return armed;
    }

    public void setArmed(boolean armed) {
        this.armed = armed;
        setChanged();
    }

    private boolean impactFuzeActive() {
        return fuzeState == MissileSeekerFuzeState.IMPACT && armed;
    }

    /**
     * Runs before every physics substep. Remembers the speed, and if a hit was reported during the previous substep,
     * compares it with the speed now: the Missile must have lost at least the configured speed.
     */
    @Override
    public void sable$physicsTick(ServerSubLevel subLevel, RigidBodyHandle handle, double timeStep) {
        if (!impactFuzeActive()) {
            speedBeforeHit = -1;
            lastWorldPos = null;
            return;
        }
        sweepForTunnelling(subLevel);
        double speed = handle.getLinearVelocity(velocityScratch).length();
        if (speedBeforeHit >= 0) {
            if (speedBeforeHit - speed >= ModServerConfig.minImpactDeceleration()) {
                impactConfirmed = true;
            }
            speedBeforeHit = -1;
        }
        speedAtSubstepStart = speed;
    }

    /**
     * Sable's collisions are discrete: a Missile that moves more than about a block per substep can skip over a wall
     * without any collision being reported. So the path of the seeker since the last substep is also checked with a
     * ray. Only done while the seeker moves fast, because slower hits are caught by the collision callback.
     */
    private void sweepForTunnelling(ServerSubLevel subLevel) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        Position center = Vec3.atCenterOf(worldPosition);
        Vec3 now = SableCompanion.INSTANCE.projectOutOfSubLevel(serverLevel, center);
        Vec3 before = lastWorldPos;
        lastWorldPos = now;
        if (sweepCooldown > 0) {
            sweepCooldown--;
            return;
        }
        if (before == null || before.distanceToSqr(now) < MIN_SWEEP_DISTANCE_SQR) return;

        ClipContext context = new ClipContext(before, now, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty());
        ((ClipContextExtension) context).sable$setIgnoredSubLevel(subLevel);
        if (serverLevel.clip(context).getType() != HitResult.Type.MISS) {
            impactConfirmed = true;
            sweepCooldown = SWEEP_COOLDOWN_SUBSTEPS;
        }
    }

    /**
     * Called from the collision callback, inside Sable's physics step. Only records that a hit happened. Whether it
     * slowed the Missile is judged at the start of the next substep, and the detonation itself runs in
     * {@link #sable$tick}, outside the step, because exploding mid-step can hang the server thread.
     */
    public void markImpact() {
        if (impactFuzeActive() && speedBeforeHit < 0 && !impactConfirmed) {
            speedBeforeHit = speedAtSubstepStart;
        }
    }

    /**
     * Runs inside Sable's loop over every sublevel. The explosion destroys this Missile's sublevel and can split or
     * create others, which modifies the collection Sable is iterating and crashes the server. So the detonation is
     * queued and runs after the tick's sublevel loop has finished.
     */
    @Override
    public void sable$tick(ServerSubLevel subLevel) {
        if (!impactConfirmed) return;
        impactConfirmed = false;
        triggerImpactDetonation();
    }

    /** Rolls the impact chance, then detonates the warhead behind the seeker. */
    public boolean triggerImpactDetonation() {
        if (isRemoved() || !impactFuzeActive()) return false;
        if (!(level instanceof ServerLevel)) return false;
        if (level.getRandom().nextDouble() >= ModServerConfig.impactDetonationChance()) return false;
        Direction facing = getBlockState().getValue(MissileSeekerBlock.FACING);
        BlockPos warheadPos = worldPosition.relative(facing.getOpposite());
        if (level.getBlockEntity(warheadPos) instanceof MissileWarheadBlockEntity warhead) {
            warhead.requestDetonation();
            return true;
        }
        return false;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putString("FuzeState", fuzeState.name());
        tag.putBoolean("Armed", armed);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        fuzeState = tag.contains("FuzeState") ? MissileSeekerFuzeState.valueOf(tag.getString("FuzeState")) : MissileSeekerFuzeState.NONE;
        armed = tag.getBoolean("Armed");
    }
}
