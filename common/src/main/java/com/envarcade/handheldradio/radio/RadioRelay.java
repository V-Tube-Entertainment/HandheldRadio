package com.envarcade.handheldradio.radio;

import com.envarcade.handheldradio.SimpleRadioLibrary;
import com.envarcade.handheldradio.central.Frequency;
import com.envarcade.handheldradio.central.WorldlyPosition;

import java.util.UUID;

/**
 * The transmitting half of a relay tower.
 *
 * <p>An ordinary {@link RadioTransmitter} only powers a source that has not been transmitted yet, so a signal
 * passing through one keeps whatever power it had left. A relay instead restores the signal to (a configurable
 * fraction of) its own full transmission power, which is what lets a chain of towers carry a transmission
 * further than any single transmitter could.
 *
 * <p>Loops are already prevented by {@link RadioSource#willShort(com.envarcade.handheldradio.routers.Router)},
 * which refuses to revisit a router this source has passed through. {@link RadioSource#relayHops} is a separate
 * guard against very long legal chains.
 */
public class RadioRelay extends RadioTransmitter {
    public RadioRelay(Frequency frequency, WorldlyPosition location, UUID id) {
        super(frequency, location, id);
    }

    /**
     * @return whether this relay is still willing to rebroadcast the source, given the configured hop limit.
     */
    public static boolean canRelay(RadioSource source) {
        int maxHops = SimpleRadioLibrary.SERVER_CONFIG.relay.maxHops;
        return maxHops < 0 || source.relayHops < maxHops;
    }

    @Override
    public boolean shouldRouteTo(RadioSource source, RadioRouter destination) {
        if (!canRelay(source)) return false;

        // Judged by what will be sent, not by what little was left of it on arrival.
        RadioSource restored = source.copy();
        restore(restored);
        return super.shouldRouteTo(restored, destination);
    }

    private void restore(RadioSource source) {
        float power = getPower(frequency.getModulation()) * SimpleRadioLibrary.SERVER_CONFIG.relay.restoration.floatValue();

        source.frequencingType = this.frequencingType.id;
        source.transmissionCap = power;
        source.setPower(power);
    }

    @Override
    public RadioSource prepareSource(RadioSource source, RadioRouter destination) {
        // Restore the signal before it travels onward. Done here rather than in take() so that each destination
        // is served a source at full strength, matching how route() re-prepares per destination.
        restore(source);

        return super.prepareSource(source, destination);
    }

    @Override
    public void take(Source source) {
        if (source instanceof RadioSource radioSource) {
            if (!canRelay(radioSource)) return;
            radioSource.relayHops++;
        }

        super.take(source);
    }
}
