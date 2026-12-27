package com.envarcade.handheldradio.radio;

import com.envarcade.handheldradio.CommonSimpleRadio;
import com.envarcade.handheldradio.core.central.Upgrades;
import com.envarcade.handheldradio.central.FrequencingType;
import com.envarcade.handheldradio.central.Frequency;
import com.envarcade.handheldradio.central.WorldlyPosition;
import com.envarcade.handheldradio.routers.Transmitter;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;

/**
 * A type of {@link RadioRouter} that accepts {@link RadioSource}s and transmits them along its connected {@link Frequency}.
 * <br>
 * <b>Does route further.</b>
 */
public class RadioTransmitter extends RadioRouter implements Transmitter {
    public int antennaPower = 0;
    public Frequency frequency;

    public FrequencingType frequencingType;

    /** Set on beacons, which dishes with nothing else to follow turn towards. */
    public boolean distress = false;

    protected RadioTransmitter(Frequency frequency, UUID id) {
        super(id);
        this.frequency(frequency);
    }
    protected RadioTransmitter(Frequency frequency) {
        this(frequency, UUID.randomUUID());
    }

    public RadioTransmitter(Frequency frequency, Entity owner) {
        this(frequency, owner, UUID.randomUUID());
    }
    public RadioTransmitter(Frequency frequency, Entity owner, UUID uuid) {
        this(frequency, uuid);
        this.owner = owner;
    }
    public RadioTransmitter(Frequency frequency, WorldlyPosition location) {
        this(frequency, location, UUID.randomUUID());
    }
    public RadioTransmitter(Frequency frequency, WorldlyPosition location, UUID uuid) {
        this(frequency, uuid);
        this.position = location;
    }

    @Override
    public int getAntennaPower() {
        return antennaPower;
    }
    @Override
    public float getPower(Frequency.Modulation modulation) {
        int baseTransmissionPower = frequencingType.getTransmissionPower(modulation);

        float power = baseTransmissionPower + (antennaPower * frequencingType.antennaAptitude);
        return power * Upgrades.rangeMultiplier(upgrades);
    }

    /**
     * Transmission power towards a particular place. The counterpart of {@link RadioReceiver#getPower(WorldlyPosition)},
     * for transmitters that are aimed.
     *
     * @param to where the transmission is going, which may be null
     */
    public float getPower(Frequency.Modulation modulation, @Nullable WorldlyPosition to) {
        return getPower(modulation);
    }
    @Override
    public FrequencingType getFrequencingType() {
        return frequencingType;
    }

    @Override
    public RadioTransmitter frequency(Frequency frequency) {
        CommonSimpleRadio.info(frequency);

        if (this.frequency != null) {
            this.frequency.removeTransmitter(this);
        }

        this.frequency = frequency;
        this.routers = (List) this.frequency.getReceivers();
        return this;
    }

    public RadioTransmitter frequencingType(FrequencingType type) {
        this.frequencingType = type;
        return this;
    }

    @Nullable
    @Override
    public Frequency getFrequency() {
        return frequency;
    }

    @Override
    public boolean shouldRouteTo(RadioSource source, RadioRouter destination) {
        if (destination instanceof RadioReceiver receiver) {
            if (source.willShort(receiver)) return false;

            FrequencingType type = source.frequencingType == -1 ? this.frequencingType : source.getFrequencingType();

            WorldlyPosition fromPos = this.getLocation();
            WorldlyPosition toPos = receiver.getLocation();
            double transmissionPower = source.frequencingType == -1 ? this.getPower(this.frequency.getModulation(), toPos) : source.transmissionPower;

            RadioPath path = RadioPath.between(fromPos, toPos);
            if (path == null) return false;

            // Mirror the environmental modifier applied in RadioSource#travel. Without this the routing gate would
            // reject transmissions that clear high air makes viable, and admit ones that weather has already killed.
            double base = type.transmissionDiminishment + path.interference(this.frequency.getModulation());
            double diminishment = Math.max(0d, base + EnvironmentalInterference.modify(fromPos, toPos, base, this.frequency.getModulation()));

            return transmissionPower >= path.distanceTo(receiver, fromPos) * diminishment;
        }

        return super.shouldRouteTo(source, destination);
    }

    @Override
    public RadioSource prepareSource(RadioSource source, RadioRouter destination) {
        if (source.frequencingType == -1) {
            float transmissionPower = getPower(frequency.getModulation(), destination.getLocation());

            source.frequencingType = this.frequencingType.id;
            source.transmissionCap = transmissionPower;
            source.addPower(transmissionPower);

            //CommonSimpleRadio.info("transmitting at {}", source.transmissionPower);
        }
        // Something scrambled already stays as it is, which is how a relay passes on what it cannot understand.
        if (source.cipher == null) source.cipher = this.cipher;
        return super.prepareSource(source, destination);
    }

    @Override
    public void take(Source source) {
        if (!this.active) return;
        if (acceptCriteria != null && !acceptCriteria.test(source)) return;

        this.route(source, router -> {
            return source.getOwner() == null || !source.getOwner().equals(router.reference);
        });
    }
}
