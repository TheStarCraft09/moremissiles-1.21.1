package dev.lumareth.aerodynamics.gametest;

import dev.lumareth.aerodynamics.Aerodynamics;
import dev.lumareth.aerodynamics.content.airfoil.AirfoilBlock;
import dev.lumareth.aerodynamics.registry.AeroBlocks;
import dev.ryanhcode.sable.api.physics.handle.RigidBodyHandle;
import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.neoforge.gametest.SableTestHelper;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.system.SubLevelPhysicsSystem;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.joml.Vector3d;

/**
 * Flies single-block sub-levels and measures what the physics actually does with them.
 * Run with {@code ./gradlew :aerodynamics:runGameTestServer}.
 */
@GameTestHolder(Aerodynamics.MOD_ID)
@PrefixGameTestTemplate(false)
public final class AirfoilGameTests {
    /** Empty arena (copy of Sable's physicstest.gravity structure). */
    private static final String ARENA = "airfoil_arena";
    private static final double LAUNCH_SPEED = 30.0;
    private static final int MEASURE_TICKS = 4;

    private AirfoilGameTests() {
    }

    /**
     * A glass block launched forward must fall like a stone: reference for the airfoil test.
     */
    @GameTest(template = ARENA, timeoutTicks = 60)
    public static void glassFallsWithoutLift(GameTestHelper helper) {
        launchAndMeasure(helper, Blocks.GLASS.defaultBlockState(), "glass");
    }

    /**
     * An airfoil launched along its chord must be pushed up by its lift.
     */
    @GameTest(template = ARENA, timeoutTicks = 60)
    public static void airfoilLiftsWhenFlyingForward(GameTestHelper helper) {
        BlockState wing = AeroBlocks.ASYMMETRIC_AIRFOIL.get().defaultBlockState().setValue(AirfoilBlock.FACING, Direction.NORTH);
        launchAndMeasure(helper, wing, "airfoil");
    }

    private static void launchAndMeasure(GameTestHelper helper, BlockState state, String label) {
        ServerSubLevelContainer container = SubLevelContainer.getContainer(helper.getLevel());
        if (container == null || container.physicsSystem() == null) {
            throw new IllegalStateException("Sable physics not available");
        }
        SubLevelPhysicsSystem physics = container.physicsSystem();
        // Spawn high up so nothing is hit during the measurement
        Vector3d spawn = SableTestHelper.absolutePosition(helper, new Vector3d(2.5, 40.0, 2.5));
        ServerSubLevel subLevel = SableTestHelper.spawnSingleBlockSubLevel(container, spawn, state);

        double[] startVy = new double[1];
        helper.startSequence()
                .thenExecuteAfter(2, () -> {
                    RigidBodyHandle handle = physics.getPhysicsHandle(subLevel);
                    double mass = subLevel.getMassTracker().getMass();
                    // Cancel whatever it picked up so far, then launch north (the airfoil's leading edge)
                    Vector3d velocity = handle.getLinearVelocity(new Vector3d());
                    Vector3d impulse = new Vector3d(0, 0, -LAUNCH_SPEED).sub(velocity).mul(mass);
                    handle.applyLinearImpulse(impulse);
                    startVy[0] = 0.0;
                })
                .thenExecuteAfter(MEASURE_TICKS, () -> {
                    RigidBodyHandle handle = physics.getPhysicsHandle(subLevel);
                    Vector3d velocity = handle.getLinearVelocity(new Vector3d());
                    double seconds = MEASURE_TICKS / 20.0;
                    double verticalAcceleration = (velocity.y - startVy[0]) / seconds;
                    Aerodynamics.LOGGER.info("[gametest] {}: mass {}, velocity after {} ticks {}, vertical acceleration {} m/s^2 (gravity alone: -11)",
                            label, subLevel.getMassTracker().getMass(), MEASURE_TICKS, velocity, verticalAcceleration);
                    SableTestHelper.removeSubLevel(container, subLevel);
                    if (label.equals("airfoil") && verticalAcceleration < -5.5) {
                        helper.fail("Airfoil at " + LAUNCH_SPEED + " m/s falls almost freely: " + verticalAcceleration + " m/s^2");
                    }
                })
                .thenSucceed();
    }
}
