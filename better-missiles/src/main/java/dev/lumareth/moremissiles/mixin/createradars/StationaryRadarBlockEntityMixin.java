package dev.lumareth.moremissiles.mixin.createradars;

import com.happysg.radar.block.radar.behavior.RadarScanningBlockBehavior;
import com.happysg.radar.block.radar.plane.StationaryRadarBlockEntity;
import dev.lumareth.moremissiles.ModServerConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Replaces the plane radar's range with ours. Create Radars caps its own setting at 1000 blocks.
 */
@Mixin(value = StationaryRadarBlockEntity.class, remap = false)
public abstract class StationaryRadarBlockEntityMixin {
    @Shadow
    private RadarScanningBlockBehavior scanningBehavior;

    // Applied every tick: the scanner also restores its old range from saved data when loaded
    @Inject(method = "tick", at = @At("TAIL"))
    private void more_missiles$applyRange(CallbackInfo ci) {
        int range = ModServerConfig.planeRadarRange();
        if (range > 0 && scanningBehavior != null) {
            scanningBehavior.setRange(range);
        }
    }

    @Inject(method = "getRange", at = @At("HEAD"), cancellable = true)
    private void more_missiles$getRange(CallbackInfoReturnable<Float> cir) {
        int range = ModServerConfig.planeRadarRange();
        if (range > 0) {
            cir.setReturnValue((float) range);
        }
    }
}
