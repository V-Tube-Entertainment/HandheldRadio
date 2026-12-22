package com.envarcade.handheldradio.platform.services;

import com.envarcade.handheldradio.core.networking.CustomPacket;
import net.minecraft.server.level.ServerPlayer;

public interface NetworkingHelper {
    void sendToPlayer(ServerPlayer player, CustomPacket packet);
}