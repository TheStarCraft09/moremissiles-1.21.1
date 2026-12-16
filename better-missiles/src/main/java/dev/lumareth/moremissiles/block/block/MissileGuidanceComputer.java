package dev.lumareth.moremissiles.block.block;

import com.mojang.serialization.MapCodec;
import dev.ryanhcode.sable.api.SubLevelAssemblyHelper;
import dev.ryanhcode.sable.companion.math.BoundingBox3i;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.BlockHitResult;

import java.util.ArrayList;
import java.util.List;

/**
 * Middle of the Missile. Shift-right-click with an empty hand checks the chain
 * (seeker, warhead, [fins], this, motor) and assembles it into a Sable sublevel.
 */
public class MissileGuidanceComputer extends MissilePartBlock {
    public static final MapCodec<MissileGuidanceComputer> CODEC = simpleCodec(MissileGuidanceComputer::new);

    public MissileGuidanceComputer(Properties props) {
        super(props);
    }

    @Override
    protected MapCodec<MissileGuidanceComputer> codec() {
        return CODEC;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!player.isShiftKeyDown() || !player.getMainHandItem().isEmpty()) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel serverLevel) {
            tryAssemble(serverLevel, pos, state, player);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /**
     * Walk the chain from this block, report the first problem to the player, or assemble.
     * <ul>
     *   <li>behind ({@code FACING.getOpposite()}): {@link MissileMotorBlock}</li>
     *   <li>in front ({@code FACING}): optional {@link MissileGuidanceFins}, then {@link MissileWarhead}, then a {@link MissileSeekerBlock}</li>
     * </ul>
     * Use {@link MissilePartBlock#isPart} for each position, then
     * {@code SubLevelAssemblyHelper.assembleBlocks(level, pos, positions, bounds)}.
     */
    private void tryAssemble(ServerLevel level, BlockPos pos, BlockState state, Player player) {
        Direction facing = state.getValue(FACING);
        List<BlockPos> coords = new ArrayList<>();
        coords.add(pos);
        BlockPos motorPos = pos.relative(facing.getOpposite());
        if (MissilePartBlock.isPart(level.getBlockState(motorPos), MissileMotorBlock.class, facing)) {
            coords.add(motorPos);
        } else {
            player.displayClientMessage(Component.translatable("message.more_missiles.invalid_part.motor"), true);
            return;
        }
        BlockPos cursor = pos.relative(facing);
// Optional: skip over the fins
        if (MissilePartBlock.isPart(level.getBlockState(cursor), MissileGuidanceFins.class, facing)) {
            coords.add(cursor);
            cursor = cursor.relative(facing);
        }
// Always required
        if (!MissilePartBlock.isPart(level.getBlockState(cursor), MissileWarhead.class, facing)) {
            player.displayClientMessage(Component.translatable("message.more_missiles.invalid_part.warhead"), true);
            return;
        }
        coords.add(cursor);
        cursor = cursor.relative(facing);
        if (!MissilePartBlock.isPart(level.getBlockState(cursor), MissileSeekerBlock.class, facing)) {
            player.displayClientMessage(Component.translatable("message.more_missiles.invalid_part.seeker"), true);
            return;
        }
        coords.add(cursor);
        BoundingBox box = BoundingBox.encapsulatingPositions(coords).orElseThrow();
        BoundingBox3i bounds = new BoundingBox3i(box);
        bounds.set(bounds.minX - 1, bounds.minY - 1, bounds.minZ - 1,
                bounds.maxX + 1, bounds.maxY + 1, bounds.maxZ + 1);
        ServerSubLevel subLevel = SubLevelAssemblyHelper.assembleBlocks(level, pos, coords, bounds);
        if (subLevel.getMassTracker().isInvalid()) {
            player.displayClientMessage(
                    Component.translatable("message.more_missiles.assembly.failed"), true);
            return;
        }
        player.displayClientMessage(
                Component.translatable("message.more_missiles.assembly.success", coords.size()), true);
    }
}
