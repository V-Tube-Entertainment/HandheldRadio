package com.envarcade.handheldradio.core.registry.items;

import com.envarcade.handheldradio.central.Module;
import com.envarcade.handheldradio.central.Speaking;
import com.envarcade.handheldradio.core.central.Alterable;
import com.envarcade.handheldradio.core.registry.SimpleRadioBlocks;
import com.envarcade.handheldradio.core.registry.SimpleRadioModules;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;

public class SpeakerItem extends BlockItem implements Speaking, Alterable {
    public SpeakerItem(Properties settings) {
        super(SimpleRadioBlocks.SPEAKER, settings);
    }

    @Override
    public InteractionResult place(BlockPlaceContext context) {
        return super.place(context);
    }

    @Override
    public boolean canAcceptUpgrade(Module upgrade) {
        return upgrade == SimpleRadioModules.RANGE;
    }
}
