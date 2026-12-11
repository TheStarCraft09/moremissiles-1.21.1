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

    public boolean isBurning() {
        return burning;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putBoolean("Burning", burning);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        burning = tag.getBoolean("Burning");
    }


    @Override
    public void sable$physicsTick(ServerSubLevel subLevel, RigidBodyHandle body, double dt) {
        if (!burning) return;
        Direction facing = getBlockState().getValue(MissileMotorBlock.FACING);
        Vec3i n = facing.getNormal();
        Vector3d pos = JOMLConversion.atCenterOf(getBlockPos());
        Vector3d impulse = new Vector3d(n.getX(), n.getY(), n.getZ()).mul(thrust * dt);
        subLevel.getOrCreateQueuedForceGroup(ForceGroups.PROPULSION.get()).applyAndRecordPointForce(pos, impulse);
    }
}

