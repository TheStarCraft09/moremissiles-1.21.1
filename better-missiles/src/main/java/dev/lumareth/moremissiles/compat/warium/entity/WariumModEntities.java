package dev.lumareth.moremissiles.compat.warium.entity;

import dev.lumareth.moremissiles.CreateBetterMissiles;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class WariumModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(Registries.ENTITY_TYPE, CreateBetterMissiles.MOD_ID);

    public static final DeferredHolder<EntityType<?>, EntityType<HunterSpearMissileEntity>> HUNTER_SPEAR_MISSILE = ENTITY_TYPES.register(
            "hunter_spear_missile",
            () -> EntityType.Builder.<HunterSpearMissileEntity>of(HunterSpearMissileEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F)
                    // Visible from far away and synced every tick, since it steers constantly
                    .clientTrackingRange(32)
                    .updateInterval(1)
                    .build("hunter_spear_missile")
    );
}
