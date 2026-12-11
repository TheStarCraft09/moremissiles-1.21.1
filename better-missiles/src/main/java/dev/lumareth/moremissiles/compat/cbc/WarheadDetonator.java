package dev.lumareth.moremissiles.compat.cbc;

import dev.lumareth.moremissiles.block.block.MissilePartBlock;
import dev.ryanhcode.sable.companion.SableCompanion;
import dev.ryanhcode.sable.companion.SubLevelAccess;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Position;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import rbasamoyai.createbigcannons.munitions.big_cannon.AbstractBigCannonProjectile;
import rbasamoyai.createbigcannons.munitions.big_cannon.FuzedBigCannonProjectile;
import rbasamoyai.createbigcannons.munitions.big_cannon.ProjectileBlock;

public final class WarheadDetonator {
    private WarheadDetonator() {
    }

    public static boolean detonate(ServerLevel level, BlockPos pos, ItemStack shell,
                                    @Nullable LivingEntity owner) {
        if (!(shell.getItem() instanceof BlockItem bi)) return false;
        if (!(bi.getBlock() instanceof ProjectileBlock<?> pb)) return false;
        AbstractBigCannonProjectile rawProjectile = pb.getProjectile(level, shell);
        if (!(rawProjectile instanceof FuzedBigCannonProjectile projectile)) return false;
        Position at = Vec3.atCenterOf(pos);
        Vec3 world = SableCompanion.INSTANCE.projectOutOfSubLevel(level, at);
        projectile.setPos(world);
        Direction Facing = level.getBlockState(pos).getValue(MissilePartBlock.FACING);
        projectile.setOrientation(directionInWorld(level, pos, Facing));
        if (owner != null) projectile.setOwner(owner);
        if (CbcDetonateHandle.isAvailable()) return CbcDetonateHandle.detonate(projectile, world);
        return detonateByCountdown(level, projectile);
    }

    private static boolean detonateByCountdown(ServerLevel level, FuzedBigCannonProjectile projectile) {
        projectile.setDeltaMovement(Vec3.ZERO);
        projectile.setExplosionCountdown(0);
        level.addFreshEntity(projectile);
        return true;
    }

    private static Vec3 directionInWorld(ServerLevel level, BlockPos pos, Direction facing) {
        Vec3 local = Vec3.atLowerCornerOf(facing.getNormal());
        SubLevelAccess subAcces = SableCompanion.INSTANCE.getContaining(level, pos);
        if (subAcces == null) return local;
        return subAcces.logicalPose().transformNormal(local);
    }

}
