package com.envarcade.handheldradio.compat.cc;

import com.envarcade.handheldradio.central.Socket;
import com.envarcade.handheldradio.central.WorldlyPosition;
import com.envarcade.handheldradio.radio.Source;
import com.envarcade.handheldradio.routers.Router;
import dan200.computercraft.api.peripheral.IPeripheral;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;


public class CommonCCCompat { // thats a lot of Cs
    public static final Map<BlockEntity, SocketPeripheral<?>> SOCKET_PERIPHERALS = new ConcurrentHashMap<>();

    public static void putPeripheral(BlockEntity blockEntity, IPeripheral peripheral) {
        if (blockEntity instanceof Socket) {
            SOCKET_PERIPHERALS.put(blockEntity, (SocketPeripheral<?>) peripheral);
        }
    }

    public static void removePeripheral(BlockEntity blockEntity) {
        if (blockEntity instanceof Socket) {
            SOCKET_PERIPHERALS.remove(blockEntity);
        }
    }

    public static void acceptSource(Router router, Source source) {
        WorldlyPosition position = router.getPosition();
        if (position == null) return;

        BlockEntity blockEntity = position.getBlockEntity();
        if (blockEntity instanceof Socket) {
            SocketPeripheral<?> peripheral = SOCKET_PERIPHERALS.get(blockEntity);
            if (peripheral == null) return;

            peripheral.accept(router, source);
        }
    }
}
