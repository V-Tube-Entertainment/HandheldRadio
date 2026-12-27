package com.envarcade.handheldradio.radio;

import com.envarcade.handheldradio.central.Frequency;
import com.envarcade.handheldradio.central.FrequencingType;
import com.envarcade.handheldradio.central.WorldlyPosition;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;

/**
 * How well a transmission gets from one place to another. Found by sending a silent one along the same path as any
 * other, so that this always agrees with what is actually heard.
 *
 * @param strength    from 0, when nothing arrives, to 1, when it is as clear as it gets
 * @param distance    blocks in between, or -1 if that is unknown because the other end is in another dimension
 * @param environment how much more is lost along the way than in clear weather at ground level. May be negative
 * @param aim         how much of its power the transmitter has in this direction
 */
public record SignalReport(RadioTransmitter transmitter, float strength, double distance, float environment, float aim) {

    @Nullable
    public static SignalReport measure(RadioTransmitter transmitter, RadioReceiver receiver) {
        WorldlyPosition from = transmitter.getLocation(), to = receiver.getLocation();
        if (from == null || to == null || transmitter.frequencingType == null) return null;

        Frequency.Modulation modulation = transmitter.frequency.getModulation();
        FrequencingType type = transmitter.frequencingType;

        float strength = 0;
        RadioSource probe = new RadioSource(UUID.randomUUID(), from, "", 0);
        if (transmitter.shouldRouteTo(probe, receiver)) {
            float power = transmitter.prepareSource(probe, receiver).getPower();
            strength = Math.max(0, Math.min(1, power / Math.max(1, type.getDiminishThreshold(modulation))));
        }

        float environment = type.transmissionDiminishment == 0 ? 0 : (float) (
                EnvironmentalInterference.modify(from, to, type.transmissionDiminishment, modulation) / type.transmissionDiminishment
        );
        float full = transmitter.getPower(modulation);
        float aim = full == 0 ? 0 : transmitter.getPower(modulation, to) / full;
        RadioPath path = RadioPath.between(from, to);
        return new SignalReport(transmitter, strength, path == null || path.foreign() ? -1 : path.distance(), environment, aim);
    }

    /** @return the clearest transmission there is to be heard by this receiver, or null if nobody is transmitting. */
    @Nullable
    public static SignalReport strongest(RadioReceiver receiver) {
        SignalReport best = null;
        for (Object candidate : List.copyOf(receiver.frequency.getTransmitters())) {
            if (!(candidate instanceof RadioTransmitter transmitter) || !transmitter.isActive()) continue;
            if (transmitter.getReference().equals(receiver.getReference())) continue;

            SignalReport report = measure(transmitter, receiver);
            if (report != null && (best == null || report.strength > best.strength)) best = report;
        }
        return best;
    }

    public int percentage() {
        return Math.round(strength * 100);
    }

    /** @return the strength as redstone power, where anything that can be heard at all gives at least 1. */
    public static int redstone(@Nullable SignalReport report) {
        return report == null || report.strength <= 0 ? 0 : 1 + Math.round(report.strength * 14);
    }
}
