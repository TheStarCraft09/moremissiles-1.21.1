package dev.lumareth.moremissiles.mixin.createradars;

import com.happysg.radar.block.monitor.MonitorBlock;
import com.happysg.radar.block.monitor.MonitorBlockEntity;
import dev.lumareth.moremissiles.block.monitor.MonitorOrientation;
import dev.lumareth.moremissiles.block.monitor.MonitorVertical;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Lets Create Radars monitors lie flat (screen facing up or down). Sneak while placing: looking down gives a floor
 * screen, looking up a ceiling screen. Normal placement is unchanged. See {@link MonitorOrientation}.
 */
@Mixin(value = MonitorBlock.class, remap = false)
public abstract class MonitorBlockMixin {
    // Same strip as Create Radars uses for a single monitor: the bottom 3 px of the screen open the GUI
    @Unique
    private static final float more_missiles$GUI_STRIP = 3.0F / 16.0F;

    @Inject(method = "createBlockStateDefinition", at = @At("TAIL"))
    private void more_missiles$addVertical(StateDefinition.Builder<Block, BlockState> builder, CallbackInfo ci) {
        builder.add(MonitorOrientation.VERTICAL);
    }

    @Inject(method = "getStateForPlacement", at = @At("RETURN"), cancellable = true)
    private void more_missiles$placeVertical(BlockPlaceContext context, CallbackInfoReturnable<BlockState> cir) {
        BlockState state = cir.getReturnValue();
        Player player = context.getPlayer();
        if (state == null || player == null || !player.isShiftKeyDown()) {
            return;
        }
        // The horizontal FACING Create Radars already set points toward the player, as vertical monitors expect
        Direction look = context.getNearestLookingDirection();
        if (look == Direction.DOWN) {
            cir.setReturnValue(state.setValue(MonitorOrientation.VERTICAL, MonitorVertical.UP));
        } else if (look == Direction.UP) {
            cir.setReturnValue(state.setValue(MonitorOrientation.VERTICAL, MonitorVertical.DOWN));
        }
    }

    @Inject(method = "isGuiHotspot", at = @At("HEAD"), cancellable = true)
    private static void more_missiles$verticalGuiHotspot(MonitorBlockEntity anyPiece, BlockHitResult hit,
                                                         CallbackInfoReturnable<Boolean> cir) {
        if (anyPiece == null || !MonitorOrientation.isVertical(anyPiece.getBlockState())) {
            return;
        }
        BlockState state = anyPiece.getBlockState();
        if (hit.getDirection() != MonitorOrientation.normal(state) || !hit.getBlockPos().equals(anyPiece.getBlockPos())) {
            cir.setReturnValue(false);
            return;
        }
        // Height on the screen, 0 at its bottom edge and 1 at its top edge
        Vec3 delta = hit.getLocation().subtract(Vec3.atCenterOf(anyPiece.getBlockPos()));
        double height = delta.dot(MonitorOrientation.step(MonitorOrientation.screenUp(state))) + 0.5D;
        cir.setReturnValue(height <= more_missiles$GUI_STRIP);
    }
}
