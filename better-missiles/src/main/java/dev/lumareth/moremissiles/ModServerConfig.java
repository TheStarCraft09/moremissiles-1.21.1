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

    public static final ModConfigSpec SPEC = BUILDER.build();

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
