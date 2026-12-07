package dev.lumareth.moremissiles.mixin.createradars;

import com.happysg.radar.block.monitor.MonitorBlockEntity;
import com.happysg.radar.block.monitor.MonitorRenderer;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.lumareth.moremissiles.block.monitor.MonitorOrientation;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Draws the radar picture on a vertical monitor's top or bottom face. Create Radars draws the screen in a local frame
 * where x is the screen's right, y points out of the screen and z points down the screen; for vertical monitors that
 * frame is built from {@link MonitorOrientation} instead of from the horizontal facing.
 */
@Mixin(value = MonitorRenderer.class, remap = false)
public abstract class MonitorRendererMixin {
    @WrapOperation(
            method = "renderSafe(Lcom/happysg/radar/block/monitor/MonitorBlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
            at = @At(value = "INVOKE",
                    target = "Lcom/happysg/radar/block/monitor/MonitorRenderer;setupMonitorTransform(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/core/Direction;)V"),
            require = 2
    )
    private void more_missiles$verticalTransform(MonitorRenderer renderer, PoseStack ms, Direction facing, Operation<Void> original,
                                                 @Local(argsOnly = true) MonitorBlockEntity monitor) {
        BlockState state = monitor.getBlockState();
        if (!MonitorOrientation.isVertical(state)) {
            original.call(renderer, ms, facing);
            return;
        }
        Vec3 right = MonitorOrientation.screenRight(state);
        Vec3 out = MonitorOrientation.step(MonitorOrientation.normal(state));
        Vec3 down = MonitorOrientation.step(MonitorOrientation.screenUp(state)).reverse();
        // Columns are where local x, y and z end up; right = up x normal, so this is always a proper rotation
        Matrix3f basis = new Matrix3f(
                (float) right.x, (float) right.y, (float) right.z,
                (float) out.x, (float) out.y, (float) out.z,
                (float) down.x, (float) down.y, (float) down.z);
        ms.translate(0.5D, 0.5D, 0.5D);
        ms.mulPose(new Quaternionf().setFromNormalized(basis));
        ms.translate(-0.5D, -0.5D, -0.5D);
    }
}
