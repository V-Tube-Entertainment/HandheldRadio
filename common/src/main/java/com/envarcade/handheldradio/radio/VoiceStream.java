package com.envarcade.handheldradio.radio;

import com.envarcade.handheldradio.SimpleRadioLibrary;
import com.envarcade.handheldradio.radio.effects.AudioEffect;
import com.envarcade.handheldradio.radio.effects.BaseAudioEffect;
import de.maxhenkel.voicechat.api.audiochannel.AudioPlayer;
import de.maxhenkel.voicechat.api.audiochannel.LocationalAudioChannel;
import de.maxhenkel.voicechat.api.opus.OpusDecoder;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * One voice coming out of one {@link RadioSpeaker}.
 *
 * <p>Audio comes in on the server thread, and is taken out a frame at a time, every 20 milliseconds, by the thread that
 * plays it. Anything that puts more than one frame in for each of those therefore slows the voice down, so whatever
 * arrives by more than one route, such as directly and through a relay, is only let in once.
 */
public class VoiceStream implements Supplier<short[]> {
    private static final int FRAME_SIZE = 960;
    /** How many frames may be missing in a row before this is taken to be the end, rather than a hiccup. */
    private static final int PATIENCE = 10;
    /** How many frames somebody talking may fall behind, before some are left out to catch up. */
    private static final int BACKLOG = 15;
    /** For how long a frame is recognised, which has to cover the slowest route it may take. */
    private static final long MEMORY = 3_000_000_000L, IDLE = 30_000_000_000L;

    private static final class Frame {
        private final byte[] data;
        private final short[] audio;
        private final long time;
        private float severity, volume;
        private boolean scrambled;

        private Frame(byte[] data, short[] audio, long time) {
            this.data = data;
            this.audio = audio;
            this.time = time;
        }

        private void arrive(float severity, float volume, boolean scrambled) {
            this.severity = severity;
            this.volume = volume;
            this.scrambled = scrambled;
        }

        private boolean isWorseThan(float severity, float volume, boolean scrambled) {
            if (this.scrambled != scrambled) return this.scrambled;
            return severity < this.severity || severity == this.severity && volume > this.volume;
        }
    }

    private final OpusDecoder decoder = CommonRadioPlugin.serverApi.createDecoder();
    private final AudioEffect effect = new BaseAudioEffect();
    private final Deque<Frame> queue = new ArrayDeque<>(), recent = new ArrayDeque<>();

    /** Who is talking. Only a player if this came from a microphone. */
    public final UUID voice;

    @Nullable
    private LocationalAudioChannel channel;
    @Nullable
    private AudioPlayer player;

    private boolean playing, ended;
    private int lead, missed;
    private long lastHeard = System.nanoTime();

    public VoiceStream(UUID voice) {
        this.voice = voice;
    }

    /**
     * @param live whether somebody is saying this right now, in which case keeping up matters more than completeness
     * @return the audio, or null if this has been heard before. In that case the better of the two is kept.
     */
    public synchronized short @Nullable [] offer(byte[] data, float severity, float volume, boolean scrambled, boolean live) {
        long now = System.nanoTime();
        lastHeard = now;
        while (!recent.isEmpty() && now - recent.peek().time > MEMORY) recent.poll();

        // Copies of a source share its data, whichever way they went.
        for (Frame frame : recent) {
            if (frame.data != data) continue;
            if (frame.isWorseThan(severity, volume, scrambled)) frame.arrive(severity, volume, scrambled);
            return null;
        }

        Frame frame = new Frame(data, decoder.decode(data), now);
        frame.arrive(severity, volume, scrambled);
        recent.add(frame);

        // Silence is part of a sentence, but not the start of one.
        if (playing || CommonRadioPlugin.isAudioValid(frame.audio)) {
            ended = false;
            queue.add(frame);
            if (live && queue.size() > BACKLOG) queue.poll();
        }
        return frame.audio;
    }

    /** Marks the end of a sentence. What has been said until here is still played. */
    public synchronized void finish() {
        decoder.resetState();
        ended = true;
    }

    /** @return whether there is something to play, and nothing playing it yet. */
    public synchronized boolean start() {
        if (playing || queue.isEmpty()) return false;

        playing = true;
        player = null; // one that is only just stopping has no more say in this
        missed = 0;
        lead = SimpleRadioLibrary.SERVER_CONFIG.frequency.packetBuffer;
        return true;
    }

    public void play(LocationalAudioChannel channel) {
        AudioPlayer player = CommonRadioPlugin.serverApi.createAudioPlayer(channel, CommonRadioPlugin.serverApi.createEncoder(), this);
        synchronized (this) {
            this.channel = channel;
            this.player = player;
        }
        player.setOnStopped(() -> {
            synchronized (this) {
                if (this.player != player) return; // already playing again
                this.playing = false;
                this.player = null;
                this.channel = null;
            }
        });
        player.startPlaying();
    }

    /** @return the next 20 milliseconds, or null at the end. */
    @Override
    public synchronized short[] get() {
        if (lead > 0) {
            lead--;
            return new short[FRAME_SIZE];
        }

        Frame frame = queue.poll();
        if (frame == null) {
            if (!ended && missed++ < PATIENCE) return new short[FRAME_SIZE];
            playing = false;
            return null;
        }
        missed = 0;

        short[] audio = frame.audio.clone();
        if (frame.scrambled) RadioSpeaker.scramble(audio);
        effect.severity = frame.severity;
        effect.volume = frame.volume;
        return effect.apply(audio);
    }

    @Nullable
    public synchronized LocationalAudioChannel getChannel() {
        return channel;
    }

    public synchronized boolean isIdle() {
        return !playing && System.nanoTime() - lastHeard > IDLE;
    }

    public synchronized void close() {
        queue.clear();
        if (player != null) player.stopPlaying();
        decoder.close();
    }
}
