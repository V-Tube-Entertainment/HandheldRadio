package com.envarcade.handheldradio.core.registry;

import com.envarcade.handheldradio.core.registry.blocks.*;
import com.envarcade.handheldradio.platform.Services;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntityType;

import java.util.HashMap;
import java.util.Map;

import static com.envarcade.handheldradio.CommonSimpleRadio.id;

public class SimpleRadioBlockEntities {
    public static Map<ResourceLocation, BlockEntityType<?>> BLOCK_ENTITIES = new HashMap<>();

    public static final BlockEntityType<RadiosmitherBlockEntity> RADIOSMITHER = Services.REGISTRY.registerBlockEntity(
            RadiosmitherBlockEntity::new, id("radiosmither"), SimpleRadioBlocks.RADIOSMITHER
    );

    public static final BlockEntityType<RadioBlockEntity> RADIO = Services.REGISTRY.registerBlockEntity(
            RadioBlockEntity::new, id("radio"), SimpleRadioBlocks.RADIO
    );
    public static final BlockEntityType<SpeakerBlockEntity> SPEAKER = Services.REGISTRY.registerBlockEntity(
            SpeakerBlockEntity::new, id("speaker"), SimpleRadioBlocks.SPEAKER
    );
    public static final BlockEntityType<MicrophoneBlockEntity> MICROPHONE = Services.REGISTRY.registerBlockEntity(
            MicrophoneBlockEntity::new, id("microphone"), SimpleRadioBlocks.MICROPHONE
    );

    public static final BlockEntityType<TransmitterBlockEntity> TRANSMITTER = Services.REGISTRY.registerBlockEntity(
            TransmitterBlockEntity::new, id("transmitter"), SimpleRadioBlocks.TRANSMITTER
    );
    public static final BlockEntityType<ReceiverBlockEntity> RECEIVER = Services.REGISTRY.registerBlockEntity(
            ReceiverBlockEntity::new, id("receiver"), SimpleRadioBlocks.RECEIVER
    );

    public static final BlockEntityType<AudioLoaderBlockEntity> AUDIO_LOADER = Services.REGISTRY.registerBlockEntity(
            AudioLoaderBlockEntity::new, id("audio_loader"), SimpleRadioBlocks.AUDIO_LOADER
    );

    public static final BlockEntityType<DishBlockEntity> DISH = Services.REGISTRY.registerBlockEntity(
            DishBlockEntity::new, id("dish"), SimpleRadioBlocks.DISH
    );

    public static final BlockEntityType<DishArrayBlockEntity> DISH_ARRAY = Services.REGISTRY.registerBlockEntity(
            DishArrayBlockEntity::new, id("dish_array"), SimpleRadioBlocks.DISH_ARRAY
    );

    public static final BlockEntityType<RelayBlockEntity> RELAY = Services.REGISTRY.registerBlockEntity(
            RelayBlockEntity::new, id("relay"), SimpleRadioBlocks.RELAY
    );

    public static final BlockEntityType<DistressBeaconBlockEntity> DISTRESS_BEACON = Services.REGISTRY.registerBlockEntity(
            DistressBeaconBlockEntity::new, id("distress_beacon"), SimpleRadioBlocks.DISTRESS_BEACON
    );

    public static final BlockEntityType<AnnouncerBlockEntity> ANNOUNCER = Services.REGISTRY.registerBlockEntity(
            AnnouncerBlockEntity::new, id("announcer"), SimpleRadioBlocks.ANNOUNCER
    );
    public static final BlockEntityType<IntercomBlockEntity> INTERCOM = Services.REGISTRY.registerBlockEntity(
            IntercomBlockEntity::new, id("intercom"), SimpleRadioBlocks.INTERCOM
    );

    public static final BlockEntityType<InsulatorBlockEntity> INSULATOR = Services.REGISTRY.registerBlockEntity(
            InsulatorBlockEntity::new, id("socket"), SimpleRadioBlocks.INSULATOR
    );

    public static final BlockEntityType<FrequencerBlockEntity> FREQUENCER = Services.REGISTRY.registerBlockEntity(
            FrequencerBlockEntity::new, id("frequencer"), SimpleRadioBlocks.FREQUENCER
    );

    public static void load() {}
}
