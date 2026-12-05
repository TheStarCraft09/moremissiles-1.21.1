package dev.lumareth.aerodynamics;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Per-world server settings. Values are only available while a world is loaded, so use the accessors.
 * <p>
 * Only world-level tuning lives here. Airfoil coefficients are deliberately not configurable.
 */
public class AeroServerConfig {
    private static final double DEFAULT_SEA_LEVEL_AIR_DENSITY = 0.15;
    private static final double DEFAULT_ATMOSPHERE_SCALE_HEIGHT = 2500.0;

    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    private static final ModConfigSpec.DoubleValue SEA_LEVEL_AIR_DENSITY = BUILDER
            .comment("Air density at sea level, in Sable mass units (1 = one normal block) per cubic block.",
                    "Lift and drag scale linearly with this.")
            .defineInRange("seaLevelAirDensity", DEFAULT_SEA_LEVEL_AIR_DENSITY, 0.001, 10.0);

    private static final ModConfigSpec.DoubleValue ATMOSPHERE_SCALE_HEIGHT = BUILDER
            .comment("Height in blocks over which air density drops to ~37% (1/e). Lower = thinner air at altitude.")
            .defineInRange("atmosphereScaleHeight", DEFAULT_ATMOSPHERE_SCALE_HEIGHT, 100.0, 100000.0);

    private static final ModConfigSpec.BooleanValue DEBUG_AIRFOILS = BUILDER
            .comment("Logs airspeed, angle of attack and total wing lift vs. weight of every flying sub-level once per second")
            .define("debugAirfoils", false);

    public static final ModConfigSpec SPEC = BUILDER.build();

    public static double seaLevelAirDensity() {
        return SPEC.isLoaded() ? SEA_LEVEL_AIR_DENSITY.get() : DEFAULT_SEA_LEVEL_AIR_DENSITY;
    }

    public static double atmosphereScaleHeight() {
        return SPEC.isLoaded() ? ATMOSPHERE_SCALE_HEIGHT.get() : DEFAULT_ATMOSPHERE_SCALE_HEIGHT;
    }

    public static boolean debugAirfoils() {
        return SPEC.isLoaded() && DEBUG_AIRFOILS.get();
    }
}
