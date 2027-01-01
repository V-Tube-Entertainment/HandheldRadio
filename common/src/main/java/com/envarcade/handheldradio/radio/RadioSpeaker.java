package com.envarcade.handheldradio.radio;

import com.envarcade.handheldradio.CommonSimpleRadio;
import com.envarcade.handheldradio.CompatCore;
import com.envarcade.handheldradio.SimpleRadioApi;
import com.envarcade.handheldradio.SimpleRadioLibrary;
import com.envarcade.handheldradio.core.central.Upgrades;
import com.envarcade.handheldradio.central.WorldlyPosition;
import com.envarcade.handheldradio.core.networking.packets.ClientboundSpeakSoundPacket;
import com.envarcade.handheldradio.platform.Services;
import com.envarcade.handheldradio.routers.Speaker;
import de.maxhenkel.voicechat.api.audiochannel.LocationalAudioChannel;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.joml.Vector3f;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * A type of {@link RadioRouter} that accepts {@link RadioSource}s and emits them in-world.
 * <br>
 * Often serves as the end of the audio pipeline.
 * <br>
 * <b>Does not route further.</b>
 */
public class RadioSpeaker extends RadioRouter implements Speaker {
    /** Heard instead of any sound that is scrambled. */
    private static final String STATIC = "handheldradio:static";
    private static final Random NOISE = new Random();

    /** Everyone who can be heard, by who they are. Kept apart so that nobody has to listen to themselves. */
    private final Map<UUID, VoiceStream> voices = new ConcurrentHashMap<>();

    public String category;
    public float range = 8;

    public int speakingTime = 0;

    /** Last sound announced through this speaker, so a repeating broadcast is only logged once. */
    private String lastSpokenSound = null;

    protected RadioSpeaker(UUID id) {
        super(id);
    }
    protected RadioSpeaker() {
        this(UUID.randomUUID());
    }

    public RadioSpeaker(Entity owner) {
        this(owner, UUID.randomUUID());
    }
    public RadioSpeaker(Entity owner, UUID uuid) {
        this(uuid);
        this.owner = owner;

        SimpleRadioApi.registerRouterSided(this, owner.level().isClientSide(), null);
    }
    public RadioSpeaker(WorldlyPosition location) {
        this(location, UUID.randomUUID());
    }
    public RadioSpeaker(WorldlyPosition location, UUID uuid) {
        this(uuid);
        this.position = location;

        SimpleRadioApi.registerRouterSided(this, location.isClientSide(), null);
    }

    @Override
    public float getRange() {
        return range;
    }

    @Override
    public void setRange(float range) {
        this.range = range;
    }

    @Override
    public String getCategory() {
        return category;
    }

    @Override
    public void setCategory(String category) {
        this.category = category;
    }

    @Override
    public int getSpeakingTime() {
        return speakingTime;
    }

    @Override
    public void updateLocation(WorldlyPosition location) {
        super.updateLocation(location);

        for (VoiceStream voice : voices.values()) {
            LocationalAudioChannel channel = voice.getChannel();
            if (channel != null) channel.updateLocation(CommonRadioPlugin.serverApi.createPosition(location.x, location.y, location.z));
        }
    }

    @Override
    public void tick(int tickCount) {
        super.tick(tickCount);

        if (speakingTime > 0) speakingTime--;

        if (tickCount % 100 == 0) voices.values().removeIf(voice -> {
            if (!voice.isIdle()) return false;
            voice.close();
            return true;
        });
    }

    @Override
    public void take(Source source) {
        if (!this.active) return;
        if (acceptCriteria != null && !acceptCriteria.test(source)) return;
        super.take(source);
        speak(source);
    }

    public void speak(Source source) {
        RadioSource radioSource = (RadioSource) source;
        if (radioSource.data == null) this.compileActivity(source);

        // Severity calculation
        ServerLevel level = null;
        Vector3f position = null;
        if (this.position != null) {
            level = (ServerLevel) this.position.level;
            position = this.position.position();
        } else {
            level = (ServerLevel) owner.level();
            position = locationOf(owner).position();
        }
        if (level == null || position == null) return;

        if (level != radioSource.origin.level && RadioPath.between(radioSource.origin, getLocation()) == null) return;

        // A clarity module cleans up the signal at the point it is played back, so it uses this speaker's
        // upgrades rather than those of whatever transmitted it.
        float severity = (float) (radioSource.computeSeverity() * Upgrades.clarityMultiplier(upgrades));
        if (severity >= 100) return;

        // Parsing sound event
        if (radioSource.data == null) {
            if (radioSource.sound == null) return;

            // Only on change: a broadcast re-announces itself every second, and logging each one buries the log.
            // An empty sound is the stop marker rather than a track, so it is noted as such.
            if (!radioSource.sound.equals(lastSpokenSound)) {
                lastSpokenSound = radioSource.sound;

                if (radioSource.sound.isEmpty()) {
                    CommonSimpleRadio.info("Speaker {} stopped playing", this.getReference());
                } else {
                    CommonSimpleRadio.info(
                            "Speaker {} now playing '{}' at severity {}",
                            this.getReference(), radioSource.sound, severity
                    );
                }
            }

            for (ServerPlayer player : level.players()) {
                if (locationOf(player).position().distance(position) < 50) {
                    // An empty sound is the sign to stop, which has to get through either way.
                    boolean scrambled = radioSource.cipher != null && !radioSource.sound.isEmpty();
                    Services.NETWORKING.sendToPlayer(player, new ClientboundSpeakSoundPacket(
                            this.getReference(), scrambled ? STATIC : radioSource.sound,
                            radioSource.volume, scrambled ? 1 : radioSource.pitch, scrambled ? 0 : severity,
                            scrambled ? 0 : radioSource.offset, radioSource.seed
                    ));
                }
            }

            return;
        }

        VoiceStream voice = voices.computeIfAbsent(radioSource.getRealOwner(), VoiceStream::new);
        if (radioSource.data.length == 0) {
            voice.finish();
            return;
        }

        boolean live = level.getServer().getPlayerList().getPlayer(voice.voice) != null;
        short[] decoded = voice.offer(radioSource.data, severity, radioSource.volume, radioSource.cipher != null, live);
        if (decoded == null) return; // it got here another way as well
        this.compileActivity(source);

        // Loader-specific compat
        Services.COMPAT.onData(this, radioSource, decoded);

        // Common compat
        CompatCore.onData(this, radioSource, decoded);

        if (voice.start()) voice.play(createChannel(voice.voice));
    }

    /** Leaves nothing of the original but how long it is. */
    public static void scramble(short[] audio) {
        for (int i = 0; i < audio.length; i++) audio[i] = (short) (NOISE.nextGaussian() * 1200);
    }

    private LocationalAudioChannel createChannel(UUID voice) {
        // One of its own for each voice at each speaker, as those are played at the same time.
        UUID id = new UUID(
                voice.getMostSignificantBits() ^ reference.getMostSignificantBits(),
                voice.getLeastSignificantBits() ^ reference.getLeastSignificantBits()
        );

        // No extra centering here: WorldlyPosition.of(BlockPos) is already block-centered, and
        // updateLocation() above feeds the un-offset position every tick anyway.
        WorldlyPosition location = this.getLocation();
        LocationalAudioChannel channel = CommonRadioPlugin.serverApi.createLocationalAudioChannel(id,
                CommonRadioPlugin.serverApi.fromServerLevel(location.level),
                CommonRadioPlugin.serverApi.createPosition(location.x, location.y, location.z)
        );
        channel.setDistance(range);
        channel.setCategory(category);
        channel.setFilter(player -> isMeantFor(player.getUuid(), voice));
        return channel;
    }

    /** Nobody wants to hear themselves a moment later, whether from a friend's radio or a second one of their own. */
    public static boolean isMeantFor(UUID listener, UUID voice) {
        return !listener.equals(voice);
    }

    @Override
    public void invalidate() {
        voices.values().forEach(VoiceStream::close);
        voices.clear();

        super.invalidate();
    }
}
