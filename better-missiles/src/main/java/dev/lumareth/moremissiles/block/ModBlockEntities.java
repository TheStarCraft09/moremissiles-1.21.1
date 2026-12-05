package dev.lumareth.moremissiles.block;

import dev.lumareth.moremissiles.WariumBetterMissiles;
import dev.lumareth.moremissiles.block.entity.RadarControlNodeBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, WariumBetterMissiles.MOD_ID);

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
}
