package dev.lumareth.moremissiles.client;

import dev.lumareth.moremissiles.block.entity.CopycatBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.ChunkRenderTypeSet;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.IQuadTransformer;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Wraps a copycat missile part's blockstate model. When the block entity holds a copied block, every quad using a frame
 * texture gets the copied block's sprite (and tint) for the same face; all other quads are left alone.
 */
public class CopycatBakedModel extends BakedModelWrapper<BakedModel> {
    private final Set<ResourceLocation> frameTextures;

    public CopycatBakedModel(BakedModel originalModel, Set<ResourceLocation> frameTextures) {
        super(originalModel);
        this.frameTextures = frameTextures;
    }

    @Override
    public @NotNull List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, @NotNull RandomSource rand,
                                             @NotNull ModelData data, @Nullable RenderType renderType) {
        BlockState mimic = data.get(CopycatBlockEntity.MIMICKED_BLOCK);
        if (mimic == null || state == null) {
            return super.getQuads(state, side, rand, data, renderType);
        }
        BakedModel mimicModel = mimicModel(mimic);
        ChunkRenderTypeSet mimicTypes = mimicModel.getRenderTypes(mimic, rand, ModelData.EMPTY);
        boolean inBaseLayer = renderType == null || super.getRenderTypes(state, rand, data).contains(renderType);
        boolean inMimicLayer = renderType == null || mimicTypes.contains(renderType);

        List<BakedQuad> result = new ArrayList<>();
        Map<Direction, List<BakedQuad>> layerSources = null;
        Map<Direction, List<BakedQuad>> allSources = null;
        // Base quads are fetched for every layer, then split: frame quads follow the mimic's layers, the rest our own.
        for (BakedQuad quad : super.getQuads(state, side, rand, data, null)) {
            if (!frameTextures.contains(quad.getSprite().contents().name())) {
                if (inBaseLayer) {
                    result.add(quad);
                }
                continue;
            }
            if (!inMimicLayer) {
                continue;
            }
            if (layerSources == null) {
                layerSources = quadsByFace(mimicModel, mimic, rand, renderType);
                allSources = renderType == null ? layerSources : quadsByFace(mimicModel, mimic, rand, null);
            }
            List<BakedQuad> sources = layerSources.get(quad.getDirection());
            if (sources != null) {
                for (BakedQuad source : sources) {
                    result.add(resprite(quad, source.getSprite(), source.getTintIndex()));
                }
            } else if (!allSources.containsKey(quad.getDirection()) && isPrimaryLayer(mimicTypes, renderType)) {
                // The copied block has nothing on this face in any layer: fall back to its particle sprite, once.
                result.add(resprite(quad, mimicModel.getParticleIcon(ModelData.EMPTY), -1));
            }
        }
        return result;
    }

    @Override
    public @NotNull ChunkRenderTypeSet getRenderTypes(@NotNull BlockState state, @NotNull RandomSource rand, @NotNull ModelData data) {
        BlockState mimic = data.get(CopycatBlockEntity.MIMICKED_BLOCK);
        ChunkRenderTypeSet baseTypes = super.getRenderTypes(state, rand, data);
        if (mimic == null) {
            return baseTypes;
        }
        return ChunkRenderTypeSet.union(baseTypes, mimicModel(mimic).getRenderTypes(mimic, rand, ModelData.EMPTY));
    }

    private static BakedModel mimicModel(BlockState mimic) {
        return Minecraft.getInstance().getBlockRenderer().getBlockModel(mimic);
    }

    private static Map<Direction, List<BakedQuad>> quadsByFace(BakedModel model, BlockState state, RandomSource rand, @Nullable RenderType renderType) {
        Map<Direction, List<BakedQuad>> byFace = new EnumMap<>(Direction.class);
        for (Direction cullFace : Direction.values()) {
            for (BakedQuad quad : model.getQuads(state, cullFace, rand, ModelData.EMPTY, renderType)) {
                byFace.computeIfAbsent(quad.getDirection(), d -> new ArrayList<>()).add(quad);
            }
        }
        for (BakedQuad quad : model.getQuads(state, null, rand, ModelData.EMPTY, renderType)) {
            byFace.computeIfAbsent(quad.getDirection(), d -> new ArrayList<>()).add(quad);
        }
        return byFace;
    }

    private static boolean isPrimaryLayer(ChunkRenderTypeSet types, @Nullable RenderType renderType) {
        Iterator<RenderType> layers = types.iterator();
        return renderType == null || !layers.hasNext() || layers.next() == renderType;
    }

    /** Same geometry, UVs moved from the quad's sprite to the same spot on {@code to}. */
    private static BakedQuad resprite(BakedQuad quad, TextureAtlasSprite to, int tintIndex) {
        TextureAtlasSprite from = quad.getSprite();
        int[] vertices = quad.getVertices().clone();
        for (int vertex = 0; vertex < 4; vertex++) {
            int uv = vertex * IQuadTransformer.STRIDE + IQuadTransformer.UV0;
            float u = Float.intBitsToFloat(vertices[uv]);
            float v = Float.intBitsToFloat(vertices[uv + 1]);
            vertices[uv] = Float.floatToRawIntBits(to.getU(from.getUOffset(u)));
            vertices[uv + 1] = Float.floatToRawIntBits(to.getV(from.getVOffset(v)));
        }
        return new BakedQuad(vertices, tintIndex, quad.getDirection(), to, quad.isShade(), quad.hasAmbientOcclusion());
    }
}
