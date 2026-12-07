package dev.lumareth.moremissiles.block.monitor;

import net.minecraft.util.StringRepresentable;

/**
 * Whether a Create Radars monitor stands upright (the default) or lies flat with its screen facing up or down.
 */
public enum MonitorVertical implements StringRepresentable {
    NONE("none"),
    UP("up"),
    DOWN("down");

    private final String name;

    MonitorVertical(String name) {
        this.name = name;
    }

    @Override
    public String getSerializedName() {
        return name;
    }
}
