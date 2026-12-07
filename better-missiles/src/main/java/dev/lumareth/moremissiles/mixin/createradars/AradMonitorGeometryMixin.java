package dev.lumareth.moremissiles.mixin.createradars;

import com.happysg.radar.block.monitor.AradMonitorGeometry;
import com.happysg.radar.block.monitor.MonitorBlockEntity;
import com.happysg.radar.block.monitor.MonitorProjection;
import dev.lumareth.moremissiles.block.monitor.MonitorOrientation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Maps a click on a vertical monitor's screen to display coordinates, the way Create Radars does for upright ones.
 * All screen clicks (selecting contacts, ARAD designation) go through this method.
 */
@Mixin(value = AradMonitorGeometry.class, remap = false)
public abstract class AradMonitorGeometryMixin {
    // Create Radars draws a single-block screen at 90 % size
    @Unique
    private static final double more_missiles$SINGLE_SCREEN_SCALE = 0.9D;

    @Inject(method = "hitPoint", at = @At("HEAD"), cancellable = true)
    private static void more_missiles$verticalHitPoint(Level level, MonitorBlockEntity monitor, BlockHitResult hit,
                                                       CallbackInfoReturnable<MonitorProjection.DisplayPoint> cir) {
        BlockState state = monitor.getBlockState();
        if (!MonitorOrientation.isVertical(state)) {
            return;
        }
        if (hit.getDirection() != MonitorOrientation.normal(state) || !hit.getBlockPos().equals(monitor.getControllerPos())) {
            cir.setReturnValue(null);
            return;
        }
        Vec3 delta = hit.getLocation().subtract(Vec3.atCenterOf(monitor.getControllerPos()));
        float x = (float) (delta.dot(MonitorOrientation.screenRight(state)) / more_missiles$SINGLE_SCREEN_SCALE);
        float z = (float) (-delta.dot(MonitorOrientation.step(MonitorOrientation.screenUp(state))) / more_missiles$SINGLE_SCREEN_SCALE);
        cir.setReturnValue(new MonitorProjection.DisplayPoint(x, z));
    }
}
