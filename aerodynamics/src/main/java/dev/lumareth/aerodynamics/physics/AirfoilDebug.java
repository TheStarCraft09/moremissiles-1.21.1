package dev.lumareth.aerodynamics.physics;

import dev.lumareth.aerodynamics.AeroServerConfig;
import dev.lumareth.aerodynamics.Aerodynamics;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import net.minecraft.core.BlockPos;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Per-sub-level lift statistics, logged once per second while {@link AeroServerConfig#debugAirfoils()} is on.
 */
public final class AirfoilDebug {
    private static final double GRAVITY = 11.0;
    private static final Map<ServerSubLevel, Stats> STATS = new ConcurrentHashMap<>();

    private AirfoilDebug() {
    }

    /**
     * @param liftForce lift in force units (impulse / time step), positive along the plane's local up axis
     * @param sideways  whether the airflow over this airfoil is mostly spanwise, i.e. it was likely placed facing the wrong way
     */
    public static void record(ServerSubLevel subLevel, BlockPos pos, double speed, double alpha, double liftForce, boolean sideways) {
        if (!AeroServerConfig.debugAirfoils()) {
            return;
        }
        Stats stats = STATS.computeIfAbsent(subLevel, s -> new Stats());
        long gameTime = subLevel.getLevel().getGameTime();
        if (gameTime != stats.lastSampleTime) {
            // New game tick: flush once per second, otherwise start a fresh sample
            if (gameTime - stats.lastLogTime >= 20 && stats.airfoils > 0) {
                double mass = subLevel.getMassTracker().getMass();
                Aerodynamics.LOGGER.info("[airfoil debug] sub-level {}: speed {} m/s, {} airfoils ({} with sideways flow), avg AoA {} deg (forward-facing airfoils only), lift {} vs weight {} ({}%)",
                        subLevel.getUniqueId(),
                        fmt(stats.speed), stats.airfoils, stats.sideways, stats.airfoils > stats.sideways ? fmt(Math.toDegrees(stats.alphaSum / (stats.airfoils - stats.sideways))) : "-",
                        fmt(stats.lift), fmt(mass * GRAVITY), fmt(100.0 * stats.lift / (mass * GRAVITY)));
                stats.lastLogTime = gameTime;
            }
            stats.reset(gameTime);
        }
        if (stats.sampling && pos.equals(stats.firstPos)) {
            // Seeing the first airfoil again means Sable started its next physics sub-step of this tick
            stats.sampling = false;
        }
        if (stats.sampling) {
            if (stats.firstPos == null) {
                stats.firstPos = pos.immutable();
            }
            stats.speed = Math.max(stats.speed, speed);
            stats.airfoils++;
            stats.lift += liftForce;
            if (sideways) {
                stats.sideways++;
            } else {
                stats.alphaSum += alpha;
            }
        }
    }

    private static String fmt(double value) {
        return String.format("%.1f", value);
    }

    private static final class Stats {
        long lastSampleTime = Long.MIN_VALUE;
        long lastLogTime = Long.MIN_VALUE / 2;
        /** Only the first physics sub-step of each game tick is sampled, so sub-stepping doesn't multiply the totals. */
        boolean sampling;
        BlockPos firstPos;
        int airfoils;
        int sideways;
        double speed;
        double alphaSum;
        double lift;

        void reset(long gameTime) {
            lastSampleTime = gameTime;
            sampling = true;
            firstPos = null;
            airfoils = 0;
            sideways = 0;
            speed = 0;
            alphaSum = 0;
            lift = 0;
        }
    }
}
