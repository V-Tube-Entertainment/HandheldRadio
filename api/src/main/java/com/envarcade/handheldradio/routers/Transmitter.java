package com.envarcade.handheldradio.routers;

import com.envarcade.handheldradio.central.FrequencingType;
import com.envarcade.handheldradio.central.Frequency;

public interface Transmitter extends Router {

    int getAntennaPower();
    float getPower(Frequency.Modulation modulation);
    FrequencingType getFrequencingType();

    Transmitter frequency(Frequency frequency);
    Transmitter frequencingType(FrequencingType type);
}
