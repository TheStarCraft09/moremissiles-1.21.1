package dev.lumareth.moremissiles.block;

import dev.lumareth.moremissiles.CreateBetterMissiles;
import dev.lumareth.moremissiles.block.entity.MissileFinsBlockEntity;
import dev.lumareth.moremissiles.block.entity.MissileHardpointBlockEntity;
import dev.lumareth.moremissiles.block.entity.MissileMotorBlockEntity;
import dev.lumareth.moremissiles.block.entity.MissileSeekerBlockEntity;
import dev.lumareth.moremissiles.block.entity.MissileWarheadBlockEntity;
import dev.lumareth.moremissiles.block.entity.RadarControlNodeBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, CreateBetterMissiles.MOD_ID);

    public static final DeferredHolder<
            BlockEntityType<?>,
            BlockEntityType<RadarControlNodeBlockEntity>
            > RADAR_CONTROL_NODE = BLOCK_ENTITIES.register(
            "radar_control_node",
            () -> BlockEntityType.Builder.of(
                    RadarControlNodeBlockEntity::new,
                    ModBlocks.RADAR_CONTROL_NODE.get()
            ).build(null)
    );
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MissileMotorBlockEntity>> MISSILE_MOTOR =
            BLOCK_ENTITIES.register("missile_motor",
                    () -> BlockEntityType.Builder.of(
                            MissileMotorBlockEntity::new,
                            ModBlocks.MISSILE_MOTOR.get()
                    ).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MissileWarheadBlockEntity>> MISSILE_WARHEAD =
            BLOCK_ENTITIES.register("missile_warhead",
                    () -> BlockEntityType.Builder.of(
                            MissileWarheadBlockEntity::new,
                            ModBlocks.MISSILE_WARHEAD.get()
                    ).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MissileFinsBlockEntity>> MISSILE_FINS =
            BLOCK_ENTITIES.register("missile_fins",
                    () -> BlockEntityType.Builder.of(
                            MissileFinsBlockEntity::new,
                            ModBlocks.MISSILE_GUIDANCE_FINS.get()
                    ).build(null));

    /** Shared by every seeker type: add each new seeker block to this list. */
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MissileSeekerBlockEntity>> MISSILE_SEEKER =
            BLOCK_ENTITIES.register("missile_seeker",
                    () -> BlockEntityType.Builder.of(
                            MissileSeekerBlockEntity::new,
                            ModBlocks.SARH_SEEKER.get()
                    ).build(null));

    /** Shared by every hardpoint shape: add each new hardpoint block to this list. */
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MissileHardpointBlockEntity>> MISSILE_HARDPOINT =
            BLOCK_ENTITIES.register("missile_hardpoint",
                    () -> BlockEntityType.Builder.of(
                            MissileHardpointBlockEntity::new,
                            ModBlocks.DARK_MISSILE_HARDPOINT.get()
                    ).build(null));
}
