package com.envarcade.handheldradio.radio;

import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * One station of an intercom. What is said at one that is switched on comes out of every other on the same vehicle, and
 * nowhere else. There is no frequency involved, so there is nothing to tune in to or to interfere with it.
 */
public class Intercom {
    private static final Set<Intercom> CONNECTED = ConcurrentHashMap.newKeySet();

    public final RadioListener listener;
    public final RadioSpeaker speaker;

    /** Whether this one passes on what it hears. All of them speak either way. */
    public boolean talking;

    /** What this is aboard. One that is not aboard anything stays silent. */
    @Nullable
    public UUID vehicle;

    private Intercom(RadioListener listener, RadioSpeaker speaker) {
        this.listener = listener;
        this.speaker = speaker;
    }

    public static Intercom connect(RadioListener listener, RadioSpeaker speaker) {
        CONNECTED.removeIf(intercom -> !intercom.isValid());

        Intercom intercom = new Intercom(listener, speaker);
        listener.transformer(source -> {
            intercom.hear((RadioSource) source);
            return null;
        });
        CONNECTED.add(intercom);
        return intercom;
    }

    public void disconnect() {
        CONNECTED.remove(this);
        listener.invalidate();
        speaker.invalidate();
    }

    public boolean isValid() {
        return CONNECTED.contains(this) && listener.isValid() && speaker.isValid();
    }

    /** Voices only: the noises of a vehicle would drown out everything else. */
    private void hear(RadioSource source) {
        if (!talking || vehicle == null || source.getData() == null) return;

        listener.compileActivity(source);

        // Somebody between two stations is heard by both. Those are separate streams, and must not be mixed up.
        UUID station = listener.getReference(), voice = source.getOwner();
        UUID stream = new UUID(voice.getMostSignificantBits() ^ station.getMostSignificantBits(), voice.getLeastSignificantBits() ^ station.getLeastSignificantBits());

        Level level = listener.getLocation().level;
        for (Intercom other : CONNECTED) {
            if (other == this || !vehicle.equals(other.vehicle) || !other.isValid() || other.speaker.getLocation().level != level) continue;

            RadioSource copy = source.copy();
            copy.activity = source.activity;
            copy.owner = stream;
            other.speaker.accept(copy);
        }
    }
}
