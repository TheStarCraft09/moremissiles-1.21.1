package dev.lumareth.moremissiles;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Per-world server settings. Values are only available while a world is loaded, so use the accessors.
 */
public class ModServerConfig {
    private static final int DEFAULT_HUNTER_SEEKER_RANGE = 2000;

    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    private static final ModConfigSpec.IntValue HUNTER_SEEKER_RANGE = BUILDER
            .comment("How far the Hunter Spear's own seeker can track and acquire targets, in blocks")
            .defineInRange("hunterSeekerRange", DEFAULT_HUNTER_SEEKER_RANGE, 16, 10000);

    private static final ModConfigSpec.IntValue PLANE_RADAR_RANGE = BUILDER
            .comment("Range of Create: Radars' plane radar in blocks, replacing its own (capped) setting. 0 keeps Create: Radars' value")
            .defineInRange("planeRadarRange", 2000, 0, 10000);

    private static final ModConfigSpec.DoubleValue IMPACT_DETONATION_CHANCE = BUILDER
            .comment("Chance that an armed Missile with the Impact fuze detonates on a hit. 0 never, 1 always. CBC's own impact fuze uses 0.67")
            .defineInRange("impactDetonationChance", 0.67, 0.0, 1.0);

    private static final ModConfigSpec.DoubleValue MIN_IMPACT_DECELERATION = BUILDER
            .comment("How much speed in blocks per second a Missile must lose in one physics step for a hit to count as an impact. Filters out resting contact and gentle touches")
            .defineInRange("minImpactDeceleration", 2.0, 0.0, 1000.0);

    private static final ModConfigSpec.DoubleValue HARDPOINT_LAUNCH_SPEED = BUILDER
            .comment("How fast in meters per second a hardpoint pushes a missile along its nose when it launches it")
            .defineInRange("hardpointLaunchSpeed", 50.0, 0.0, 300.0);

    public static final ModConfigSpec SPEC = BUILDER.build();

    public static double hardpointLaunchSpeed() {
        return SPEC.isLoaded() ? HARDPOINT_LAUNCH_SPEED.get() : 50.0;
    }

    public static double impactDetonationChance() {
        return SPEC.isLoaded() ? IMPACT_DETONATION_CHANCE.get() : 0.67;
    }

    public static double minImpactDeceleration() {
        return SPEC.isLoaded() ? MIN_IMPACT_DECELERATION.get() : 2.0;
    }

    public static int hunterSeekerRange() {
        return SPEC.isLoaded() ? HUNTER_SEEKER_RANGE.get() : DEFAULT_HUNTER_SEEKER_RANGE;
    }

    /**
     * @return the plane radar range to use, or 0 to keep Create: Radars' own value
     */
    public static int planeRadarRange() {
        return SPEC.isLoaded() ? PLANE_RADAR_RANGE.get() : 0;
    }
}
