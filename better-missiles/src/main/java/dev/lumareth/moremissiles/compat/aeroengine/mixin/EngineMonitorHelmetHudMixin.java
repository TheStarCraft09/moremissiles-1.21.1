package dev.lumareth.moremissiles.compat.aeroengine.mixin;

import com.cxw.aeroengineering.content.blockentity.AirborneRadarBlockEntity;
import com.cxw.aeroengineering.content.client.EngineMonitorHelmetHud;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import dev.lumareth.moremissiles.block.entity.RadarControlNodeBlockEntity;
import dev.lumareth.moremissiles.network.RcnContactsCache;
import dev.lumareth.moremissiles.network.RcnContactsPayload;
import dev.ryanhcode.sable.Sable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;

/**
 * Shows a bound Radar Control Node's contacts on the AeroEngine pilot helmet HUD, alongside those of AeroEngine's own
 * airborne radars. The node's locked target shows as a confirmed lock. Contacts come from {@link RcnContactsCache},
 * filled by the server (Create Radars keeps its tracks on the server only).
 * <p>
 * Hooks the helmet's per-target loop right after the airborne radar's contacts are collected (the combustor check
 * that follows), and adds the node's contacts to the same list. The check itself is left unchanged.
 */
@Pseudo
@Mixin(value = EngineMonitorHelmetHud.class, remap = false)
public abstract class EngineMonitorHelmetHudMixin {
    @WrapOperation(
            method = "createSnapshot",
            // ordinal 0: the instanceof; the pattern variable's checkcast right after it matches the same class
            at = @At(value = "CONSTANT",
                    args = "classValue=com/cxw/aeroengineering/content/blockentity/EngineCombustorBlockEntity",
                    ordinal = 0),
            require = 1
    )
    private static boolean more_missiles$addRadarControlNodeContacts(
            Object blockEntity, Operation<Boolean> original,
            @Local(argsOnly = true) Level level,
            @Local(name = "target") BlockPos target,
            @Local(name = "radarContacts") List<AirborneRadarBlockEntity.RadarContact> radarContacts,
            @Local(name = "fallbackNavigationPosition") LocalRef<Vec3> fallbackNavigationPosition) {
        if (blockEntity instanceof RadarControlNodeBlockEntity) {
            Vec3 nodePosition = Sable.HELPER.projectOutOfSubLevel(level, Vec3.atCenterOf(target));
            // Without a navigation table, the HUD places blips relative to a radar's position, as for AeroEngine's radar
            if (fallbackNavigationPosition.get() == null) {
                fallbackNavigationPosition.set(nodePosition);
            }
            for (RcnContactsPayload.Contact contact : RcnContactsCache.get(target, level.getGameTime())) {
                Vec3 position = contact.position();
                radarContacts.add(new AirborneRadarBlockEntity.RadarContact(
                        contact.ship(), position, position.distanceTo(nodePosition), "",
                        contact.locked() ? AirborneRadarBlockEntity.RadarLockState.CONFIRMED : AirborneRadarBlockEntity.RadarLockState.NONE));
            }
        }
        return original.call(blockEntity);
    }
}
