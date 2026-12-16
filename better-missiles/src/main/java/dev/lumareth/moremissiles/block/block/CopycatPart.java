package dev.lumareth.moremissiles.block.block;

import dev.lumareth.moremissiles.CreateBetterMissiles;
import net.minecraft.resources.ResourceLocation;

import java.util.Set;

/**
 * Marker for Missile parts whose model has a copycat section. Quads using {@link #FRAME_TEXTURES} are re-skinned
 * with the texture of the block copied onto the part; every other quad keeps its own texture.
 * Interaction lives in {@link dev.lumareth.moremissiles.block.CopycatProcedures}, storage in
 * {@link dev.lumareth.moremissiles.block.entity.CopycatBlockEntity}, rendering in
 * {@link dev.lumareth.moremissiles.client.CopycatBakedModel}.
 */
public interface CopycatPart {
    Set<ResourceLocation> FRAME_TEXTURES = Set.of(
            ResourceLocation.fromNamespaceAndPath(CreateBetterMissiles.MOD_ID, "block/copycat_base"));
}
