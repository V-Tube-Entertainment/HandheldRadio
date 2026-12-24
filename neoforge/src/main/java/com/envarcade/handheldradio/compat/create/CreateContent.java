package com.envarcade.handheldradio.compat.create;

import com.envarcade.handheldradio.CommonSimpleRadio;
import com.envarcade.handheldradio.core.central.ItemHolder;
import com.envarcade.handheldradio.core.registry.SimpleRadioBlockEntities;
import com.envarcade.handheldradio.core.registry.SimpleRadioItems;
import com.envarcade.handheldradio.core.registry.SimpleRadioMenus;
import com.simibubi.create.api.behaviour.display.DisplaySource;
import com.simibubi.create.api.registry.CreateRegistries;
import com.simibubi.create.api.stress.BlockStressValues;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.RegisterEvent;

import java.util.List;

/** Blocks and other things that only exist when Create does. */
public class CreateContent {
    /** What it takes to turn one, per RPM. The same as a mechanical bearing. */
    private static final double STRESS = 4;

    public static TrackingBearingBlock TRACKING_BEARING;
    public static BlockEntityType<TrackingBearingBlockEntity> TRACKING_BEARING_ENTITY;

    public static final RadioDisplaySource SIGNAL = new RadioDisplaySource(false);
    public static final RadioDisplaySource FREQUENCY = new RadioDisplaySource(true);

    public static void register(RegisterEvent event) {
        event.register(Registries.BLOCK, helper -> {
            TRACKING_BEARING = new TrackingBearingBlock(Block.Properties.of().strength(1.5F, 6.0F).sound(SoundType.WOOD).mapColor(MapColor.PODZOL).noOcclusion());
            helper.register(CommonSimpleRadio.id("tracking_bearing"), TRACKING_BEARING);
        });
        event.register(Registries.ITEM, helper -> SimpleRadioItems.ITEMS.put(
                CommonSimpleRadio.id("tracking_bearing"),
                ItemHolder.of((Item) new BlockItem(TRACKING_BEARING, new Item.Properties()), SimpleRadioMenus.RADIO_TAB_LOCATION)
        ));
        event.register(Registries.BLOCK_ENTITY_TYPE, helper -> {
            TRACKING_BEARING_ENTITY = BlockEntityType.Builder.of(TrackingBearingBlockEntity::new, TRACKING_BEARING).build(null);
            helper.register(CommonSimpleRadio.id("tracking_bearing"), TRACKING_BEARING_ENTITY);
        });
        event.register(CreateRegistries.DISPLAY_SOURCE, helper -> {
            helper.register(CommonSimpleRadio.id("radio_signal"), SIGNAL);
            helper.register(CommonSimpleRadio.id("radio_frequency"), FREQUENCY);
        });
    }

    static void initialize() {
        BlockStressValues.IMPACTS.register(TRACKING_BEARING, () -> STRESS);
        for (BlockEntityType<?> type : List.of(SimpleRadioBlockEntities.RECEIVER, SimpleRadioBlockEntities.DISH, SimpleRadioBlockEntities.DISH_ARRAY, TRACKING_BEARING_ENTITY)) {
            DisplaySource.BY_BLOCK_ENTITY.add(type, SIGNAL);
            DisplaySource.BY_BLOCK_ENTITY.add(type, FREQUENCY);
        }
    }
}
