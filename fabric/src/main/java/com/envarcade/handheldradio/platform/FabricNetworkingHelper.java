package com.envarcade.handheldradio.platform;

import com.envarcade.handheldradio.core.networking.CustomPacket;
import com.envarcade.handheldradio.platform.services.NetworkingHelper;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;

public class FabricNetworkingHelper implements NetworkingHelper {
    @Override
    public void sendToPlayer(ServerPlayer player, CustomPacket packet) {
        ServerPlayNetworking.send(player, packet);
    }
}
