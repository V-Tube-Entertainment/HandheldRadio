package com.envarcade.handheldradio;

import com.envarcade.handheldradio.core.FabricLoader;
import com.envarcade.handheldradio.core.registry.SimpleRadioBlocks;
import com.envarcade.handheldradio.core.registry.blocks.RadiosmitherBlockEntity;
import net.fabricmc.api.ModInitializer;
import net.minecraft.world.level.block.entity.BlockEntityType;

public class SimpleRadio implements ModInitializer {
    
    @Override
    public void onInitialize() {
        CommonSimpleRadio.initialize();

        FabricLoader.load();
    }
}
