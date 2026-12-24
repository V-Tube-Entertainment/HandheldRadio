package com.envarcade.handheldradio.compat.create;

import com.envarcade.handheldradio.SimpleRadioApi;
import com.envarcade.handheldradio.central.Frequency;
import com.envarcade.handheldradio.core.registry.SimpleRadioItems;
import com.envarcade.handheldradio.core.registry.blocks.DishArrayBlock;
import com.envarcade.handheldradio.core.registry.items.SignalMeterItem;
import com.simibubi.create.api.behaviour.interaction.MovingInteractionBehaviour;
import com.simibubi.create.content.contraptions.AbstractContraptionEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Lets signal meters be linked to a dish array while it is being moved. */
public class DishArrayInteraction extends MovingInteractionBehaviour {
    @Override
    public boolean handlePlayerInteraction(Player player, InteractionHand hand, BlockPos localPos, AbstractContraptionEntity entity) {
        ItemStack stack = player.getItemInHand(hand);
        if (!stack.is(SimpleRadioItems.SIGNAL_METER)) return false;

        // The controller nearest to whichever part was clicked.
        CompoundTag nearest = null;
        double best = 5 * 5;
        for (var block : entity.getContraption().getBlocks().values()) {
            if (!(block.state().getBlock() instanceof DishArrayBlock) || block.nbt() == null || !block.nbt().hasUUID("reference")) continue;
            double distance = block.pos().distSqr(localPos);
            if (distance > best) continue;
            best = distance;
            nearest = block.nbt();
        }
        if (nearest == null) return false;
        if (player.level().isClientSide) return true;

        var frequencies = SimpleRadioApi.getInstance(false).frequencies();
        Frequency frequency = nearest.contains("frequency") ? frequencies.getOrCreate(nearest.getString("frequency"), frequencies.modulationOf(nearest.getString("modulation"))) : null;
        SignalMeterItem.link(stack, player, nearest.getUUID("reference"), frequency, entity.blockPosition(), player.level());
        return true;
    }
}
