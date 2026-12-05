package dev.lumareth.moremissiles.compat.warium.block.states;

import net.minecraft.util.StringRepresentable;

public enum HardpointType implements StringRepresentable {
    TOP("top"),
    BOTTOM("bottom"),
    WING("wing"),
    EXTERNAL("external"),
    INTERNAL("internal");

    private final String name;

    HardpointType(String type) {
        this.name = type;
    }

    @Override
    public String getSerializedName() {
        return this.name;
    }
}
