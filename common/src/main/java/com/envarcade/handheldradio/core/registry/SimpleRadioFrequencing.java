package com.envarcade.handheldradio.core.registry;

import com.envarcade.handheldradio.CommonSimpleRadio;
import com.envarcade.handheldradio.SimpleRadioLibrary;
import com.envarcade.handheldradio.central.FrequencingType;

public class SimpleRadioFrequencing {
    public static FrequencingType WALKIE_TALKIE = FrequencingRegistry.register(
            CommonSimpleRadio.id("walkie_talkie"),
            FrequencingRegistry.fromConfig(SimpleRadioLibrary.SERVER_CONFIG.walkie_talkie)
    );
    public static FrequencingType TRANSCEIVER = FrequencingRegistry.register(
            CommonSimpleRadio.id("transceiver"),
            FrequencingRegistry.fromConfig(SimpleRadioLibrary.SERVER_CONFIG.transceiver)
    );

    public static FrequencingType TRANSMITTER = FrequencingRegistry.register(
            CommonSimpleRadio.id("transmitter"),
            FrequencingRegistry.fromConfig(SimpleRadioLibrary.SERVER_CONFIG.transmitter)
    );
    public static FrequencingType RECEIVER = FrequencingRegistry.register(
            CommonSimpleRadio.id("receiver"),
            FrequencingRegistry.fromConfig(SimpleRadioLibrary.SERVER_CONFIG.receiver)
    );

    public static FrequencingType AUDIO_LOADER = FrequencingRegistry.register(
            CommonSimpleRadio.id("audio_loader"),
            FrequencingRegistry.fromConfig(SimpleRadioLibrary.SERVER_CONFIG.audio_loader)
    );

    public static FrequencingType DISH = FrequencingRegistry.register(
            CommonSimpleRadio.id("dish"),
            FrequencingRegistry.fromConfig(SimpleRadioLibrary.SERVER_CONFIG.dish)
    );

    public static FrequencingType DISH_ARRAY = FrequencingRegistry.register(
            CommonSimpleRadio.id("dish_array"),
            FrequencingRegistry.fromConfig(SimpleRadioLibrary.SERVER_CONFIG.dish_array)
    );

    public static FrequencingType DISTRESS_BEACON = FrequencingRegistry.register(
            CommonSimpleRadio.id("distress_beacon"),
            FrequencingRegistry.fromConfig(SimpleRadioLibrary.SERVER_CONFIG.distress_beacon)
    );

    public static FrequencingType RELAY = FrequencingRegistry.register(
            CommonSimpleRadio.id("relay"),
            FrequencingRegistry.fromConfig(SimpleRadioLibrary.SERVER_CONFIG.relay)
    );

    public static FrequencingType RADIO = FrequencingRegistry.register(
            CommonSimpleRadio.id("radio"),
            FrequencingRegistry.fromConfig(SimpleRadioLibrary.SERVER_CONFIG.radio)
    );

    public static FrequencingType WIRE = FrequencingRegistry.register(
            CommonSimpleRadio.id("wire"),
            FrequencingRegistry.fromConfig(SimpleRadioLibrary.SERVER_CONFIG.wire)
    );

    public static void load() {}
}
