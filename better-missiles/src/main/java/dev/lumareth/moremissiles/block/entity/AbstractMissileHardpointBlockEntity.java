package dev.lumareth.moremissiles.block.entity;

import dev.lumareth.moremissiles.CreateBetterMissiles;
import dev.lumareth.moremissiles.ModServerConfig;
import dev.lumareth.moremissiles.block.block.AbstractHardpointBlock;
import dev.lumareth.moremissiles.utils.ControllerTargetData;
import dev.lumareth.moremissiles.utils.missile.HardpointGeometry;
import dev.lumareth.moremissiles.utils.missile.HardpointSlot;
import dev.lumareth.moremissiles.utils.missile.HardpointUtils;
import dev.lumareth.moremissiles.utils.missile.Missile;
import dev.ryanhcode.sable.api.physics.constraint.FixedConstraintConfiguration;
import dev.ryanhcode.sable.api.physics.constraint.FixedConstraintHandle;
import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.companion.SableCompanion;
import dev.ryanhcode.sable.companion.SubLevelAccess;
import dev.ryanhcode.sable.companion.math.BoundingBox3d;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaterniondc;
import org.joml.Vector3d;
import org.joml.Vector3dc;

import java.util.Optional;
import java.util.UUID;

/**
 * Everything every hardpoint block entity shares: holding missiles with a fixed constraint, releasing them and
 * launching them. A concrete hardpoint only overrides the hooks.
 * <p>
 * Every state change (attach, launch, restore) happens in {@link #serverTick()} or in a call made from the server
 * thread outside Sable's loops. Block updates and redstone only set a flag.
 */
public abstract class AbstractMissileHardpointBlockEntity extends BlockEntity {

    private BlockPos ControlPos;
    private double channel = 0D;
    private double currentTarget = 0D;
    private Vec3 TargetPos;
    private Vec3 TargetVelocity;
    private boolean Trigger = false;
    private boolean wasControlTriggered = false;

    public enum LaunchResult { NO_MISSILE, LAUNCHED, LAUNCHED_NO_FUEL }

    /** How long a held missile may stay unfound after a load before it is given up as destroyed. */
    private static final long RESTORE_TIMEOUT_TICKS = 200;
    private static final int RESTORE_MAX_FAILURES = 20;
    private static final int ATTACH_SCAN_INTERVAL_TICKS = 5;
    /** After a launch, do not grab missiles for a moment, or the one that just left would be grabbed again. */
    private static final long ATTACH_COOLDOWN_TICKS = 40;

    private HardpointSlot[] slots;
    private boolean wasPowered;
    private boolean fireRequested;
    private long noAttachUntil;

    protected AbstractMissileHardpointBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    // ---------------------------------------------------------------- hooks a concrete hardpoint can override

    protected int getSlotCount() {
        return 1;
    }

    @Nullable
    protected BlockEntity getControlNodeBE(BlockPos bp) {
        return level.getBlockEntity(bp);
    }
    protected double getChannel() {
        return this.getPersistentData().getDouble("Channel");
    }

    /** Where the missile's centre of mass hangs, in block coordinates (0 to 1 is inside the block). */
    protected Vec3 getAnchorLocal(int slot) {
        return new Vec3(0.5, 0.5, 0.5);
    }

    protected Direction getNoseDirection() {
        return getBlockState().getValue(AbstractHardpointBlock.FACING);
    }

    protected double getLaunchSpeed() {
        return ModServerConfig.hardpointLaunchSpeed();
    }

    protected double getAttachRadius() {
        return 1.5;
    }

    protected double getAttachAngleDegrees() {
        return 25.0;
    }

    // ---------------------------------------------------------------- slots

    private HardpointSlot[] slots() {
        if (slots == null) {
            slots = new HardpointSlot[getSlotCount()];
            for (int i = 0; i < slots.length; i++) slots[i] = new HardpointSlot();
        }
        return slots;
    }

    public boolean hasMissile(int slot) {
        return !slots()[slot].isEmpty();
    }

    private boolean holds(UUID missileId) {
        for (HardpointSlot slot : slots()) {
            if (missileId.equals(slot.missileId())) return true;
        }
        return false;
    }

    /** The sublevel the hardpoint itself is part of, or null if it is in the normal world. */
    @Nullable
    private ServerSubLevel carrier() {
        SubLevelAccess access = SableCompanion.INSTANCE.getContaining(this);
        return access instanceof ServerSubLevel serverSubLevel ? serverSubLevel : null;
    }

    private Optional<Missile> resolve(HardpointSlot slot) {
        if (!(level instanceof ServerLevel serverLevel) || slot.missileId() == null) return Optional.empty();
        ServerSubLevelContainer container = SubLevelContainer.getContainer(serverLevel);
        if (container == null) return Optional.empty();
        SubLevel subLevel = container.getSubLevel(slot.missileId());
        return subLevel == null ? Optional.empty() : Missile.of(subLevel);
    }

    // ---------------------------------------------------------------- triggers

    /** Called by the block when a neighbour changes. Fires once when the signal turns on. */
    public void onRedstone(boolean powered) {
        if (powered && !wasPowered) requestFire();
        wasPowered = powered;
    }

    /** Asks for a launch on the next tick, so it never runs inside a block update. */
    public void requestFire() {
        fireRequested = true;
    }

    // ---------------------------------------------------------------- tick

    public void serverTick() {
        if (!(level instanceof ServerLevel serverLevel)) return;

        CompoundTag data = this.getPersistentData();
        if (fireRequested) {
            fireRequested = false;
            fire();
        }


        restoreConstraints(serverLevel);
        if (serverLevel.getGameTime() % ATTACH_SCAN_INTERVAL_TICKS == 0) {
            scanForMissiles(serverLevel);
        }

        if (!data.contains("ControlX") || !data.contains("ControlY") || !data.contains("ControlZ")) {
            return;
        }
        double controlX = data.getDouble("ControlX");
        double controlY = data.getDouble("ControlY");
        double controlZ = data.getDouble("ControlZ");
        this.channel = getChannel();
        this.ControlPos = BlockPos.containing(controlX, controlY, controlZ);
        ControllerTargetData targetData;
        BlockEntity controlBlockEntity = getControlNodeBE(ControlPos);
        if (controlBlockEntity != null) {
            currentTarget = controlBlockEntity.getPersistentData().getDouble("SelectedTarget");
        } else {
            currentTarget = 0D;
        }
        targetData = HardpointUtils.getTargetDataFromControlNode(controlBlockEntity, level, currentTarget);
        Trigger = HardpointUtils.getTriggerFromControlNode(controlBlockEntity, level, channel);
        TargetPos = targetData.position();
        TargetVelocity = targetData.velocity();
        data.putDouble("TargetX", TargetPos.x);
        data.putDouble("TargetY", TargetPos.y);
        data.putDouble("TargetZ", TargetPos.z);
        data.putDouble("MX", TargetVelocity.x);
        data.putDouble("MY", TargetVelocity.y);
        data.putDouble("MZ", TargetVelocity.z);
        setChanged();

        boolean risingEdge = Trigger && !wasControlTriggered;
        wasControlTriggered = Trigger;

        if (risingEdge) {
            requestFire();
        }
    }

    // ---------------------------------------------------------------- attach

    /** Looks for a missile near each empty slot and attaches the first one that fits. */
    private void scanForMissiles(ServerLevel serverLevel) {
        if (serverLevel.getGameTime() < noAttachUntil) return;
        ServerSubLevel carrier = carrier();

        for (int i = 0; i < slots().length; i++) {
            if (!slots()[i].isEmpty()) continue;

            Vec3 anchor = getAnchorLocal(i);
            Vector3d anchorPos = new Vector3d(worldPosition.getX() + anchor.x, worldPosition.getY() + anchor.y, worldPosition.getZ() + anchor.z);
            if (carrier != null) carrier.logicalPose().transformPosition(anchorPos);   // plot space to world space

            double r = getAttachRadius() + 2.0;
            BoundingBox3d box = new BoundingBox3d(anchorPos.x - r, anchorPos.y - r, anchorPos.z - r,
                    anchorPos.x + r, anchorPos.y + r, anchorPos.z + r);
            for (SubLevelAccess candidate : SableCompanion.INSTANCE.getAllIntersecting(serverLevel, box)) {
                if (candidate instanceof ServerSubLevel missileSub && tryAttach(missileSub, i)) break;
            }
        }
    }

    /**
     * Holds the missile in the slot if it is close enough and pointing the right way.
     *
     * @return true if the missile is now held
     */
    public boolean tryAttach(ServerSubLevel missileSub, int slotIndex) {
        if (!(level instanceof ServerLevel serverLevel)) return false;
        HardpointSlot slot = slots()[slotIndex];
        if (!slot.isEmpty() || holds(missileSub.getUniqueId())) return false;

        ServerSubLevel carrier = carrier();
        if (carrier == missileSub) return false;
        Optional<Missile> missile = Missile.of(missileSub);
        if (missile.isEmpty()) return false;

        Vec3 anchor = getAnchorLocal(slotIndex);
        // The anchor is in the same space as the block position: world space in the world, plot space on a sublevel.
        Vector3d pos1 = new Vector3d(worldPosition.getX() + anchor.x, worldPosition.getY() + anchor.y, worldPosition.getZ() + anchor.z);

        Optional<HardpointGeometry.AttachPlan> plan = HardpointGeometry.plan(pos1,
                carrier == null ? null : carrier.logicalPose(), getNoseDirection(), missile.get(),
                getAttachRadius(), getAttachAngleDegrees());
        if (plan.isEmpty()) return false;

        HardpointGeometry.AttachPlan p = plan.get();
        FixedConstraintHandle handle = createConstraint(serverLevel, carrier, missileSub, p.pos1(), p.pos2(), p.orientation());
        if (handle == null) return false;

        slot.hold(missileSub.getUniqueId(), p.pos1(), p.pos2(), p.orientation(), handle);
        setChanged();
        return true;
    }

    /** Builds the fixed constraint between the carrier (or the world) and the missile. Null if Sable refuses. */
    @Nullable
    private FixedConstraintHandle createConstraint(ServerLevel serverLevel, @Nullable ServerSubLevel carrier, ServerSubLevel missileSub,
                                                   Vector3dc pos1, Vector3dc pos2, Quaterniondc orientation) {
        ServerSubLevelContainer container = SubLevelContainer.getContainer(serverLevel);
        if (container == null) return null;
        try {
            return container.physicsSystem().getPipeline().addConstraint(carrier, missileSub,
                    new FixedConstraintConfiguration(pos1, pos2, orientation));
        } catch (IllegalArgumentException e) {
            // Sable checks that the anchors are in the right coordinate space and throws if not.
            CreateBetterMissiles.LOGGER.error("[hardpoint] Sable refused the constraint at {}", worldPosition, e);
            return null;
        }
    }

    // ---------------------------------------------------------------- restore after load

    /**
     * Constraints are not saved by Sable, so after a load every held slot has an id but no live constraint. Rebuild it
     * once the missile's sublevel is loaded. A missile that never turns up is given up after a while, because it was
     * probably destroyed. We do not give up immediately: it may just be slow to load.
     */
    private void restoreConstraints(ServerLevel serverLevel) {
        ServerSubLevelContainer container = SubLevelContainer.getContainer(serverLevel);
        if (container == null) return;

        for (HardpointSlot slot : slots()) {
            if (slot.isEmpty() || slot.hasLiveConstraint()) continue;

            SubLevel found = container.getSubLevel(slot.missileId());
            if (found instanceof ServerSubLevel missileSub && !missileSub.isRemoved()) {
                FixedConstraintHandle handle = createConstraint(serverLevel, carrier(), missileSub,
                        slot.pos1(), slot.pos2(), slot.orientation());
                if (handle != null) {
                    slot.setHandle(handle);
                    slot.setMissingSince(-1);
                } else if (slot.countRestoreFailure() > RESTORE_MAX_FAILURES) {
                    slot.clear();
                    setChanged();
                }
            } else {
                if (slot.missingSince() < 0) {
                    slot.setMissingSince(serverLevel.getGameTime());
                } else if (serverLevel.getGameTime() - slot.missingSince() > RESTORE_TIMEOUT_TICKS) {
                    slot.clear();
                    setChanged();
                }
            }
        }
    }

    // ---------------------------------------------------------------- launch and release

    /** Launches the first held missile. */
    public LaunchResult fire() {
        for (int i = 0; i < slots().length; i++) {
            if (!slots()[i].isEmpty()) return launch(i);
        }
        return LaunchResult.NO_MISSILE;
    }

    /**
     * Lets the missile go, lights its motor and gives it its launch speed. The order matters: the missile must be free
     * before it is pushed, or it would be pulling against its own constraint.
     */
    public LaunchResult launch(int slotIndex) {
        HardpointSlot slot = slots()[slotIndex];
        if (slot.isEmpty()) return LaunchResult.NO_MISSILE;

        Optional<Missile> missile = resolve(slot);
        slot.clear();                                   // removes the constraint and forgets the missile
        if (level != null) noAttachUntil = level.getGameTime() + ATTACH_COOLDOWN_TICKS;
        setChanged();

        if (missile.isEmpty()) return LaunchResult.NO_MISSILE;
        boolean lit = missile.get().ignite();
        missile.get().launchSpeed(getLaunchSpeed());
        return lit ? LaunchResult.LAUNCHED : LaunchResult.LAUNCHED_NO_FUEL;
    }

    /** Lets every missile go without launching it, for example when the hardpoint block is broken. */
    public void releaseAll() {
        for (HardpointSlot slot : slots()) slot.clear();
        setChanged();
    }

    /**
     * Called when the block entity goes away, which also happens when the chunk unloads. Only the constraint is
     * removed here, not the saved data, so the missile is held again when the chunk loads. Breaking the block calls
     * {@link #releaseAll()} first, which does clear the data.
     */
    @Override
    public void setRemoved() {
        super.setRemoved();
        if (slots != null) {
            for (HardpointSlot slot : slots) slot.releaseConstraint();
        }
    }

    // ---------------------------------------------------------------- save and load

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ListTag list = new ListTag();
        for (HardpointSlot slot : slots()) list.add(slot.toNbt());
        tag.put("Slots", list);
        if (this.ControlPos != null) {
            tag.put("ControlPos", NbtUtils.writeBlockPos(this.ControlPos));
        }
        if (this.channel != 0D) {
            tag.putDouble("Channel", this.channel);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        ListTag list = tag.getList("Slots", Tag.TAG_COMPOUND);
        HardpointSlot[] loaded = slots();
        for (int i = 0; i < loaded.length; i++) {
            if (i < list.size()) loaded[i].fromNbt(list.getCompound(i));
            else loaded[i].clear();
        }
        if (tag.contains("ControlPos")) {
            this.ControlPos = NbtUtils.readBlockPos(tag, "ControlPos").orElse(null);
        }
        if (tag.contains("Channel")) {
            this.channel = tag.getDouble("Channel");
        }
    }
}
