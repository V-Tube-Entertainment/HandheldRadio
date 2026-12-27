package com.envarcade.handheldradio.radio;

import com.envarcade.handheldradio.CompatCore;
import com.envarcade.handheldradio.SimpleRadioLibrary;
import com.envarcade.handheldradio.central.Frequency;
import com.envarcade.handheldradio.central.WorldlyPosition;
import org.jetbrains.annotations.Nullable;

/**
 * What lies between two radios. Everything that asks whether, or how well, one can be heard by the other goes by this,
 * so that those always agree.
 *
 * @param distance blocks in between
 * @param orbital  whether that is the distance between two worlds, or two ships in space
 * @param foreign  whether this leads to another dimension whose real distance is unknown
 */
public record RadioPath(double distance, boolean orbital, boolean foreign) {
    /** @return the path between two places, or null if radio does not get from one to the other at all. */
    @Nullable
    public static RadioPath between(WorldlyPosition from, WorldlyPosition to) {
        Double orbital = CompatCore.orbitalDistance(from, to);
        if (orbital != null) return new RadioPath(orbital, true, false);
        if (from.level == to.level) return new RadioPath(from.distance(to), false, false);

        return SimpleRadioLibrary.SERVER_CONFIG.frequency.crossDimensional ? new RadioPath(from.distance(to), false, true) : null;
    }

    /** @return the extra power lost per block for leading to another dimension. */
    public double interference(Frequency.Modulation modulation) {
        if (!foreign) return 0;
        double interference = SimpleRadioLibrary.SERVER_CONFIG.frequency.dimensionalInterference;
        return modulation == Frequency.Modulation.FREQUENCY ? interference : interference / 2;
    }

    /** @return how many blocks are left to cover once the receiver has done its part. */
    public double distanceTo(RadioReceiver receiver, WorldlyPosition from) {
        int floor = receiver.frequencingType.receptionFloor;
        return distance <= floor ? distance : Math.max(floor, distance - receiver.getPower(from));
    }
}
