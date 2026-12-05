package dev.lumareth.moremissiles.compat.warium.block.block;

import dev.lumareth.moremissiles.compat.warium.block.entity.InternalHardpointBlockEntity;
import dev.lumareth.moremissiles.compat.warium.block.states.Missiletype;
import dev.lumareth.moremissiles.compat.warium.block.states.ModBlockStates;
import dev.lumareth.moremissiles.compat.warium.utils.procedures.HardpointProcedures;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Weapon bay holding one or two WariumCE spears of any kind. The bay opens while the control node has its channel
 * selected, and only fires while open.
 * <p>
 * Every internal hardpoint has both missile_1 and missile_2: block states are created before the constructor can
 * store the slot count. Single bays never fill missile_2, so their blockstate files can leave it out.
 */
public class InternalHardpointBlock extends HardpointBlock {
    public static final VoxelShape HITBOX = Block.box(0.0D, 0.0D, 0.0D, 16.0D, 16.0D, 16.0D);
    public static final BooleanProperty EXTENDED = ModBlockStates.EXTENDED;
    public static final EnumProperty<Missiletype> FIRST_MISSILE = ModBlockStates.FIRST_MISSILE;
    public static final EnumProperty<Missiletype> SECOND_MISSILE = ModBlockStates.SECOND_MISSILE;

    private final int missileSlots;

    /**
     * @param missileSlots 1 for a single bay, 2 for a double bay
     */
    public InternalHardpointBlock(Properties properties, int missileSlots) {
        super(properties);
        if (missileSlots < 1 || missileSlots > 2) {
            throw new IllegalArgumentException("Internal hardpoints hold 1 or 2 missiles, not " + missileSlots);
        }
        this.missileSlots = missileSlots;
    }

    public int getMissileSlots() {
        return missileSlots;
    }

    /**
     * @param slot 0 for missile_1, 1 for missile_2
     */
    public static EnumProperty<Missiletype> slotProperty(int slot) {
        return slot == 0 ? FIRST_MISSILE : SECOND_MISSILE;
    }

    /**
     * Restricts which spears this bay can be loaded with. Allows every spear the slots can hold.
     */
    protected boolean accepts(Missiletype missiletype) {
        return missiletype != Missiletype.EMPTY && FIRST_MISSILE.getPossibleValues().contains(missiletype);
    }

    /**
     * @param lookDirection where the placing player looks
     * @return the facing the bay is placed with; side bays turn this to match their model
     */
    protected Direction placementFacing(Direction lookDirection) {
        return lookDirection;
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(FACING, placementFacing(context.getHorizontalDirection()));
    }

    @Override
    protected BlockState createDefaultState() {
        return this.getStateDefinition().any().setValue(FACING, Direction.NORTH).setValue(EXTENDED, false)
                .setValue(FIRST_MISSILE, Missiletype.EMPTY).setValue(SECOND_MISSILE, Missiletype.EMPTY);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, EXTENDED, FIRST_MISSILE, SECOND_MISSILE);
    }

    @NotNull
    @Override
    public VoxelShape getShape(BlockState blockState, @NotNull BlockGetter level, @NotNull BlockPos pos, @NotNull CollisionContext context) {
        return HITBOX;
    }

    /**
     * Loads a held spear into the first empty slot, or with an empty hand takes out the last loaded one.
     */
    @NotNull
    @Override
    protected ItemInteractionResult useItemOn(ItemStack itemStack, BlockState blockState, Level level, BlockPos blockPos, Player player, InteractionHand interactionHand, BlockHitResult blockHitResult) {
        if (!level.isClientSide() && interactionHand == InteractionHand.MAIN_HAND) {
            Missiletype held = HardpointProcedures.missileTypeOf(itemStack);
            if (accepts(held)) {
                for (int slot = 0; slot < missileSlots; slot++) {
                    if (blockState.getValue(slotProperty(slot)) == Missiletype.EMPTY) {
                        itemStack.shrink(1);
                        level.setBlock(blockPos, blockState.setValue(slotProperty(slot), held), 3);
                        break;
                    }
                }
            } else if (itemStack.isEmpty()) {
                for (int slot = missileSlots - 1; slot >= 0; slot--) {
                    Missiletype loaded = blockState.getValue(slotProperty(slot));
                    if (loaded != Missiletype.EMPTY) {
                        player.setItemInHand(interactionHand, HardpointProcedures.returnDroppedItem(loaded));
                        level.setBlock(blockPos, blockState.setValue(slotProperty(slot), Missiletype.EMPTY), 3);
                        break;
                    }
                }
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos blockPos, BlockState blockState) {
        return new InternalHardpointBlockEntity(blockPos, blockState);
    }

    @Override
    protected List<ItemStack> getDroppedMissiles(BlockState blockState) {
        List<ItemStack> drops = new ArrayList<>();
        for (int slot = 0; slot < missileSlots; slot++) {
            drops.add(HardpointProcedures.returnDroppedItem(blockState.getValue(slotProperty(slot))));
        }
        return drops;
    }
}
