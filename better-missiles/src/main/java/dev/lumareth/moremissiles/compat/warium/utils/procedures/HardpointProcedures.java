package dev.lumareth.moremissiles.compat.warium.utils.procedures;

import com.wariumce.init.CrustyChunksModItems;
import dev.lumareth.moremissiles.compat.warium.block.records.ControllerTargetData;
import dev.lumareth.moremissiles.compat.warium.block.states.HardpointType;
import dev.lumareth.moremissiles.compat.warium.block.states.Missiletype;
import com.wariumce.entity.RadarSpearMissileProjectileEntity;
import com.wariumce.entity.SeekerSpearMissileProjectileEntity;
import com.wariumce.entity.StrikeSpearProjectileEntity;
import com.wariumce.init.CrustyChunksModEntities;
import dev.lumareth.moremissiles.compat.warium.entity.HunterSpearMissileEntity;
import dev.lumareth.moremissiles.compat.warium.entity.WariumModEntities;
import dev.lumareth.moremissiles.compat.warium.item.WariumModItems;
import dev.ryanhcode.sable.companion.SableCompanion;
import dev.ryanhcode.sable.companion.SubLevelAccess;
import dev.ryanhcode.sable.companion.math.BoundingBox3d;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3d;
import org.joml.Vector3dc;

import java.util.UUID;

public class HardpointProcedures {
    public static Missiletype reload(Missiletype currentMissileType, LivingEntity entity, InteractionHand interactionHand) {
        if (interactionHand != InteractionHand.MAIN_HAND) {
            return currentMissileType;
        }

    if (currentMissileType == Missiletype.EMPTY) {
        ItemStack itemStack = entity.getItemInHand(interactionHand);
        if (itemStack.is(CrustyChunksModItems.SEEKER_SPEAR_ROCKET.get())){
            entity.setItemInHand(interactionHand, ItemStack.EMPTY);
            return Missiletype.IR;
        } else if (itemStack.is(CrustyChunksModItems.RADAR_SPEAR_MISSILE.get())) {
            entity.setItemInHand(interactionHand, ItemStack.EMPTY);
            return Missiletype.SARH;
        } else if (itemStack.is(CrustyChunksModItems.STRIKE_SPEAR_MISSILE.get())) {
            entity.setItemInHand(interactionHand, ItemStack.EMPTY);
            return Missiletype.SACLOCS;
        }
    } else {
        if (entity.getItemInHand(interactionHand).isEmpty()) {
            if (interactionHand == InteractionHand.MAIN_HAND) {
                if (currentMissileType == Missiletype.IR) {
                    entity.setItemInHand(interactionHand, new ItemStack(CrustyChunksModItems.SEEKER_SPEAR_ROCKET.get()));
                } else if (currentMissileType == Missiletype.SACLOCS) {
                    entity.setItemInHand(interactionHand, new ItemStack(CrustyChunksModItems.STRIKE_SPEAR_MISSILE.get()));
                } else if (currentMissileType == Missiletype.SARH) {
                    entity.setItemInHand(interactionHand, new ItemStack(CrustyChunksModItems.RADAR_SPEAR_MISSILE.get()));
                }
                return Missiletype.EMPTY;
            }
        } else {
            return currentMissileType;
        }

    }

    //default return if for some reason the above breaks
    return Missiletype.EMPTY;
    }

    public static Missiletype reloadHunter(Missiletype currentMissileType, LivingEntity entity, InteractionHand interactionHand) {
        if (interactionHand != InteractionHand.MAIN_HAND) {
            return currentMissileType;}
        if (currentMissileType == Missiletype.EMPTY && entity.getItemInHand(interactionHand).is(WariumModItems.HUNTER_MISSILE.get())) {
            entity.setItemInHand(interactionHand, ItemStack.EMPTY);
            return Missiletype.HUNTER;
        } else if(currentMissileType == Missiletype.HUNTER && entity.getItemInHand(interactionHand).isEmpty()) {
            entity.setItemInHand(interactionHand, new ItemStack(WariumModItems.HUNTER_MISSILE.get()));
            return Missiletype.EMPTY;
        } else {
            return currentMissileType;
        }

    }

    /**
     * @return the WariumCE spear the item represents, or EMPTY if it is none
     */
    public static Missiletype missileTypeOf(ItemStack itemStack) {
        if (itemStack.is(CrustyChunksModItems.SEEKER_SPEAR_ROCKET.get())) {
            return Missiletype.IR;
        } else if (itemStack.is(CrustyChunksModItems.RADAR_SPEAR_MISSILE.get())) {
            return Missiletype.SARH;
        } else if (itemStack.is(CrustyChunksModItems.STRIKE_SPEAR_MISSILE.get())) {
            return Missiletype.SACLOCS;
        }
        return Missiletype.EMPTY;
    }

    /**
     * Looks for a Sable sub-level near where it was last seen.
     *
     * @return its center and per-tick velocity, or null if it is not within {@code radius} of {@code near}
     */
    @Nullable
    public static ControllerTargetData findSubLevelTarget(Level level, UUID ship, Vec3 near, double radius) {
        BoundingBox3d searchBox = new BoundingBox3d(
                near.x - radius, near.y - radius, near.z - radius,
                near.x + radius, near.y + radius, near.z + radius);
        for (SubLevelAccess subLevel : SableCompanion.INSTANCE.getAllIntersecting(level, searchBox)) {
            if (subLevel.getUniqueId().equals(ship)) {
                Vector3d center = subLevel.boundingBox().center();
                Vector3dc now = subLevel.logicalPose().position();
                Vector3dc before = subLevel.lastPose().position();
                return new ControllerTargetData(new Vec3(center.x, center.y, center.z),
                        new Vec3(now.x() - before.x(), now.y() - before.y(), now.z() - before.z()));
            }
        }
        return null;
    }

    private static final double HUNTER_LAUNCH_CLEARANCE = 1.0D;

    /**
     * Launches a Hunter Spear. If the hardpoint sits on an aircraft, the launch position and direction are converted
     * to world space and the missile inherits the aircraft's velocity.
     *
     * @param target    the aircraft locked by the control node, or null to let the missile search for one
     * @param targetPos last known position of {@code target}
     * @return the spawned missile, or null on the client
     */
    @Nullable
    public static Entity fireHunterSpear(Level level, BlockPos hardpointPos, HardpointType hardpointType, Vec3 launchDirection,
                                         @Nullable UUID target, Vec3 targetPos) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return null;
        }
        // Start one block ahead: inside its own hardpoint's hitbox the missile would count as hitting it right away
        Vec3 spawnPos = new Vec3(hardpointPos.getX() + 0.5D, hardpointPos.getY() + returnLaunchOffset(hardpointType), hardpointPos.getZ() + 0.5D)
                .add(launchDirection.normalize().scale(HUNTER_LAUNCH_CLEARANCE));
        Vec3 direction = launchDirection;
        Vec3 carrierVelocity = Vec3.ZERO;
        UUID launcherShip = null;

        SubLevelAccess carrier = SableCompanion.INSTANCE.getContaining(level, hardpointPos);
        if (carrier != null) {
            spawnPos = carrier.logicalPose().transformPosition(spawnPos);
            direction = carrier.logicalPose().transformNormal(direction);
            Vector3dc now = carrier.logicalPose().position();
            Vector3dc before = carrier.lastPose().position();
            carrierVelocity = new Vec3(now.x() - before.x(), now.y() - before.y(), now.z() - before.z());
            launcherShip = carrier.getUniqueId();
        }

        HunterSpearMissileEntity missile = new HunterSpearMissileEntity(WariumModEntities.HUNTER_SPEAR_MISSILE.get(), serverLevel);
        missile.setPos(spawnPos);
        missile.launch(direction, carrierVelocity, launcherShip, target, targetPos);
        serverLevel.addFreshEntity(missile);
        return missile;
    }

    @Deprecated
    public static void fireMissile(Level level, BlockPos hardpointPos, HardpointType state, Vec3 facing, Missiletype missiletype) {
        if (missiletype == Missiletype.IR) {
            fireSeekerSpear(level, hardpointPos, state, facing);
        } else if (missiletype == Missiletype.SARH) {
            fireRadarSpear(level, hardpointPos, state, facing);
        } else if (missiletype == Missiletype.SACLOCS) {
            fireStrikeSpear(level, hardpointPos, state, facing);
        }
    }

    public static ItemStack returnDroppedItem(Missiletype missiletype) {
        if (missiletype == Missiletype.IR) {
            return new ItemStack(CrustyChunksModItems.SEEKER_SPEAR_ROCKET.get());
        } else if (missiletype == Missiletype.SARH) {
            return new ItemStack(CrustyChunksModItems.RADAR_SPEAR_MISSILE.get());
        } else if (missiletype == Missiletype.SACLOCS) {
            return new ItemStack(CrustyChunksModItems.STRIKE_SPEAR_MISSILE.get());
        } else if (missiletype == Missiletype.HUNTER) {
            return new ItemStack(WariumModItems.HUNTER_MISSILE.get());
        }
         else {

            return ItemStack.EMPTY;
        }
    }

    public static ControllerTargetData getTargetDataFromControlNode(BlockEntity controleNodeBlockEntity, Level level, double target) {
        if (!level.isClientSide) {
            if (controleNodeBlockEntity != null) {
                Vec3 targetPos = Vec3.ZERO;
                Vec3 targetVelocity = Vec3.ZERO;
                BlockEntity bE = controleNodeBlockEntity;
                double TargetX = bE.getPersistentData().getDouble("TargetX" + target);
                double TargetY = bE.getPersistentData().getDouble("TargetY" + target);
                double TargetZ = bE.getPersistentData().getDouble("TargetZ" + target);
                targetPos = new Vec3(TargetX, TargetY, TargetZ);
                double VelocityX = bE.getPersistentData().getDouble("TMX" + target);
                double VelocityY = bE.getPersistentData().getDouble("TMY" + target);
                double VelocityZ = bE.getPersistentData().getDouble("TMZ" + target);
                targetVelocity = new Vec3(VelocityX, VelocityY, VelocityZ);
                return new ControllerTargetData(targetPos, targetVelocity);
            } else {
                return new ControllerTargetData(Vec3.ZERO, Vec3.ZERO);
            }
        } else {
            return new ControllerTargetData(Vec3.ZERO, Vec3.ZERO);
        }
    }



    /**
     * Reads "Trigger" + channel (e.g. "Trigger1.0") like WariumCE does. The control block owns the trigger and
     * resets it itself, so this only reads; callers fire on the rising edge.
     */
    public static boolean getTriggerFromControlNode(
            BlockEntity controlNode,
            Level level,
            double channel
    ) {
        if (level.isClientSide() || controlNode == null) {
            return false;
        }

        return controlNode.getPersistentData().getDouble("Trigger" + channel) > 0.0D;
    }



    public static double returnLaunchOffset(HardpointType hardpointType) {
        if (hardpointType == HardpointType.BOTTOM) {
            return -0.5;
        } else if (hardpointType == HardpointType.TOP) {
            return -1;
        } else if (hardpointType == HardpointType.WING) {
            return -0.75;
        } else if (hardpointType == HardpointType.INTERNAL) {
            return -1.5;
        } else {
            return 0;
        }
    }

    public static void fireSeekerSpear(Level level, BlockPos hardpointPos, HardpointType type, Vec3 facing) {
        if (!level.isClientSide()) {
            ServerLevel serverLevel = (ServerLevel) level;
            SeekerSpearMissileProjectileEntity missile = new SeekerSpearMissileProjectileEntity(CrustyChunksModEntities.SEEKER_SPEAR_MISSILE_PROJECTILE.get(), serverLevel);

            missile.setBaseDamage(10.0D);
            missile.setSilent(true);
            missile.setCritArrow(true);

            missile.setPos(hardpointPos.getX() + 0.5D, hardpointPos.getY() + returnLaunchOffset(type), hardpointPos.getZ() + 0.5D);

            double LaunchX = facing.x;
            double LaunchY = facing.y;
            double LaunchZ = facing.z;

            missile.shoot(LaunchX, LaunchY, LaunchZ, 4.0F, 2.0F);
            serverLevel.addFreshEntity(missile);
        }
    }

    /**
     * @return the spawned missile, or null on the client
     */
    @Nullable
    public static Entity fireRadarSpear(Level level, BlockPos hardpointPos, HardpointType type, Vec3 facing){
        if (!level.isClientSide) {
            ServerLevel serverLevel = (ServerLevel) level;
            RadarSpearMissileProjectileEntity missile = new RadarSpearMissileProjectileEntity(CrustyChunksModEntities.RADAR_SPEAR_MISSILE_PROJECTILE.get(), serverLevel);

            missile.setBaseDamage(10.0D);
            missile.setSilent(true);
            missile.setCritArrow(true);

            missile.setPos(hardpointPos.getX() + 0.5D, hardpointPos.getY() + returnLaunchOffset(type), hardpointPos.getZ() + 0.5D);

            double LaunchX = facing.x;
            double LaunchY = facing.y;
            double LaunchZ = facing.z;

            missile.getPersistentData().putDouble("LX", hardpointPos.getX());
            missile.getPersistentData().putDouble("LY", hardpointPos.getY());
            missile.getPersistentData().putDouble("LZ", hardpointPos.getZ());

            missile.shoot(LaunchX, LaunchY, LaunchZ, 4.0F, 0.0F);
            serverLevel.addFreshEntity(missile);
            return missile;
        }
        return null;
    }
    public static void fireStrikeSpear(Level level, BlockPos hardpointPos, HardpointType type, Vec3 facing){
        if (!level.isClientSide) {
            ServerLevel serverLevel = (ServerLevel) level;
            StrikeSpearProjectileEntity missile = new StrikeSpearProjectileEntity(CrustyChunksModEntities.STRIKE_SPEAR_PROJECTILE.get(), serverLevel);

            missile.setBaseDamage(10.0D);
            missile.setSilent(true);
            missile.setCritArrow(true);

            missile.setPos(hardpointPos.getX() + 0.5D, hardpointPos.getY() + returnLaunchOffset(type), hardpointPos.getZ() + 0.5D);

            double LaunchX = facing.x;
            double LaunchY = facing.y;
            double LaunchZ = facing.z;

            missile.getPersistentData().putDouble("LX", hardpointPos.getX());
            missile.getPersistentData().putDouble("LY", hardpointPos.getY());
            missile.getPersistentData().putDouble("LZ", hardpointPos.getZ());

            missile.shoot(LaunchX, LaunchY, LaunchZ, 3.0F, 0.0F);
            serverLevel.addFreshEntity(missile);

        }
    }

}
