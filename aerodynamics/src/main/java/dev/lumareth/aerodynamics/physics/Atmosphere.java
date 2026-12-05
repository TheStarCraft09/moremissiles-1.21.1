package dev.lumareth.aerodynamics.physics;

import dev.lumareth.aerodynamics.AeroServerConfig;
import net.minecraft.world.level.Level;

/**
 * Air density model. Density falls off exponentially with altitude above sea level and never reaches zero,
 * so there is no hard flight ceiling; planes just need more speed the higher they fly.
 * <p>
 * Sable's own pressure curve is not used because it drops to zero at the top of the build limit.
 */
public final class Atmosphere {
    /** Density ratio cap below sea level, matching Sable's maximum pressure. */
    private static final double MAX_DENSITY_RATIO = 1.5;

    private Atmosphere() {
    }

    /**
     * @return air density at the given world height, in Sable mass units per cubic block
     */
    public static double density(Level level, double y) {
        double ratio = Math.exp(-(y - level.getSeaLevel()) / AeroServerConfig.atmosphereScaleHeight());
        return AeroServerConfig.seaLevelAirDensity() * Math.min(ratio, MAX_DENSITY_RATIO);
    }
}
