package dev.lumareth.moremissiles.block.entity;

import dev.lumareth.moremissiles.block.ModBlockEntities;
import dev.lumareth.moremissiles.block.block.MissileMotorBlock;
import dev.ryanhcode.sable.api.block.BlockEntitySubLevelActor;
import dev.ryanhcode.sable.api.physics.force.ForceGroups;
import dev.ryanhcode.sable.api.physics.handle.RigidBodyHandle;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Vector3d;

public class MissileMotorBlockEntity extends CopycatBlockEntity implements BlockEntitySubLevelActor {

    private boolean burning;
    private double burnTime;
    public static double thrust = 200.0;



    public MissileMotorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.MISSILE_MOTOR.get(), pos, state);
    }

    public void setBurning(boolean burning) {
        if (this.burning != burning) {
            this.burning = burning;
            setChanged();
        }
    }

    /** Starts the motor. Returns false if there is no fuel. Calling it on a burning motor does nothing. */
    public boolean ignite() {
        if (!canBurn()) return false;
        if (!burning) {
            burning = true;
            setChanged();
        }
        return true;
    }

    public double getBurnTime() {
        return burnTime;
    }

    public boolean canBurn() {
        return burnTime > 0.0;
    }

    public boolean isBurning() {
        return burning;
    }

    public double addBurnTime(double time) {
        this.burnTime += time;
        return this.burnTime;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putBoolean("Burning", burning);
        tag.putDouble("BurnTime", burnTime);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        burning = tag.getBoolean("Burning");
        burnTime = tag.getDouble("BurnTime");
    }


    /**
     * Runs before every physics substep. Applies the thrust once, for the part of the substep the motor still has fuel
     * for, and uses that time up. The motor shuts off when the fuel runs out.
     */
    @Override
    public void sable$physicsTick(ServerSubLevel subLevel, RigidBodyHandle body, double dt) {
        if (!burning) return;
        if (burnTime <= 0.0) {
            stopBurning();
            return;
        }

        double burnDt = Math.min(dt, burnTime);
        Direction facing = getBlockState().getValue(MissileMotorBlock.FACING);
        Vec3i n = facing.getNormal();
        Vector3d pos = JOMLConversion.atCenterOf(getBlockPos());
        Vector3d impulse = new Vector3d(n.getX(), n.getY(), n.getZ()).mul(thrust * burnDt);
        subLevel.getOrCreateQueuedForceGroup(ForceGroups.PROPULSION.get()).applyAndRecordPointForce(pos, impulse);

        burnTime -= burnDt;
        if (burnTime <= 0.0) stopBurning();
    }

    private void stopBurning() {
        burnTime = 0.0;
        burning = false;
        setChanged();
    }
}
