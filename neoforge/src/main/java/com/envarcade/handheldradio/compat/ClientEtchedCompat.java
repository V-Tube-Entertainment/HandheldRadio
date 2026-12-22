package com.envarcade.handheldradio.compat;

import com.envarcade.handheldradio.central.WorldlyPosition;
import com.envarcade.handheldradio.routers.Router;
import gg.moonflower.etched.api.record.TrackData;
import gg.moonflower.etched.api.sound.AbstractOnlineSoundInstance;
import gg.moonflower.etched.api.sound.OnlineRecordSoundInstance;
import gg.moonflower.etched.api.sound.source.AudioSource;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.AudioStream;
import org.jetbrains.annotations.Nullable;

import java.util.concurrent.CompletableFuture;

/**
 * Client-side half of the Etched integration: turning a URL carried over the radio back into audible sound.
 */
public class ClientEtchedCompat {
    /**
     * Builds a streaming sound instance for a URL arriving over the radio, positioned at the router playing it.
     *
     * @return null when the string is not a URL Etched can play, so the caller can fall through to other
     * compatibilities rather than swallowing the sound.
     */
    @Nullable
    public static SoundInstance makeSound(Router router, String soundString, float volume, int attenuation) {
        if (soundString == null || soundString.isEmpty()) return null;
        if (!TrackData.isValidURL(soundString)) return null;

        WorldlyPosition location = router.getLocation();
        if (location == null) return null;

        return new OnlineRecordSoundInstance(
                soundString,
                location.x, location.y, location.z,
                volume, attenuation,
                null,
                AudioSource.AudioFileType.BOTH
        );
    }

    /**
     * Etched's online sounds cannot be read out of the resource manager the way a bundled sound can, so they
     * supply their own stream. Anything else is left to the default handling.
     */
    @Nullable
    public static CompletableFuture<AudioStream> makeSubstream(SoundInstance sound) {
        if (!(sound instanceof AbstractOnlineSoundInstance online)) return null;

        return online.getStream(
                Minecraft.getInstance().getSoundManager().soundEngine.soundBuffers,
                sound.getSound(),
                sound.isLooping()
        );
    }
}
