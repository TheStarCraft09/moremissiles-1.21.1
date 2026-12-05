package dev.lumareth.moremissiles.compat.warium.block;

import dev.lumareth.moremissiles.CreateBetterMissiles;
import dev.lumareth.moremissiles.compat.warium.block.entity.HardpointBlockEntity;
import dev.lumareth.moremissiles.compat.warium.block.entity.HunterHardpointBlockEntity;
import dev.lumareth.moremissiles.compat.warium.block.entity.InternalHardpointBlockEntity;
import dev.lumareth.moremissiles.compat.warium.block.entity.WingtipHardpointBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;


public class WariumModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, CreateBetterMissiles.MOD_ID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<WingtipHardpointBlockEntity>> WINGTIP_HARDPOINT =
            BLOCK_ENTITIES.register("wingtip_hardpoint",
                    () -> BlockEntityType.Builder.of(
                            WingtipHardpointBlockEntity::new,
                            WariumModBlocks.EMPTY_WINGTIP_MISSILE_HARDPOINT.get()
                    ).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<HardpointBlockEntity>> WING_HARDPOINT =
            BLOCK_ENTITIES.register("wing_hardpoint",
                    () -> BlockEntityType.Builder.of(
                            HardpointBlockEntity::new,
                            WariumModBlocks.WING_HARDPOINT.get(),
                            WariumModBlocks.DARK_WING_HARDPOINT.get()
                    ).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<HunterHardpointBlockEntity>> HUNTER_HARDPOINT =
            BLOCK_ENTITIES.register("hunter_hardpoint",
                    () -> BlockEntityType.Builder.of(
                            HunterHardpointBlockEntity::new,
                            WariumModBlocks.EXTERNAL_HUNTER_MISSILE_HARDPOINT.get()
                    ).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<InternalHardpointBlockEntity>> INTERNAL_HARDPOINT =
            BLOCK_ENTITIES.register("internal_hardpoint",
                    () -> BlockEntityType.Builder.of(
                            InternalHardpointBlockEntity::new,
                            WariumModBlocks.STARBOARD_INTERNAL_INFRARED_HARDPOINT.get(),
                            WariumModBlocks.STARBOARD_INTERNAL_MEDIUM_MISSILE_HARDPOINT.get()
                    ).build(null));
}