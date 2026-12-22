package com.envarcade.handheldradio.platform.services;

import com.envarcade.handheldradio.core.networking.CustomPacket;

public interface ClientNetworkingHelper {
    void sendToServer(CustomPacket packet);
}