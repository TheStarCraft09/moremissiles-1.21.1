package dev.lumareth.moremissiles.compat.warium.block.entity;

import dev.lumareth.moremissiles.compat.warium.block.WariumModBlockEntities;
import dev.lumareth.moremissiles.compat.warium.block.block.InternalHardpointBlock;
import dev.lumareth.moremissiles.compat.warium.block.records.ControllerTargetData;
import dev.lumareth.moremissiles.compat.warium.block.states.HardpointType;
import dev.lumareth.moremissiles.compat.warium.block.states.Missiletype;
import dev.lumareth.moremissiles.utils.MissileWarningRegistry;
import dev.lumareth.moremissiles.compat.warium.utils.procedures.HardpointProcedures;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static dev.lumareth.moremissiles.compat.warium.block.block.InternalHardpointBlock.EXTENDED;

/**
 * Shared by single and double internal bays; the slot count comes from the {@link InternalHardpointBlock}.
 * <p>
 * Radar Spears read their target from this hardpoint every tick, so all Radar Spears from one bay always chase the
 * same target. Once one is fired the bay holds that lock until every Radar Spear it fired is gone: it keeps guiding
 * them onto the locked aircraft even if the control node switches targets, and refuses to fire another Radar Spear
 * unless the node is locked onto that same aircraft again.
 */
public class InternalHardpointBlockEntity extends HardpointBlockEntity {
    // Longer than a Radar Spear's 130 tick flight; a lock older than this is dropped even if the missile survives
    private static final long MAX_LOCK_TICKS = 400;
    // How far the locked aircraft is searched for around its last published position, each tick
    private static final double LOCK_SEARCH_RADIUS = 64.0D;

    private final List<UUID> radarMissilesInFlight = new ArrayList<>();
    // The locked aircraft, or null if the node reported none (e.g. a WariumCE control block): then lockedTarget holds
    @Nullable
    private UUID lockedShip;
    private double lockedTarget;
    private long lockedAt;

    public InternalHardpointBlockEntity(BlockPos pos, BlockState blockState) {
        super(WariumModBlockEntities.INTERNAL_HARDPOINT.get(), pos, blockState);
    }

    @Override
    public void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        radarMissilesInFlight.clear();
        for (Tag missile : tag.getList("RadarMissiles", Tag.TAG_INT_ARRAY)) {
            radarMissilesInFlight.add(NbtUtils.loadUUID(missile));
        }
        lockedShip = tag.hasUUID("LockedShip") ? tag.getUUID("LockedShip") : null;
        lockedTarget = tag.getDouble("LockedTarget");
        lockedAt = tag.getLong("LockedAt");
    }

    @Override
    public void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (!radarMissilesInFlight.isEmpty()) {
            ListTag missiles = new ListTag();
            for (UUID missile : radarMissilesInFlight) {
                missiles.add(NbtUtils.createUUID(missile));
            }
            tag.put("RadarMissiles", missiles);
            if (lockedShip != null) {
                tag.putUUID("LockedShip", lockedShip);
            }
            tag.putDouble("LockedTarget", lockedTarget);
            tag.putLong("LockedAt", lockedAt);
        }
    }

    private int getMissileSlots() {
        return this.getBlockState().getBlock() instanceof InternalHardpointBlock block ? block.getMissileSlots() : 1;
    }

    /**
     * Extends the bay while the control node has this hardpoint's channel selected, retracts it otherwise.
     * Runs before the firing logic so a trigger on a freshly selected channel already finds the bay open.
     */
    @Override
    public void tick() {
        assert this.level != null;
        BlockState blockState = this.getBlockState();
        boolean selected = isChannelSelected();
        if (blockState.getValue(EXTENDED) != selected) {
            level.setBlock(this.worldPosition, blockState.setValue(EXTENDED, selected), Block.UPDATE_CLIENTS);
        }
        releaseLockIfMissilesGone();
        super.tick();
    }

    private boolean isChannelSelected() {
        BlockEntity control = getControlBlockEntity();
        return control != null
                && control.getPersistentData().getDouble("Channel") == this.getPersistentData().getDouble("Channel");
    }

    private boolean hasRadarLock() {
        return !radarMissilesInFlight.isEmpty();
    }

    private void releaseLockIfMissilesGone() {
        if (!hasRadarLock() || !(level instanceof ServerLevel serverLevel)) {
            return;
        }
        if (serverLevel.getGameTime() - lockedAt > MAX_LOCK_TICKS) {
            radarMissilesInFlight.clear();
        } else {
            radarMissilesInFlight.removeIf(missile -> {
                Entity entity = serverLevel.getEntity(missile);
                return entity == null || entity.isRemoved();
            });
        }
        if (!hasRadarLock()) {
            lockedShip = null;
            setChanged();
        }
    }

    @Nullable
    private static UUID nodeLockedShip(@Nullable BlockEntity control) {
        if (control == null) {
            return null;
        }
        String ship = control.getPersistentData().getString(MissileWarningRegistry.LOCKED_SHIP_KEY);
        return ship.isEmpty() ? null : UUID.fromString(ship);
    }

    /**
     * @return whether the node is (still) on the target the bay's in-flight Radar Spears are locked onto
     */
    private boolean nodeOnLockedTarget(@Nullable BlockEntity control) {
        if (control == null) {
            return false;
        }
        if (lockedShip != null) {
            return lockedShip.equals(nodeLockedShip(control));
        }
        return control.getPersistentData().getDouble("SelectedTarget") == lockedTarget;
    }

    /**
     * While a Radar Spear is in flight, keeps publishing the locked target instead of whatever the node selected.
     */
    @Override
    protected ControllerTargetData resolveTargetData(@Nullable BlockEntity controlBlockEntity, double selectedTarget) {
        if (!hasRadarLock() || nodeOnLockedTarget(controlBlockEntity)) {
            return super.resolveTargetData(controlBlockEntity, selectedTarget);
        }
        if (lockedShip == null) {
            // No aircraft to follow by itself: keep reading the track the missile was fired at
            return super.resolveTargetData(controlBlockEntity, lockedTarget);
        }
        ControllerTargetData tracked = HardpointProcedures.findSubLevelTarget(level, lockedShip, getTargetPos(), LOCK_SEARCH_RADIUS);
        // Lost it: the missiles fly on towards where it was last seen
        return tracked != null ? tracked : new ControllerTargetData(getTargetPos(), getTargetVelocity());
    }

    @Override
    protected boolean canFire() {
        BlockState blockState = this.getBlockState();
        if (!blockState.getValue(EXTENDED)) {
            return false;
        }
        for (int slot = 0; slot < getMissileSlots(); slot++) {
            if (blockState.getValue(InternalHardpointBlock.slotProperty(slot)) != Missiletype.EMPTY) {
                return true;
            }
        }
        return false;
    }

    /**
     * Fires the first loaded slot that may fire. Called once per trigger press, so a double bay needs two presses
     * to empty. A Radar Spear is held back while the bay is locked onto a different target than the node's.
     *
     * @return the fired missile if it is radar guided, otherwise null
     */
    @Nullable
    @Override
    public Entity fireMissile() {
        if (!canFire()) {
            return null;
        }
        BlockState blockState = this.getBlockState();
        BlockEntity control = getControlBlockEntity();
        for (int slot = 0; slot < getMissileSlots(); slot++) {
            Missiletype missiletype = blockState.getValue(InternalHardpointBlock.slotProperty(slot));
            if (missiletype == Missiletype.EMPTY
                    || missiletype == Missiletype.SARH && hasRadarLock() && !nodeOnLockedTarget(control)) {
                continue;
            }
            Entity radarGuidedMissile = null;
            switch (missiletype) {
                case IR -> HardpointProcedures.fireSeekerSpear(level, this.worldPosition, HardpointType.INTERNAL, getLaunchDirection());
                case SARH -> {
                    radarGuidedMissile = HardpointProcedures.fireRadarSpear(level, this.worldPosition, HardpointType.INTERNAL, getLaunchDirection());
                    if (radarGuidedMissile != null) {
                        lockOn(control, radarGuidedMissile);
                    }
                }
                case SACLOCS -> HardpointProcedures.fireStrikeSpear(level, this.worldPosition, HardpointType.INTERNAL, getLaunchDirection());
            }
            level.setBlock(this.worldPosition, blockState.setValue(InternalHardpointBlock.slotProperty(slot), Missiletype.EMPTY), Block.UPDATE_CLIENTS);
            return radarGuidedMissile;
        }
        return null;
    }

    private void lockOn(@Nullable BlockEntity control, Entity radarGuidedMissile) {
        if (!hasRadarLock()) {
            lockedShip = nodeLockedShip(control);
            lockedTarget = control == null ? 0D : control.getPersistentData().getDouble("SelectedTarget");
        }
        lockedAt = level.getGameTime();
        radarMissilesInFlight.add(radarGuidedMissile.getUUID());
        setChanged();
    }

    @Override
    protected void onRadarMissileFired(ServerLevel serverLevel, Entity radarGuidedMissile) {
        if (lockedShip != null) {
            MissileWarningRegistry.registerLocked(serverLevel, radarGuidedMissile, lockedShip);
        } else {
            super.onRadarMissileFired(serverLevel, radarGuidedMissile);
        }
    }
}
