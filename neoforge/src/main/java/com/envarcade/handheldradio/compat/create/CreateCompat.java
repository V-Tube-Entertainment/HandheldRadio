package com.envarcade.handheldradio.compat.create;

import com.simibubi.create.content.trains.entity.Train;
import com.simibubi.create.content.trains.station.GlobalStation;
import com.simibubi.create.content.trains.station.StationBlockEntity;
import org.jetbrains.annotations.Nullable;
import java.util.UUID;
import com.envarcade.handheldradio.core.registry.SimpleRadioBlocks;
import com.envarcade.handheldradio.core.registry.blocks.DishArrayBlock;
import com.envarcade.handheldradio.core.registry.blocks.DishArrayBlockEntity;
import com.envarcade.handheldradio.core.registry.blocks.DishPanelBlock;
import com.simibubi.create.api.behaviour.interaction.MovingInteractionBehaviour;
import com.simibubi.create.api.behaviour.movement.MovementBehaviour;
import com.simibubi.create.api.contraption.BlockMovementChecks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

public class CreateCompat {
    public static void initialize() {
        MovementBehaviour.REGISTRY.register(SimpleRadioBlocks.DISH_ARRAY, new DishArrayMovement());

        MovingInteractionBehaviour.REGISTRY.register(SimpleRadioBlocks.DISH_ARRAY, new DishArrayInteraction());
        MovingInteractionBehaviour.REGISTRY.register(SimpleRadioBlocks.DISH_PANEL, new DishArrayInteraction());
        CreateContent.initialize();

        MovementBehaviour.REGISTRY.register(SimpleRadioBlocks.INTERCOM, new IntercomMovement());
        MovingInteractionBehaviour.REGISTRY.register(SimpleRadioBlocks.INTERCOM, new IntercomMovement.Switch());

        // The blocks of an array hold on to each other, so that picking up one takes all of them without any glue.
        BlockMovementChecks.registerAttachedCheck((state, level, pos, direction) ->
                isPartOfArray(state) && isSameArray(state, level, pos, direction)
                        ? BlockMovementChecks.CheckResult.SUCCESS : BlockMovementChecks.CheckResult.PASS
        );
    }

    /** Counts from when a train is about to pull in, which is when Create's own stations raise their flag. */
    @Nullable
    public static UUID trainArriving(Level level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof StationBlockEntity block)) return null;
        GlobalStation station = block.getStation();
        Train train = station == null ? null : station.getImminentTrain();
        return train == null ? null : train.id;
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
