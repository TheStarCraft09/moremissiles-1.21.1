package dev.lumareth.moremissiles.block.entity;

import dev.lumareth.moremissiles.block.ModBlockEntities;
import dev.lumareth.moremissiles.compat.cbc.WarheadDetonator;
import dev.ryanhcode.sable.companion.SableCompanion;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Position;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.UUID;

/** Stores the warhead's single payload item. */
public class MissileWarheadBlockEntity extends CopycatBlockEntity {
    private ItemStack payload = ItemStack.EMPTY;
    @Nullable private UUID owner;
    private boolean detonated;

    public MissileWarheadBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.MISSILE_WARHEAD.get(), pos, state);
    }

    public ItemStack getPayload() {
        return payload;
    }

    /** Sets the payload (one item) and returns the one it replaced. */
    public ItemStack setPayload(ItemStack stack) {
        ItemStack old = payload;
        payload = stack.copyWithCount(1);
        setChanged();
        return old;
    }

    public void setOwner(@Nullable Player player) {
        this.owner = player == null ? null : player.getUUID();
        setChanged();
    }

    @Nullable
    public LivingEntity getOwner() {
        if (owner == null || !(level instanceof ServerLevel serverLevel)) return null;
        return serverLevel.getPlayerByUUID(owner);
    }

    public boolean detonate() {
        if (!(level instanceof ServerLevel serverLevel ) || payload.isEmpty()) return false;
        detonated = true;
        boolean ok;
        if (payload.is(Items.TNT)) {
            ok = detonateTnt(serverLevel, worldPosition, getOwner());
        } else {
            ok = WarheadDetonator.detonate(serverLevel, worldPosition, payload, getOwner());
        }
        if (ok) setPayload(ItemStack.EMPTY);
        else detonated = false;
        return ok;
    }

    public boolean isDetonated() {
        return detonated;
    }

    public static boolean detonateTnt(ServerLevel level, BlockPos pos, @Nullable LivingEntity owner) {
        Position at = Vec3.atCenterOf(pos);
        Vec3 world = SableCompanion.INSTANCE.projectOutOfSubLevel(level, at);
        level.explode(owner, world.x, world.y, world.z, 4.0F, Level.ExplosionInteraction.TNT);
        return true;
    }


    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (!payload.isEmpty()) tag.put("Payload", payload.save(registries));
        if (owner != null) tag.putUUID("Owner", owner);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        payload = ItemStack.parseOptional(registries, tag.getCompound("Payload"));
        owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
    }
}
