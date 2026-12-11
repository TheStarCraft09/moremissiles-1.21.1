package dev.lumareth.moremissiles.client;

import dev.lumareth.moremissiles.CreateBetterMissiles;
import dev.lumareth.moremissiles.block.ModBlocks;
import dev.lumareth.moremissiles.block.block.CopycatPart;
import dev.lumareth.moremissiles.block.entity.CopycatBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.registries.DeferredHolder;

@EventBusSubscriber(modid = CreateBetterMissiles.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class CopycatClientEvents {
    private CopycatClientEvents() {
    }

    /** Wraps every blockstate model of a {@link CopycatPart} so it can show a copied block's texture. */
    @SubscribeEvent
    public static void onModifyBakingResult(ModelEvent.ModifyBakingResult event) {
        event.getModels().replaceAll((location, model) -> {
            if (model instanceof CopycatBakedModel
                    || !location.id().getNamespace().equals(CreateBetterMissiles.MOD_ID)
                    || location.variant().equals("inventory")) {
                return model;
            }
            Block block = BuiltInRegistries.BLOCK.get(location.id());
            return block instanceof CopycatPart ? new CopycatBakedModel(model, CopycatPart.FRAME_TEXTURES) : model;
        });
    }

    /** Passes the copied block's tint through (grass, leaves...). */
    @SubscribeEvent
    public static void onRegisterBlockColors(RegisterColorHandlersEvent.Block event) {
        Block[] copycatBlocks = ModBlocks.BLOCKS.getEntries().stream()
                .map(DeferredHolder::get)
                .filter(block -> block instanceof CopycatPart)
                .toArray(Block[]::new);
        event.register((state, level, pos, tintIndex) -> {
            if (level != null && pos != null && level.getBlockEntity(pos) instanceof CopycatBlockEntity part) {
                BlockState mimicked = part.getMimickedBlock();
                if (mimicked != null) {
                    return Minecraft.getInstance().getBlockColors().getColor(mimicked, level, pos, tintIndex);
                }
            }
            return -1;
        }, copycatBlocks);
    }
}
