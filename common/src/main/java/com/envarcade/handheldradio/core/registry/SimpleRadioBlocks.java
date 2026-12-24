package com.envarcade.handheldradio.core.registry;

import com.envarcade.handheldradio.core.registry.blocks.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.PushReaction;

import java.util.HashMap;

import static com.envarcade.handheldradio.CommonSimpleRadio.id;

public class SimpleRadioBlocks {
    public static final HashMap<ResourceLocation, Block> BLOCKS = new HashMap<>();

    public static RadiosmitherBlock RADIOSMITHER = (RadiosmitherBlock) register(id("radiosmither"), new RadiosmitherBlock(
            Block.Properties.of().strength(1.5F, 6.0F).sound(SoundType.DEEPSLATE).pushReaction(PushReaction.IGNORE)
    ));
    public static RadioBlock RADIO = (RadioBlock) register(id("radio"), new RadioBlock(
            Block.Properties.of().strength(1.0F, 6.0F).sound(SoundType.METAL).instabreak()
    ));
    public static SpeakerBlock SPEAKER = (SpeakerBlock) register(id("speaker"), new SpeakerBlock(
            Block.Properties.of().strength(1.0F, 6.0F).sound(SoundType.METAL)
    ));
    public static MicrophoneBlock MICROPHONE = (MicrophoneBlock) register(id("microphone"), new MicrophoneBlock(
            Block.Properties.of().strength(1.0F, 6.0F).sound(SoundType.METAL).instabreak()
    ));

    public static TransmitterBlock TRANSMITTER = (TransmitterBlock) register(id("transmitter"), new TransmitterBlock(
            Block.Properties.of().strength(1.0F, 6.0F).sound(SoundType.METAL)
    ));
    public static ReceiverBlock RECEIVER = (ReceiverBlock) register(id("receiver"), new ReceiverBlock(
            Block.Properties.of().strength(1.0F, 6.0F).sound(SoundType.METAL)
    ));

    public static AudioLoaderBlock AUDIO_LOADER = (AudioLoaderBlock) register(id("audio_loader"), new AudioLoaderBlock(
            Block.Properties.of().strength(1.5F, 6.0F).sound(SoundType.METAL)
    ));

    public static DishBlock DISH = (DishBlock) register(id("dish"), new DishBlock(
            Block.Properties.of().strength(1.5F, 6.0F).sound(SoundType.METAL).noOcclusion()
    ));

    public static DishArrayBlock DISH_ARRAY = (DishArrayBlock) register(id("dish_array"), new DishArrayBlock(
            Block.Properties.of().strength(1.5F, 6.0F).sound(SoundType.METAL).noOcclusion()
    ));
    public static DishPanelBlock DISH_PANEL = (DishPanelBlock) register(id("dish_panel"), new DishPanelBlock(
            Block.Properties.of().strength(1.0F, 6.0F).sound(SoundType.METAL).noOcclusion()
    ));

    public static RelayBlock RELAY = (RelayBlock) register(id("relay"), new RelayBlock(
            Block.Properties.of().strength(1.5F, 6.0F).sound(SoundType.METAL)
    ));

    public static DistressBeaconBlock DISTRESS_BEACON = (DistressBeaconBlock) register(id("distress_beacon"), new DistressBeaconBlock(
            Block.Properties.of().strength(1.0F, 6.0F).sound(SoundType.COPPER).noOcclusion()
                    .lightLevel(state -> state.getValue(DistressBeaconBlock.LIT) ? 9 : 0)
    ));

    public static AnnouncerBlock ANNOUNCER = (AnnouncerBlock) register(id("announcer"), new AnnouncerBlock(
            Block.Properties.of().strength(1.5F, 6.0F).sound(SoundType.COPPER)
    ));
    public static IntercomBlock INTERCOM = (IntercomBlock) register(id("intercom"), new IntercomBlock(
            Block.Properties.of().strength(1.0F, 6.0F).sound(SoundType.COPPER).noOcclusion()
    ));

    public static FrequencerBlock FREQUENCER = (FrequencerBlock) register(id("frequencer"), new FrequencerBlock(
            Block.Properties.of().strength(1.0F, 6.0F).sound(SoundType.METAL)
    ));

    public static AntennaBlock ANTENNA = (AntennaBlock) register(id("antenna"), new AntennaBlock(
            Block.Properties.of().strength(1.0F, 4.0F).sound(SoundType.METAL).instabreak()
    ));

    public static InsulatorBlock INSULATOR = (InsulatorBlock) register(id("insulator"), new InsulatorBlock(
            Block.Properties.of().strength(1.0F, 3.0F).sound(SoundType.WOOD).instabreak()
    ));

    private static Block register(ResourceLocation location, Block block) {
        BLOCKS.put(location, block);
        return block;
    }
}
