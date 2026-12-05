package dev.lumareth.moremissiles.compat.warium;

import net.neoforged.fml.ModList;

/**
 * Whether WariumCE is installed. Deliberately references nothing from WariumCE (or from the classes that do), so it is
 * safe to load without it. Everything else in this package may only be touched after {@link #isLoaded()} is true.
 */
public final class WariumCompat {
    public static final String MOD_ID = "wariumce";

    private WariumCompat() {}

    public static boolean isLoaded() {
        return ModList.get().isLoaded(MOD_ID);
    }
}
