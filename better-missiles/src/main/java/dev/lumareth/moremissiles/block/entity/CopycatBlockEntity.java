package dev.lumareth.moremissiles.block.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Stores the block whose texture a copycat Missile part shows, and hands it to the renderer as model data. */
public abstract class CopycatBlockEntity extends BlockEntity {
    /** Model data key the copycat renderer reads the copied block from. */
    public static final ModelProperty<BlockState> MIMICKED_BLOCK = new ModelProperty<>();

    private static final String MIMIC_KEY = "MimickedState";

    @Nullable
    private BlockState mimickedBlock;

    protected CopycatBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Nullable
    public BlockState getMimickedBlock() {
        return mimickedBlock;
    }

    /** Stores (or clears, with null) the copied block and re-renders it on every client. */
    public void setMimickedBlock(@Nullable BlockState state) {
        this.mimickedBlock = state;
        setChanged();
        requestModelDataUpdate();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL_IMMEDIATE);
        }
    }

    /** Forgets the copied block without dropping or syncing it, used for creative breaking. */
    public void discardMimickedBlock() {
        this.mimickedBlock = null;
    }

    @Override
    public @NotNull ModelData getModelData() {
        return ModelData.builder().with(MIMICKED_BLOCK, mimickedBlock).build();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        saveMimic(tag);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains(MIMIC_KEY, Tag.TAG_COMPOUND)) {
            BlockState loaded = NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), tag.getCompound(MIMIC_KEY));
            mimickedBlock = loaded.isAir() ? null : loaded;
        } else {
            mimickedBlock = null;
        }
    }

    private void saveMimic(CompoundTag tag) {
        if (mimickedBlock != null) {
            tag.put(MIMIC_KEY, NbtUtils.writeBlockState(mimickedBlock));
        }
    }

    /** Clients only need the copied block, not the payload, owner or fuze. */
    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        saveMimic(tag);
        return tag;
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void onDataPacket(Connection connection, ClientboundBlockEntityDataPacket packet, HolderLookup.Provider registries) {
        BlockState previous = mimickedBlock;
        super.onDataPacket(connection, packet, registries);
        if (previous != mimickedBlock) {
            requestModelDataUpdate();
            if (level != null) {
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_IMMEDIATE);
            }
        }
    }
}
