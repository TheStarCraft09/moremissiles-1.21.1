package dev.lumareth.moremissiles.block.block;

import com.mojang.serialization.MapCodec;
import dev.lumareth.moremissiles.block.entity.MissileWarheadBlockEntity;
import dev.lumareth.moremissiles.item.ModItemTags;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/** Holds the payload: one item from the {@code warhead_eligible} tag (TNT or a CBC shell). */
public class MissileWarhead extends MissilePartBlock implements EntityBlock, CopycatPart {
    public static final MapCodec<MissileWarhead> CODEC = simpleCodec(MissileWarhead::new);

    public MissileWarhead(Properties props) {
        super(props);
    }

    @Override
    protected MapCodec<MissileWarhead> codec() {
        return CODEC;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MissileWarheadBlockEntity(pos, state);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                          InteractionHand hand, BlockHitResult hitResult) {
        if (!stack.is(ModItemTags.WARHEAD_AVAILABLE)) return super.useItemOn(stack, state, level, pos, player, hand, hitResult);
        if (level.isClientSide) return ItemInteractionResult.SUCCESS;
        if (level.getBlockEntity(pos) instanceof MissileWarheadBlockEntity be) {
            Component name = stack.getHoverName();
            ItemStack old = be.setPayload(stack);
            if (!player.isCreative()) stack.shrink(1);
            if (!old.isEmpty()) player.getInventory().placeItemBackInInventory(old);
            player.displayClientMessage(Component.translatable("message.more_missiles.warhead.loaded", name), true);
        }
        return ItemInteractionResult.SUCCESS;
    }

    @Override
    public void onRemove(BlockState blockState, Level level, BlockPos blockPos, BlockState newState, boolean isMoving) {
        if (level.getBlockEntity(blockPos) instanceof MissileWarheadBlockEntity be) {
            ItemStack payload = be.getPayload();
            if (!payload.isEmpty() && !be.isDetonated()) MissileMotorBlock.popResource(level, blockPos, payload);
        }
        super.onRemove(blockState, level, blockPos, newState, isMoving);
    }

    /**
     * Temporary test trigger: a redstone signal next to the warhead detonates it.
     *
     * @deprecated Test only. Remove once the seeker's fuze logic calls {@link MissileWarheadBlockEntity#requestDetonation()}.
     */
    @Deprecated(forRemoval = true)
    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block,
                                   BlockPos fromPos, boolean isMoving) {
        if (level.isClientSide()) return;
        if (level.hasNeighborSignal(pos) && level.getBlockEntity(pos) instanceof MissileWarheadBlockEntity be) {
            be.requestDetonation();
        }
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (placer instanceof Player player && level.getBlockEntity(pos) instanceof MissileWarheadBlockEntity be) {
            be.setOwner(player);
        }
    }

}
