package com.envarcade.handheldradio.platform;

import com.envarcade.handheldradio.CompatCore;
import com.envarcade.handheldradio.central.WorldlyPosition;
import com.envarcade.handheldradio.compat.ClientEtchedCompat;
import com.envarcade.handheldradio.platform.services.ClientCompatPlatform;
import com.envarcade.handheldradio.routers.Router;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.AudioStream;
import org.joml.Quaternionf;

import java.util.concurrent.CompletableFuture;

public class NeoForgeClientCompatPlatform implements ClientCompatPlatform {
    /** Blocks away a streamed record stays audible; matches vanilla jukebox reach. */
    private static final int ATTENUATION = 64;

    @Override
    public CompletableFuture<AudioStream> makeSubstream(SoundInstance sound) {
        if (CompatCore.ETCHED.isLoaded && CompatCore.ETCHED.enabled) {
            CompletableFuture<AudioStream> stream = ClientEtchedCompat.makeSubstream(sound);
            if (stream != null) return stream;
        }

        return ClientCompatPlatform.super.makeSubstream(sound);
    }

    @Override
    public SoundInstance makeSound(Router router, String soundString, float volume, float pitch, float severity, float offset, long seed) {
        if (CompatCore.ETCHED.isLoaded && CompatCore.ETCHED.enabled) {
            SoundInstance instance = ClientEtchedCompat.makeSound(router, soundString, volume, ATTENUATION);
            if (instance != null) return instance;
        }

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
