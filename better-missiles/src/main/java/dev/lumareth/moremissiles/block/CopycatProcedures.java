package dev.lumareth.moremissiles.block;

import dev.lumareth.moremissiles.block.block.CopycatPart;
import dev.lumareth.moremissiles.block.entity.CopycatBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Texture copying for {@link CopycatPart} Missile parts: right-click with a full block to copy it (uses one item),
 * right-click with the same block again to re-orient it, right-click with a Create wrench to clear it (item given back).
 * Placing a part with a block in the offhand copies that block too.
 */
public final class CopycatProcedures {
    private static final ResourceLocation CREATE_WRENCH = ResourceLocation.fromNamespaceAndPath("create", "wrench");

    private CopycatProcedures() {
    }

    private static boolean isWrench(ItemStack stack) {
        return CREATE_WRENCH.equals(BuiltInRegistries.ITEM.getKey(stack.getItem()));
    }

    /** Returns {@code PASS_TO_DEFAULT_BLOCK_INTERACTION} when the click wasn't a copycat action. */
    public static ItemInteractionResult use(ItemStack stack, Level level, BlockPos pos, Player player,
                                            InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof CopycatBlockEntity part)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        BlockState current = part.getMimickedBlock();

        if (isWrench(stack)) {
            if (current == null) {
                return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            }
            if (!level.isClientSide()) {
                if (!player.getAbilities().instabuild) {
                    giveBack(player, current);
                }
                part.setMimickedBlock(null);
            }
            level.playSound(player, pos, SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.BLOCKS, 1.0F, 1.0F);
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }

        if (!(stack.getItem() instanceof BlockItem blockItem) || !canMimic(blockItem.getBlock())) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        BlockState placed = placementState(blockItem, player, hand, stack, hit);

        if (current == null) {
            if (!level.isClientSide()) {
                part.setMimickedBlock(placed);
                if (!player.getAbilities().instabuild) {
                    stack.shrink(1);
                }
            }
            level.playSound(player, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 1.0F, 1.0F);
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }

        if (current.is(blockItem.getBlock())) {
            if (placed != current) {
                if (!level.isClientSide()) {
                    part.setMimickedBlock(placed);
                }
                level.playSound(player, pos, SoundEvents.ITEM_FRAME_ROTATE_ITEM, SoundSource.BLOCKS, 1.0F, 1.0F);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    /** Copies the block held in the placer's offhand. Server side only. */
    public static void copyFromOffhand(Level level, BlockPos pos, LivingEntity placer) {
        if (level.isClientSide() || !(placer instanceof Player player)) {
            return;
        }
        ItemStack offhand = player.getItemInHand(InteractionHand.OFF_HAND);
        if (!(offhand.getItem() instanceof BlockItem blockItem) || !canMimic(blockItem.getBlock())) {
            return;
        }
        if (level.getBlockEntity(pos) instanceof CopycatBlockEntity part && part.getMimickedBlock() == null) {
            part.setMimickedBlock(blockItem.getBlock().defaultBlockState());
            if (!player.getAbilities().instabuild) {
                offhand.shrink(1);
            }
        }
    }

    /** Full, model-rendered cubes only. Other copycat parts are excluded since they would show their own base texture. */
    public static boolean canMimic(Block block) {
        if (block instanceof CopycatPart) {
            return false;
        }
        BlockState state = block.defaultBlockState();
        return state.getRenderShape() == RenderShape.MODEL && isFullCube(state);
    }

    private static BlockState placementState(BlockItem blockItem, Player player, InteractionHand hand,
                                             ItemStack stack, BlockHitResult hit) {
        BlockState placed = blockItem.getBlock().getStateForPlacement(new BlockPlaceContext(player, hand, stack, hit));
        return placed != null && isFullCube(placed) ? placed : blockItem.getBlock().defaultBlockState();
    }

    private static boolean isFullCube(BlockState state) {
        return Block.isShapeFullBlock(state.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO));
    }

    private static void giveBack(Player player, BlockState mimicked) {
        ItemStack returned = new ItemStack(mimicked.getBlock());
        if (!returned.isEmpty() && !player.getInventory().add(returned)) {
            player.drop(returned, false);
        }
    }
}
