package com.envarcade.handheldradio.mixin.create;

import com.envarcade.handheldradio.core.registry.blocks.CatalyzingBlockEntity;
import com.envarcade.handheldradio.core.registry.blocks.DishArrayBlockEntity;
import com.envarcade.handheldradio.radio.RadioArrayReceiver;
import com.envarcade.handheldradio.radio.RadioArrayTransmitter;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;

import java.util.List;

/**
 * Shows how a dish array is doing to anyone wearing Engineer's Goggles. Only applied when Create is there.
 */
@Mixin(DishArrayBlockEntity.class)
public abstract class MixinDishArrayBlockEntity extends CatalyzingBlockEntity implements IHaveGoggleInformation {
    private MixinDishArrayBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        DishArrayBlockEntity array = (DishArrayBlockEntity) (Object) this;

        tooltip.add(Component.literal("    ").append(Component.translatable("goggles.handheldradio.dish_array")));
        if (array.size == 0 || array.catalyst == null) {
            tooltip.add(Component.literal("     ").append(array.getStatus()).withStyle(ChatFormatting.GOLD));
            return true;
        }

        handheldradio$line(tooltip, "size", array.size + "x" + array.size);
        if (array.frequency != null) {
            handheldradio$line(tooltip, "frequency", array.frequency.getFrequency() + array.frequency.getModulation().shorthand);
            if (array.transmitter instanceof RadioArrayTransmitter transmitter) {
                handheldradio$line(tooltip, "reach", String.valueOf(Math.round(transmitter.getPower(array.frequency.getModulation()))));
            }
        }
        handheldradio$line(tooltip, "beam", String.valueOf(Math.round(RadioArrayReceiver.beam(array.size).cone() * 2)));
        return true;
    }

    private static void handheldradio$line(List<Component> tooltip, String key, String value) {
        tooltip.add(Component.literal("     ").append(Component.translatable(
                "goggles.handheldradio.dish_array." + key, Component.literal(value).withStyle(ChatFormatting.AQUA)
        ).withStyle(ChatFormatting.GRAY)));
    }
}
