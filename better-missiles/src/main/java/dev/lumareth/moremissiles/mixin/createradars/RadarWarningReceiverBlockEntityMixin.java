package dev.lumareth.moremissiles.mixin.createradars;

import com.happysg.radar.block.arad.aradnetworks.RadarContactRegistry;
import com.happysg.radar.block.arad.rwr.RadarWarningReceiverBlockEntity;
import com.happysg.radar.registry.ModSounds;
import dev.lumareth.moremissiles.utils.MissileWarningRegistry;
import dev.ryanhcode.sable.companion.SableCompanion;
import dev.ryanhcode.sable.companion.SubLevelAccess;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.UUID;

/**
 * Warns on the RWR while a guided Missile is inbound on its aircraft.
 * <p>
 * Create Radars (5.x) has its own "engaged" warning (looping sound + pulsing redstone), so an inbound Missile marks
 * the aircraft as engaged. That warning only runs while a hostile radar is in range though, so an active-radar
 * Missile homing without any radar contact falls back to playing the engaged sound ourselves.
 */
@Mixin(value = RadarWarningReceiverBlockEntity.class, remap = false)
public abstract class RadarWarningReceiverBlockEntityMixin {
    // Refreshed every tick while inbound, so the engaged mark drops shortly after the Missile is gone
    @Unique
    private static final int more_missiles$ENGAGED_MARK_TICKS = 5;
    // Length of Create Radars' engaged sound (~1.33 s), so repeats don't overlap
    @Unique
    private static final int more_missiles$FALLBACK_SOUND_PERIOD = 27;

    @Shadow
    private boolean engagedSoundActive;

    @Unique
    private int more_missiles$fallbackSoundTicks = 0;

    @Inject(method = "tick", at = @At("HEAD"))
    private void more_missiles$markEngagedOnInboundMissile(CallbackInfo ci) {
        BlockEntity self = (BlockEntity) (Object) this;
        if (!(self.getLevel() instanceof ServerLevel serverLevel)) {
            return;
        }
        SubLevelAccess ship = more_missiles$inboundShip(serverLevel, self);
        if (ship != null) {
            RadarContactRegistry.markEngaged(serverLevel, ship.getUniqueId(), more_missiles$ENGAGED_MARK_TICKS);
        }
    }

    // RETURN, not TAIL: tick() returns early once it has started the engaged or lock sound
    @Inject(method = "tick", at = @At("RETURN"))
    private void more_missiles$fallbackWarning(CallbackInfo ci) {
        BlockEntity self = (BlockEntity) (Object) this;
        if (!(self.getLevel() instanceof ServerLevel serverLevel)) {
            return;
        }
        SubLevelAccess ship = more_missiles$inboundShip(serverLevel, self);
        if (ship == null || engagedSoundActive) {
            // Not inbound, or Create Radars is already sounding the engaged warning
            more_missiles$fallbackSoundTicks = 0;
            return;
        }
        if (more_missiles$fallbackSoundTicks > 0) {
            more_missiles$fallbackSoundTicks--;
            return;
        }
        Vec3 worldPos = ship.logicalPose().transformPosition(Vec3.atCenterOf(self.getBlockPos()));
        serverLevel.playSound(null, worldPos.x, worldPos.y, worldPos.z, ModSounds.RWR_ENGAGED.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
        more_missiles$fallbackSoundTicks = more_missiles$FALLBACK_SOUND_PERIOD;
    }

    @Unique
    @Nullable
    private static SubLevelAccess more_missiles$inboundShip(ServerLevel level, BlockEntity self) {
        SubLevelAccess ship = SableCompanion.INSTANCE.getContaining(level, self.getBlockPos());
        if (ship == null) {
            return null;
        }
        UUID shipId = ship.getUniqueId();
        return MissileWarningRegistry.isInbound(level, shipId) ? ship : null;
    }
}
