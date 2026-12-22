package com.envarcade.handheldradio.routers;

import com.envarcade.handheldradio.central.FrequencingType;
import com.envarcade.handheldradio.central.Frequency;

public interface Receiver extends Router {

    int getAntennaPower();
    float getPower();
    FrequencingType getFrequencingType();

    Receiver frequency(Frequency frequency);
    Receiver frequencingType(FrequencingType type);
}
