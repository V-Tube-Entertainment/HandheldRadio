package com.envarcade.handheldradio.platform;

import com.envarcade.handheldradio.core.networking.CustomPacket;
import com.envarcade.handheldradio.platform.services.ClientNetworkingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

public class FabricClientNetworkingHelper implements ClientNetworkingHelper {
    @Override
    public void sendToServer(CustomPacket packet) {
        ClientPlayNetworking.send(packet);
    }
}
