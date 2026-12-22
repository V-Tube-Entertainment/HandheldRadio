package com.envarcade.handheldradio.compat;

import com.envarcade.handheldradio.central.Socket;
import com.envarcade.handheldradio.compat.cc.SocketPeripheral;
import dan200.computercraft.api.peripheral.PeripheralLookup;

public class CCCompat {
    public static void postInitialize() {
        PeripheralLookup.get().registerFallback(((level, blockPos, blockState, blockEntity, direction) -> {
            if (blockEntity instanceof Socket) {
                return new SocketPeripheral<>(blockEntity);
            }
            return null;
        }));
    }
}
