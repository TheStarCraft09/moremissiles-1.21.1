package dev.lumareth.moremissiles.block.block;

import com.mojang.serialization.MapCodec;
import dev.lumareth.moremissiles.block.entity.MissileMotorBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.common.Tags;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import rbasamoyai.createbigcannons.munitions.big_cannon.propellant.PowderChargeItem;

import java.util.Locale;

/** Tail of the Missile. Thrust and steering live in {@link MissileMotorBlockEntity}. */
public class MissileMotorBlock extends MissilePartBlock implements EntityBlock, CopycatPart, CrossedPlateLiftProvider {
    public static final MapCodec<MissileMotorBlock> CODEC = simpleCodec(MissileMotorBlock::new);

    public MissileMotorBlock(Properties props) {
        super(props);
    }

    @Override
    protected MapCodec<MissileMotorBlock> codec() {
        return CODEC;
    }

    /** Test ignition: a redstone signal next to the motor turns it on. */
    /*
    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block,
                                   BlockPos fromPos, boolean isMoving) {
        if (level.isClientSide()) return;
        if (level.getBlockEntity(pos) instanceof MissileMotorBlockEntity motor) {
            if (level.hasNeighborSignal(pos)) motor.ignite();
        }
    }
    */

    @Override
    protected ItemInteractionResult useItemOn(@NotNull ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hitResult) {
        boolean powderCharge = stack.getItem() instanceof PowderChargeItem;
        boolean gunpowder = stack.is(Tags.Items.GUNPOWDERS);
        if (!powderCharge && !gunpowder) return super.useItemOn(stack, state, level, pos, player, hand, hitResult);
        if (level.isClientSide) return ItemInteractionResult.SUCCESS;

        if (level.getBlockEntity(pos) instanceof MissileMotorBlockEntity motor) {
            Component name = stack.getHoverName();
            double added = powderCharge ? 4.0 : 2.0;
            double limit = powderCharge ? 32.0 : 16.0;
            if (motor.getBurnTime() < limit) {
                double total = motor.addBurnTime(added);
                stack.shrink(1);
                player.displayClientMessage(Component.translatable("message.more_missiles.motor.fuel_added",
                        name, String.format(Locale.ROOT, "%.1f", total)), true);
            }
        }
        return ItemInteractionResult.SUCCESS;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MissileMotorBlockEntity(pos, state);
    }

    /** The motor's half of the lift, see {@link MissileGuidanceFins#sable$getCenterLiftScalar()}. */
    @Override
    public float sable$getCenterLiftScalar() {
        return 1.0f;
    }

    @Override
    public float sable$getCenterLiftMaxWeightFraction() {
        return 0.5f;
    }
}
