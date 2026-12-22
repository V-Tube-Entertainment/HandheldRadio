package com.envarcade.handheldradio.central;

import com.envarcade.handheldradio.ServerSimpleRadioApi;

import java.util.UUID;

public interface Auricular {
    static boolean validateLocation(WorldlyPosition position, Class<?> clazz, UUID reference) {
        return ServerSimpleRadioApi.getInstance().verifyLocationCollection(position, clazz);
    }
}
