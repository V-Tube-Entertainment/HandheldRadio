package com.envarcade.handheldradio.core;

import com.envarcade.handheldradio.central.RouterHolder;
import com.envarcade.handheldradio.central.WorldlyPosition;
import com.envarcade.handheldradio.routers.Listener;

import java.util.Map;

public interface Listeners extends RouterHolder<Listener> {
    Map<Float, Listener> getAt(WorldlyPosition at);
}
