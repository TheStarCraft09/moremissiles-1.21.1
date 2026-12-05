package dev.lumareth.aerodynamics.physics;

/**
 * Aerodynamic coefficients of an airfoil section. Lift and drag forces are built from these as
 * {@code F = q * S * C}, with dynamic pressure {@code q = 0.5 * rho * V^2}, so both grow with the square of airspeed.
 * <p>
 * The coefficient curves have two regimes:
 * <ul>
 *     <li>attached flow between the stall angles: linear lift curve plus induced drag ({@code C_D0 + k * C_L^2})</li>
 *     <li>separated flow past the stall angles: flat-plate behaviour ({@code C_L = C_Dmax sin a cos a}, {@code C_D = C_Dmax sin^2 a})</li>
 * </ul>
 * The two are blended over {@code stallBlend} radians, so lift drops sharply but continuously when the wing stalls.
 * This also covers the full -180..180 degree range, e.g. a plane sliding backwards.
 *
 * @param zeroAngleLift   lift coefficient at 0 angle of attack (camber; 0 for symmetric airfoils)
 * @param liftSlope       lift curve slope in 1/rad
 * @param positiveStall   stall angle of attack in rad (positive)
 * @param negativeStall   stall angle of attack in rad (negative)
 * @param stallBlend      width of the attached-to-separated transition in rad
 * @param zeroLiftDrag    parasitic drag coefficient C_D0
 * @param inducedDrag     induced drag factor k
 * @param flatPlateDrag   drag coefficient of the section broadside to the flow (C_Dmax)
 */
public record AirfoilProfile(
        double zeroAngleLift,
        double liftSlope,
        double positiveStall,
        double negativeStall,
        double stallBlend,
        double zeroLiftDrag,
        double inducedDrag,
        double flatPlateDrag
) {
    /**
     * Cambered wing section: lifts at 0 AoA, stalls at +15 / -12 degrees.
     */
    public static final AirfoilProfile ASYMMETRIC = new AirfoilProfile(
            0.25, 4.5, Math.toRadians(15), Math.toRadians(-12), Math.toRadians(8), 0.025, 0.08, 1.8);

    public double liftCoefficient(double alpha) {
        double attached = attachedLift(alpha);
        double separated = flatPlateDrag * Math.sin(alpha) * Math.cos(alpha);
        return lerp(attached, separated, separation(alpha));
    }

    public double dragCoefficient(double alpha) {
        double attachedLift = attachedLift(alpha);
        double attached = zeroLiftDrag + inducedDrag * attachedLift * attachedLift;
        double sin = Math.sin(alpha);
        double separated = zeroLiftDrag + flatPlateDrag * sin * sin;
        return lerp(attached, separated, separation(alpha));
    }

    private double attachedLift(double alpha) {
        return zeroAngleLift + liftSlope * alpha;
    }

    /**
     * @return 0 while the flow is attached, rising smoothly to 1 once fully stalled
     */
    public double separation(double alpha) {
        double beyond;
        if (alpha > positiveStall) {
            beyond = alpha - positiveStall;
        } else if (alpha < negativeStall) {
            beyond = negativeStall - alpha;
        } else {
            return 0.0;
        }
        double t = Math.min(beyond / stallBlend, 1.0);
        return t * t * (3.0 - 2.0 * t);
    }

    private static double lerp(double a, double b, double t) {
        return a + (b - a) * t;
    }
}
