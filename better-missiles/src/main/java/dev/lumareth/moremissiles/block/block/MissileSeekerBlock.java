package dev.lumareth.moremissiles.block.block;

import dev.lumareth.moremissiles.block.entity.MissileSeekerBlockEntity;
import dev.lumareth.moremissiles.utils.MissileSeekerFuzeState;
import dev.lumareth.moremissiles.utils.callbacks.SeekerCollisionCallback;
import dev.ryanhcode.sable.api.block.BlockWithSubLevelCollisionCallback;
import dev.ryanhcode.sable.api.physics.callback.BlockSubLevelCollisionCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import rbasamoyai.createbigcannons.munitions.fuzes.FuzeItem;
import rbasamoyai.createbigcannons.munitions.fuzes.ImpactFuzeItem;
import rbasamoyai.createbigcannons.munitions.fuzes.InertiaFuzeItem;
import rbasamoyai.createbigcannons.munitions.fuzes.ProximityFuzeItem;

/**
 * Nose of the Missile. Finds the target and holds the CBC fuze (stored in {@link MissileSeekerBlockEntity}).
 * One subclass per seeker type (IR, SARH, ARH, ARM, beam-riding).
 */
public abstract class MissileSeekerBlock extends MissilePartBlock implements EntityBlock, BlockWithSubLevelCollisionCallback {

    protected MissileSeekerBlock(Properties props) {
        super(props);
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MissileSeekerBlockEntity(pos, state);
    }

    @Override
    protected ItemInteractionResult useItemOn(@NotNull ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hitResult) {
        if (!(stack.getItem() instanceof FuzeItem)) return super.useItemOn(stack, state, level, pos, player, hand, hitResult);
        MissileSeekerFuzeState mode = null;
        if (stack.getItem() instanceof ImpactFuzeItem) mode = MissileSeekerFuzeState.IMPACT;
        else if (stack.getItem() instanceof InertiaFuzeItem) mode = MissileSeekerFuzeState.INERTIA;
        else if (stack.getItem() instanceof ProximityFuzeItem) mode = MissileSeekerFuzeState.PROXIMITY;
        if (mode == null) return super.useItemOn(stack, state, level, pos, player, hand, hitResult);
        if (level.isClientSide) return ItemInteractionResult.SUCCESS;
        if (level.getBlockEntity(pos) instanceof MissileSeekerBlockEntity be) {
            be.setFuzeState(mode);
            player.displayClientMessage(Component.translatable("message.more_missiles.seeker.fuze_set",
                    Component.translatable("message.more_missiles.fuze_mode." + mode.name().toLowerCase())), true);
        }
        return ItemInteractionResult.SUCCESS;
    }
    @Override
    public BlockSubLevelCollisionCallback sable$getCallback() {
        return SeekerCollisionCallback.INSTANCE;
    }

    /** Shift-right-click with an empty hand arms or disarms the Missile. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!player.isShiftKeyDown() || !player.getMainHandItem().isEmpty()) {
            return super.useWithoutItem(state, level, pos, player, hit);
        }
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof MissileSeekerBlockEntity seeker) {
            boolean armed = !seeker.isArmed();
            seeker.setArmed(armed);
            player.displayClientMessage(Component.translatable(
                    armed ? "message.more_missiles.seeker.armed" : "message.more_missiles.seeker.disarmed"), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    // TODO: how this seeker type finds and tracks its target.
}
