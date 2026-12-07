package dev.lumareth.moremissiles.compat.aeroengine;

import net.neoforged.fml.ModList;

/**
 * Whether AeroEngine is installed. References nothing from AeroEngine (or from the classes that do), so it is safe to
 * load without it. Everything else in this package may only be touched after {@link #isLoaded()} is true.
 */
public final class AeroEngineCompat {
    public static final String MOD_ID = "aeroengineering";

    private AeroEngineCompat() {}

    public static boolean isLoaded() {
        return ModList.get().isLoaded(MOD_ID);
    }
}
