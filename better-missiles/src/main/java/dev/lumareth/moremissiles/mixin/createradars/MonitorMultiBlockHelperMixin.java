package dev.lumareth.moremissiles.mixin.createradars;

import com.happysg.radar.block.monitor.MonitorMultiBlockHelper;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.lumareth.moremissiles.block.monitor.MonitorOrientation;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Vertical monitors are always single blocks: they never form a multiblock screen and are never pulled into one.
 * Everything else (including restoring a monitor after a Sable move) is left as Create Radars does it.
 */
@Mixin(value = MonitorMultiBlockHelper.class, remap = false)
public abstract class MonitorMultiBlockHelperMixin {
    // A placed vertical monitor behaves like a lone upright monitor with no neighbours to merge with
    @Inject(method = "onPlace", at = @At("HEAD"), cancellable = true)
    private static void more_missiles$noMultiblockWhenVertical(BlockState state, Level level, BlockPos pos, BlockState oldState,
                                                               boolean isMoving, CallbackInfo ci) {
        if (MonitorOrientation.isVertical(state)) {
            ci.cancel();
        }
    }

    @Inject(method = "getSize", at = @At("HEAD"), cancellable = true)
    private static void more_missiles$verticalSizeIsOne(Level level, BlockPos pos, CallbackInfoReturnable<Integer> cir) {
        if (MonitorOrientation.isVertical(level.getBlockState(pos))) {
            cir.setReturnValue(1);
        }
    }

    // The neighbour scans (merge on place, size check) don't see vertical monitors
    @WrapOperation(
            method = {"onPlace", "lambda$getSize$0"},
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/level/block/state/BlockState;is(Lnet/minecraft/world/level/block/Block;)Z"),
            require = 2
    )
    private static boolean more_missiles$hideVerticalNeighbours(BlockState state, Block block, Operation<Boolean> original) {
        return original.call(state, block) && !MonitorOrientation.isVertical(state);
    }

    // Create Radars 5.1+ re-forms the remaining monitors after one is removed; 5.0 (no canReformSquare) just splits
    // the screen into single monitors, so this one is optional
    @WrapOperation(
            method = "canReformSquare",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/level/block/state/BlockState;is(Lnet/minecraft/world/level/block/Block;)Z"),
            require = 0
    )
    private static boolean more_missiles$hideVerticalFromReform(BlockState state, Block block, Operation<Boolean> original) {
        return original.call(state, block) && !MonitorOrientation.isVertical(state);
    }
}
