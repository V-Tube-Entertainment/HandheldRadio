package com.envarcade.handheldradio.platform;

import com.envarcade.handheldradio.core.networking.CustomPacket;
import com.envarcade.handheldradio.platform.services.NetworkingHelper;
import net.minecraft.server.level.ServerPlayer;

public class NeoForgeNetworkingHelper implements NetworkingHelper {
    @Override
    public void sendToPlayer(ServerPlayer player, CustomPacket packet) {
        player.connection.send(packet);
    }
}