package com.envarcade.handheldradio.mixin.create;

import com.envarcade.handheldradio.core.registry.blocks.DishArrayBlockEntity;
import com.envarcade.handheldradio.core.registry.blocks.DishPanelBlock;
import com.simibubi.create.api.equipment.goggles.IProxyHoveringInformation;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Has goggles show the whole dish array when looking at any part of it.
 */
@Mixin(DishPanelBlock.class)
public abstract class MixinDishPanelBlock implements IProxyHoveringInformation {
    @Override
    public BlockPos getInformationSource(Level level, BlockPos pos, BlockState state) {
        if (!state.getValue(DishPanelBlock.FORMED)) return pos;

        DishArrayBlockEntity array = DishArrayBlockEntity.findArray(level, pos, state.getValue(DishPanelBlock.FACING));
        return array == null ? pos : array.getBlockPos();
    }
}
