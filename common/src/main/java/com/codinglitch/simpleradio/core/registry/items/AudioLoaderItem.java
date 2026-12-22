package com.codinglitch.simpleradio.core.registry.items;

import com.codinglitch.simpleradio.central.Frequencing;
import com.codinglitch.simpleradio.central.Module;
import com.codinglitch.simpleradio.core.central.Alterable;
import com.codinglitch.simpleradio.core.registry.SimpleRadioBlocks;
import com.codinglitch.simpleradio.core.registry.SimpleRadioModules;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

public class AudioLoaderItem extends BlockItem implements Frequencing, Alterable {
    public AudioLoaderItem(Properties settings) {
        super(SimpleRadioBlocks.AUDIO_LOADER, settings);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> components, TooltipFlag tooltip) {
        appendTooltip(stack, components);
        super.appendHoverText(stack, context, components, tooltip);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean b) {
        super.inventoryTick(stack, level, entity, slot, b);

        tick(stack, level);
    }

    @Override
    public boolean canAcceptUpgrade(Module upgrade) {
        return upgrade == SimpleRadioModules.RANGE;
    }
}
