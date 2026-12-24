package com.envarcade.handheldradio.core.registry;

import com.codinglitch.lexiconfig.classes.LexiconPageData;
import com.envarcade.handheldradio.SimpleRadioLibrary;
import com.envarcade.handheldradio.core.central.ItemHolder;
import com.envarcade.handheldradio.core.registry.items.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Tiers;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

import static com.envarcade.handheldradio.CommonSimpleRadio.id;

public class SimpleRadioItems {
    public static final Map<ResourceLocation, ItemHolder<Item>> ITEMS = new LinkedHashMap<>();

    public static WireItem COPPER_WIRE = register(id("copper_wire"), new WireItem(new Item.Properties().stacksTo(16)));

    public static TransceiverItem TRANSCEIVER = register(id("transceiver"), new TransceiverItem(new Item.Properties().stacksTo(1)));
    public static WalkieTalkieItem WALKIE_TALKIE = register(id("walkie_talkie"), new WalkieTalkieItem(new Item.Properties().stacksTo(1)));
    public static WalkieTalkieItem SPUDDIE_TALKIE = register(id("spuddie_talkie"), new WalkieTalkieItem(new Item.Properties().stacksTo(1)));
    public static Item RADIOSMITHER = register(id("radiosmither"), new BlockItem(SimpleRadioBlocks.RADIOSMITHER, new Item.Properties()));
    public static RadioItem RADIO = register(id("radio"), new RadioItem(new Item.Properties().stacksTo(16)));
    public static SpeakerItem SPEAKER = register(id("speaker"), new SpeakerItem(new Item.Properties().stacksTo(16)));
    public static MicrophoneItem MICROPHONE = register(id("microphone"), new MicrophoneItem(new Item.Properties().stacksTo(16)));

    public static TransmitterItem TRANSMITTER = register(id("transmitter"), new TransmitterItem(new Item.Properties().stacksTo(16)));
    public static ReceiverItem RECEIVER = register(id("receiver"), new ReceiverItem(new Item.Properties().stacksTo(16)));

    public static AudioLoaderItem AUDIO_LOADER = register(id("audio_loader"), new AudioLoaderItem(new Item.Properties().stacksTo(16)));
    public static DishItem DISH = register(id("dish"), new DishItem(new Item.Properties().stacksTo(16)));
    public static DishArrayItem DISH_ARRAY = register(id("dish_array"), new DishArrayItem(new Item.Properties().stacksTo(16)));
    public static Item DISH_PANEL = register(id("dish_panel"), new BlockItem(SimpleRadioBlocks.DISH_PANEL, new Item.Properties()));
    public static RelayItem RELAY = register(id("relay"), new RelayItem(new Item.Properties().stacksTo(16)));

    public static DistressBeaconItem DISTRESS_BEACON = register(id("distress_beacon"), new DistressBeaconItem(new Item.Properties().stacksTo(16)));
    public static Item ANNOUNCER = register(id("announcer"), new BlockItem(SimpleRadioBlocks.ANNOUNCER, new Item.Properties()));
    public static Item INTERCOM = register(id("intercom"), new BlockItem(SimpleRadioBlocks.INTERCOM, new Item.Properties()));
    public static CipherKeyItem CIPHER_KEY = register(id("cipher_key"), new CipherKeyItem(new Item.Properties().stacksTo(1)));
    public static SignalMeterItem SIGNAL_METER = register(id("signal_meter"), new SignalMeterItem(new Item.Properties().stacksTo(1)));

    public static Item FREQUENCER = register(id("frequencer"), new BlockItem(SimpleRadioBlocks.FREQUENCER, new Item.Properties().stacksTo(1)), null);

    public static Item ANTENNA = register(id("antenna"), new BlockItem(SimpleRadioBlocks.ANTENNA, new Item.Properties().stacksTo(16)));
    public static Item INSULATOR = register(id("insulator"), new BlockItem(SimpleRadioBlocks.INSULATOR, new Item.Properties().stacksTo(16)));

    // ---- Modules ---- \\
    public static Item TRANSMITTING_MODULE = register(id("transmitting_module"), new Item(new Item.Properties()));
    public static Item RECEIVING_MODULE = register(id("receiving_module"), new Item(new Item.Properties()));
    public static Item SPEAKER_MODULE = register(id("speaker_module"), new Item(new Item.Properties()));
    public static Item LISTENER_MODULE = register(id("listener_module"), new Item(new Item.Properties()));

    // --- Upgrades --- \\
    // These sit in the creative tab: without it they are unobtainable outside of commands, which would leave the
    // whole upgrade system unreachable.
    public static ModuleItem IRON_MODULE = register(id("iron_module"), new ModuleItem(Tiers.IRON, new Item.Properties()));
    public static ModuleItem GOLD_MODULE = register(id("gold_module"), new ModuleItem(Tiers.GOLD, new Item.Properties()));
    public static ModuleItem DIAMOND_MODULE = register(id("diamond_module"), new ModuleItem(Tiers.DIAMOND, new Item.Properties()));
    public static ModuleItem NETHERITE_MODULE = register(id("netherite_module"), new ModuleItem(Tiers.NETHERITE, new Item.Properties()));

    public static void reload() {
        ITEMS.forEach((location, holder) -> {
            String path = location.getPath();
            Optional<LexiconPageData> configData = SimpleRadioLibrary.SERVER_CONFIG.getPage(path);
            if (configData.isPresent()) {
                holder.enabled = (boolean) configData.get().getEntry("enabled").orElse(false);
            }

            if (path.equals("dish_panel")) holder.enabled = SimpleRadioLibrary.SERVER_CONFIG.dish_array.enabled;

            if (path.equals("walkie_talkie") || path.equals("spuddie_talkie")) {
                LexiconPageData spudData = SimpleRadioLibrary.SERVER_CONFIG.getPage("walkie_talkie").orElse(null);
                //TODO mak this beter
                boolean enabled = (boolean) spudData.getEntry("enabled").orElse(false);
                boolean spudder = (boolean) spudData.getEntry("spuddieTalkie").orElse(false);
                holder.enabled = enabled && path.equals("spuddie_talkie") == spudder;
            }
        });
    }

    public static ItemHolder<Item> getByName(String name) {
        Optional<Map.Entry<ResourceLocation, ItemHolder<Item>>> optional = ITEMS.entrySet().stream().filter(entry -> entry.getKey().getPath().equals(name)).findFirst();
        return optional.map(Map.Entry::getValue).orElse(null);
    }

    private static <I extends Item> I register(ResourceLocation location, I item) {
        return register(location, item, SimpleRadioMenus.RADIO_TAB_LOCATION);
    }

    private static <I extends Item> I register(ResourceLocation location, I item, ResourceLocation tab) {
        ItemHolder<I> holder = ItemHolder.of(item, tab);
        ITEMS.put(location, (ItemHolder<Item>) holder);
        return item;
    }
}
