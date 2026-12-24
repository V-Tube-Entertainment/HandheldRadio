package com.envarcade.handheldradio.compat.create;

import com.envarcade.handheldradio.core.SimpleRadioComponents;
import com.envarcade.handheldradio.central.DishTarget;
import com.envarcade.handheldradio.core.registry.SimpleRadioItems;
import com.simibubi.create.content.contraptions.bearing.MechanicalBearingBlock;
import com.simibubi.create.content.contraptions.bearing.MechanicalBearingBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** A bearing that turns the dish array on it to face something, rather than round and round. */
public class TrackingBearingBlock extends MechanicalBearingBlock {
    public TrackingBearingBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult result) {
        if (!stack.is(SimpleRadioItems.SIGNAL_METER) || !player.mayBuild()) return super.useItemOn(stack, state, level, pos, player, hand, result);

        if (!level.isClientSide && level.getBlockEntity(pos) instanceof TrackingBearingBlockEntity bearing) {
            DishTarget target = stack.get(SimpleRadioComponents.DISH_TARGET);
            bearing.setTarget(target);
            player.displayClientMessage(target == null
                    ? Component.translatable("message.handheldradio.tracking_bearing.cleared")
                    : Component.translatable("message.handheldradio.tracking_bearing.set", target.position().toShortString()), true);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public BlockEntityType<? extends MechanicalBearingBlockEntity> getBlockEntityType() {
        return CreateContent.TRACKING_BEARING_ENTITY;
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof TrackingBearingBlockEntity bearing ? bearing.getSignalPower() : 0;
    }
}
