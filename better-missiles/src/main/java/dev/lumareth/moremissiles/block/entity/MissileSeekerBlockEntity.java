package dev.lumareth.moremissiles.block.entity;

import dev.lumareth.moremissiles.block.ModBlockEntities;
import dev.lumareth.moremissiles.block.block.MissileSeekerBlock;
import dev.lumareth.moremissiles.block.block.MissileWarhead;
import dev.lumareth.moremissiles.utils.MissileSeekerFuzeState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Stores the CBC fuze put on the seeker. Shared by all seeker types. */
public class MissileSeekerBlockEntity extends BlockEntity {
    public  MissileSeekerFuzeState fuzeState = MissileSeekerFuzeState.NONE;



    public boolean isArmed() { return true; }

    public boolean triggerImpactDetonation() {
        if (fuzeState != MissileSeekerFuzeState.IMPACT || !isArmed()) return false;
        if (!(level instanceof ServerLevel)) return false;
        Direction facing = getBlockState().getValue(MissileSeekerBlock.FACING);
        BlockPos warheadPos = worldPosition.relative(facing.getOpposite());
        if (level.getBlockEntity(warheadPos) instanceof MissileWarheadBlockEntity warhead) {
            return warhead.detonate();
        }
        return false;
    }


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

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putString("FuzeState", fuzeState.name());

    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        fuzeState = tag.contains("FuzeState") ? MissileSeekerFuzeState.valueOf(tag.getString("FuzeState")) : MissileSeekerFuzeState.NONE;
    }
}

