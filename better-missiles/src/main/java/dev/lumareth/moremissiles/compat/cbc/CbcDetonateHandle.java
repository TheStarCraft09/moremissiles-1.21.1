package dev.lumareth.moremissiles.compat.cbc;

import dev.lumareth.moremissiles.CreateBetterMissiles;
import net.minecraft.core.Position;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import rbasamoyai.createbigcannons.munitions.big_cannon.FuzedBigCannonProjectile;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

public final class CbcDetonateHandle {
    private static final Logger log = LoggerFactory.getLogger(CbcDetonateHandle.class);
    private static MethodHandle detonate;

    private CbcDetonateHandle() {
    }

    public static void resolve() {
        try {
            MethodHandles.Lookup lookup = MethodHandles.privateLookupIn(FuzedBigCannonProjectile.class, MethodHandles.lookup());
            detonate = lookup.findVirtual(FuzedBigCannonProjectile.class, "detonate", MethodType.methodType(void.class, Position.class));
        } catch (Throwable t) {
            CreateBetterMissiles.LOGGER.error("Failed to resolve CBC detonation handle. Falling back to countdown detonation.", t);
            detonate = null;
        }
    }

    public static boolean isAvailable() {
        return detonate != null;
    }

    static boolean detonate(FuzedBigCannonProjectile projectile, Position at) {
        try {
            detonate.invoke(projectile, at);
            return true;
        } catch (Throwable t) {;
            CreateBetterMissiles.LOGGER.error("Failed to detonate CBC projectile. Please fix.", t);
            return false;
        }
    }
}
