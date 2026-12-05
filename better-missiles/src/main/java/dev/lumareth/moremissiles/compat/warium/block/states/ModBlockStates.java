package dev.lumareth.moremissiles.compat.warium.block.states;

import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;

public class ModBlockStates {
    public static final EnumProperty<HardpointType> HARDPOINT_TYPE = EnumProperty.create("hardpoint_type", HardpointType.class);
    public static final EnumProperty<Missiletype> MISSILE_TYPE = EnumProperty.create("missile_type", Missiletype.class);
    public static final BooleanProperty EXTENDED = BooleanProperty.create("extended");
    // Internal bays only carry the WariumCE spears, so the slots leave out HUNTER
    public static final EnumProperty<Missiletype> FIRST_MISSILE = EnumProperty.create("missile_1", Missiletype.class,
            Missiletype.EMPTY, Missiletype.IR, Missiletype.SARH, Missiletype.SACLOCS);
    public static final EnumProperty<Missiletype> SECOND_MISSILE = EnumProperty.create("missile_2", Missiletype.class,
            Missiletype.EMPTY, Missiletype.IR, Missiletype.SARH, Missiletype.SACLOCS);
}
