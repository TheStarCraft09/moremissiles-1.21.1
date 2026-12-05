package dev.lumareth.moremissiles.compat.aeroengine.mixin;

import com.cxw.aeroengineering.content.blockentity.EngineFanBlockEntity;
import com.cxw.aeroengineering.content.engine.EngineStructure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * AeroEngine: the afterburner thrust bonus no longer needs a complete engine casing.
 * <p>
 * Only the {@code casingComplete()} check inside {@code isAfterburnerEngaged} is neutralized. The afterburning
 * engine-type check, the nozzle-ring requirement and the afterburner signal stay as AeroEngine has them, and so does
 * everything else that reads the casing (base thrust, the complete-nozzle bonus, exhaust particles, tooltips).
 * Only applied when AeroEngine is installed, see {@link AeroEngineMixinPlugin}.
 */
@Pseudo
@Mixin(value = EngineFanBlockEntity.class, remap = false)
public abstract class EngineFanBlockEntityMixin {
    // require = 1: if AeroEngine renames the method or drops the call, fail loudly instead of silently doing nothing
    @Redirect(
            method = "isAfterburnerEngaged",
            at = @At(value = "INVOKE",
                    target = "Lcom/cxw/aeroengineering/content/engine/EngineStructure$Result;casingComplete()Z"),
            require = 1,
            remap = false
    )
    private boolean more_missiles$afterburnerIgnoresCasing(EngineStructure.Result result) {
        return true;
    }
}
