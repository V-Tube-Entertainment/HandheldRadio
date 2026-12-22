package com.envarcade.handheldradio.client;

import com.envarcade.handheldradio.CompatCore;
import com.envarcade.handheldradio.central.WorldlyPosition;
import com.envarcade.handheldradio.compat.sable.ClientSableCompat;
import com.envarcade.handheldradio.compat.sable.CommonSableCompat;
import com.envarcade.handheldradio.platform.ClientServices;
import com.envarcade.handheldradio.platform.Services;
import net.minecraft.world.entity.Entity;
import org.joml.Quaternionf;

public class ClientCompat {
    public static WorldlyPosition modifyPosition(WorldlyPosition position) {

        if (CompatCore.SABLE.enabled) {
            WorldlyPosition newPosition = ClientSableCompat.modifyPosition(position);
            if (newPosition != null) return newPosition;
        }

        return ClientServices.COMPAT.modifyPosition(position);
    }

    public static WorldlyPosition modifyPosition(Entity entity, WorldlyPosition position) {

        if (CompatCore.SABLE.enabled) {
            WorldlyPosition newPosition = ClientSableCompat.modifyPosition(entity, position);
            if (newPosition != null) return newPosition;
        }

        return ClientServices.COMPAT.modifyPosition(position);
    }

    public static Quaternionf modifyRotation(WorldlyPosition position, Quaternionf rotation) {

        if (CompatCore.SABLE.enabled) {
            Quaternionf newRotation = ClientSableCompat.modifyRotation(position, rotation);
            if (newRotation != null) return newRotation;
        }

        return ClientServices.COMPAT.modifyRotation(position, rotation);
    }
}
