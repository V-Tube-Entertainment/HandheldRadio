package com.envarcade.handheldradio.compat;

import com.envarcade.handheldradio.core.registry.SimpleRadioBlocks;
import com.envarcade.handheldradio.core.registry.blocks.DishArrayBlock;
import com.envarcade.handheldradio.core.registry.blocks.DishArrayBlockEntity;
import com.envarcade.handheldradio.core.registry.blocks.DishPanelBlock;
import com.simibubi.create.api.behaviour.movement.MovementBehaviour;
import com.simibubi.create.api.contraption.BlockMovementChecks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

public class CreateCompat {
    public static void initialize() {
        MovementBehaviour.REGISTRY.register(SimpleRadioBlocks.DISH_ARRAY, new DishArrayMovement());

        // The blocks of an array hold on to each other, so that picking up one takes all of them without any glue.
        BlockMovementChecks.registerAttachedCheck((state, level, pos, direction) ->
                isPartOfArray(state) && isSameArray(state, level, pos, direction)
                        ? BlockMovementChecks.CheckResult.SUCCESS : BlockMovementChecks.CheckResult.PASS
        );
    }

    private static boolean isPartOfArray(BlockState state) {
        return (state.getBlock() instanceof DishArrayBlock || state.getBlock() instanceof DishPanelBlock) && state.getValue(DishPanelBlock.FORMED);
    }

    private static boolean isSameArray(BlockState state, Level level, BlockPos pos, Direction direction) {
        Direction facing = state.getValue(DishArrayBlock.FACING);
        if (direction.getAxis() == facing.getAxis()) return false;

        BlockState other = level.getBlockState(pos.relative(direction));
        if (!isPartOfArray(other) || other.getValue(DishArrayBlock.FACING) != facing) return false;

        DishArrayBlockEntity array = DishArrayBlockEntity.findArray(level, pos, facing);
        return array != null && array == DishArrayBlockEntity.findArray(level, pos.relative(direction), facing);
    }
}
