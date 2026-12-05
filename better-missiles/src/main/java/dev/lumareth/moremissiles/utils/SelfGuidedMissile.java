package dev.lumareth.moremissiles.utils;

import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * A missile with its own seeker. Lets {@link MissileWarningRegistry} ask what it is homing on without referencing the
 * missile class itself, which is WariumCE-only.
 */
public interface SelfGuidedMissile {
    /**
     * @return the aircraft (Sable sub-level) the seeker is homing on, or null if none
     */
    @Nullable
    UUID getGuidedTarget();

    default Entity asEntity() {
        return (Entity) this;
    }
}
