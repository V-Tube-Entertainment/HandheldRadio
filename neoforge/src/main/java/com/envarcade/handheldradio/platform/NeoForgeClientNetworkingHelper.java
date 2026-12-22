package com.envarcade.handheldradio.platform;

import com.envarcade.handheldradio.core.networking.CustomPacket;
import com.envarcade.handheldradio.platform.services.ClientNetworkingHelper;
import net.minecraft.client.Minecraft;

public class NeoForgeClientNetworkingHelper implements ClientNetworkingHelper {
    @Override
    public void sendToServer(CustomPacket packet) {
        if (Minecraft.getInstance().getConnection() != null) {
            Minecraft.getInstance().getConnection().send(packet);
        }
    }
}
