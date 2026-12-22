package com.envarcade.handheldradio.platform;

import com.envarcade.handheldradio.CompatCore;
import com.envarcade.handheldradio.central.WorldlyPosition;
import com.envarcade.handheldradio.platform.services.ClientCompatPlatform;
import com.envarcade.handheldradio.routers.Router;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.AudioStream;
import org.joml.Quaternionf;

import java.util.concurrent.CompletableFuture;

public class FabricClientCompatPlatform implements ClientCompatPlatform {
    @Override
    public CompletableFuture<AudioStream> makeSubstream(SoundInstance sound) {
        return ClientCompatPlatform.super.makeSubstream(sound);
    }

    @Override
    public SoundInstance makeSound(Router router, String soundString, float volume, float pitch, float severity, float offset, long seed) {
        return null;
    }

    @Override
    public WorldlyPosition modifyPosition(WorldlyPosition position) {

        // ---- Valkyrien Skies ---- \\
        if (CompatCore.VALKYRIEN_SKIES.enabled) {
        }

        return position;
    }

    @Override
    public Quaternionf modifyRotation(WorldlyPosition position, Quaternionf rotation) {

        // ---- Valkyrien Skies ---- \\
        if (CompatCore.VALKYRIEN_SKIES.enabled) {
        }

        return rotation;
    }
}
