package com.envarcade.handheldradio.core.central;

import com.envarcade.handheldradio.CommonSimpleRadio;
import com.envarcade.handheldradio.central.Frequency;
import com.envarcade.handheldradio.central.WorldlyPosition;
import com.envarcade.handheldradio.core.Frequencies;
import com.envarcade.handheldradio.radio.FrequenciesImpl;
import com.envarcade.handheldradio.radio.RadioManager;
import com.envarcade.handheldradio.radio.RadioReceiver;
import com.envarcade.handheldradio.radio.RadioTransmitter;
import com.envarcade.handheldradio.routers.Receiver;
import com.envarcade.handheldradio.routers.RouterContainer;
import com.envarcade.handheldradio.routers.Transmitter;
import net.minecraft.world.entity.Entity;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Predicate;

import static com.envarcade.handheldradio.radio.FrequenciesImpl.DEFAULT_FREQUENCY;

public class FrequencyChannel implements Frequency {


    public boolean isValid = true;

    private final Frequencies frequencies;
    public final Modulation modulation;
    public final String frequency;

    public final RouterContainer<Receiver> receivers;
    public final RouterContainer<Transmitter> transmitters;

    public FrequencyChannel(Frequencies frequencies, String frequency, Modulation modulation) {
        if (!frequencies.check(frequency)) {
            CommonSimpleRadio.warn("{} does not follow frequency pattern! Replacing with default pattern {}", frequency, DEFAULT_FREQUENCY);
            frequency = DEFAULT_FREQUENCY;
        }

        this.frequencies = frequencies;
        this.frequency = frequency;
        this.modulation = modulation;
        this.receivers = new RouterContainer<>();
        this.transmitters = new RouterContainer<>();

        frequencies.add(this);
    }

    @Override
    public String getFrequency() {
        return this.frequency;
    }

    @Override
    public Modulation getModulation() {
        return this.modulation;
    }

    @Override
    public int getIndex() {
        return FrequenciesImpl.getFrequencyIndex(this.frequency, this.modulation);
    }

    @Override
    public List<Receiver> getReceivers() {
        return this.receivers.getContent();
    }

    @Override
    public List<Transmitter> getTransmitters() {
        return this.transmitters.getContent();
    }

    /**
     * Puts this channel back in use. It is dropped once its last router leaves, but a block that is being moved may
     * already have loaded a reference to it by then, and has to be able to pick up where it left off.
     */
    private void revive() {
        this.isValid = true;
        frequencies.add(this);
    }

    //---- Receivers ----\\


    @Override
    public Receiver getReceiver(Predicate<Receiver> filter) {
        Optional<Receiver> result = receivers.getContent().stream().filter(filter).findFirst();
        return result.orElse(null);
    }
    @Override
    public Receiver getReceiver(WorldlyPosition location) {
        return getReceiver(receiver -> location.equals(receiver.getLocation()));
    }
    @Override
    public Receiver getReceiver(Entity owner) {
        return getReceiver(receiver -> owner.equals(receiver.getOwner()));
    }
    @Override
    public Receiver getReceiver(UUID id) {
        return getReceiver(receiver -> id.equals(receiver.getReference()));
    }

    @Override
    public void registerReceiver(Receiver receiver) {
        receivers.add(receiver);
        revive();
    }

    @Override
    public Receiver addReceiver(Receiver receiver) {
        boolean isClient = false;
        if (receiver.getPosition() != null) isClient = receiver.getPosition().isClientSide();
        else if (receiver.getOwner() != null) isClient = receiver.getOwner().level().isClientSide;

        RadioManager.registerRouterSided(receiver, isClient, this);

        CommonSimpleRadio.info("Added receiver {} to frequency {}", receiver.getReference(), this.frequency);
        return receiver;
    }

    @Override
    public Receiver tryAddReceiver(UUID id, WorldlyPosition location) {
        boolean isClient = location.isClientSide();

        //Receiver receiver = null;isClient ? ClientRadioManager.getReceiver(location) : getReceiver(location);
        //if (receiver == null)
        Receiver receiver = getReceiver(id);

        if (receiver == null)
            return addReceiver(id, location);

        //CommonSimpleRadio.info("Failed to add receiver {} to frequency {} as they already exist", id, this.frequency);
        return receiver;
    }
    @Override
    public Receiver addReceiver(UUID id, WorldlyPosition location) {
        return addReceiver(new RadioReceiver(this, location, id));
    }

    @Override
    public Receiver tryAddReceiver(UUID id, Entity entity) {
        boolean isClient = entity.level().isClientSide;

        //Receiver receiver = getReceiver(entity);
        //if (receiver == null)
        Receiver receiver = getReceiver(id);

        if (receiver == null)
            return addReceiver(id, entity);

        //CommonSimpleRadio.info("Failed to add receiver {} to frequency {} as they already exist", id, this.frequency);
        return receiver;
    }
    @Override
    public Receiver addReceiver(UUID id, Entity entity) {
        return addReceiver(new RadioReceiver(this, entity, id));
    }

    @Override
    public Receiver removeReceiver(Predicate<Receiver> criteria) {
        Optional<Receiver> first = receivers.stream()
                .filter(criteria)
                .findFirst();

        receivers.removeIf(criteria);
        if (!this.validate()) frequencies.remove(this);

        return first.orElse(null);
    }
    @Override
    public Receiver removeReceiver(Receiver receiver) {
        return removeReceiver(receiver::equals);
    }
    @Override
    public Receiver removeReceiver(Entity owner) {
        return removeReceiver(receiver -> owner.equals(receiver.getOwner()));
    }
    @Override
    public Receiver removeReceiver(WorldlyPosition location) {
        return removeReceiver(receiver -> location.equals(receiver.getPosition()));
    }
    @Override
    public Receiver removeReceiver(UUID id) {
        return removeReceiver(receiver -> id.equals(receiver.getReference()));
    }

    //---- Transmitters ----\\

    @Override
    public Transmitter getTransmitter(Predicate<Transmitter> filter) {
        Optional<Transmitter> result = transmitters.getContent().stream().filter(filter).findFirst();
        return result.orElse(null);
    }
    @Override
    public Transmitter getTransmitter(WorldlyPosition location) {
        return getTransmitter(transmitter -> location.equals(transmitter.getPosition()));
    }
    @Override
    public Transmitter getTransmitter(Entity owner) {
        return getTransmitter(transmitter -> owner.equals(transmitter.getOwner()));
    }
    @Override
    public Transmitter getTransmitter(UUID id) {
        return getTransmitter(transmitter -> id.equals(transmitter.getReference()));
    }

    @Override
    public void registerTransmitter(Transmitter transmitter) {
        transmitters.add(transmitter);
        revive();
    }

    @Override
    public Transmitter addTransmitter(Transmitter transmitter) {
        boolean isClient = false;
        if (transmitter.getPosition() != null) isClient = transmitter.getPosition().isClientSide();
        else if (transmitter.getOwner() != null) isClient = transmitter.getOwner().level().isClientSide;

        RadioManager.registerRouterSided(transmitter, isClient, this);

        CommonSimpleRadio.debug("Added transmitter {} to frequency {}", transmitter.getReference(), this.frequency);
        return transmitter;
    }

    @Override
    public Transmitter tryAddTransmitter(UUID id, WorldlyPosition location) {
        boolean isClient = location.isClientSide();

        //Transmitter transmitter = isClient ? ClientRadioManager.getTransmitter(location) : getTransmitter(location);
        //if (transmitter == null)
        Transmitter transmitter = getTransmitter(id);

        if (transmitter == null)
            return addTransmitter(id, location);

        //CommonSimpleRadio.info("Failed to add transmitter {} to frequency {} as they already exist", id, this.frequency);
        return transmitter;
    }
    @Override
    public Transmitter addTransmitter(UUID id, WorldlyPosition location) {
        return addTransmitter(new RadioTransmitter(this, location, id));
    }

    @Override
    public Transmitter tryAddTransmitter(UUID id, Entity entity) {
        boolean isClient = entity.level().isClientSide;

        //Transmitter transmitter = getTransmitter(entity);
        //if (transmitter == null)
        Transmitter transmitter = getTransmitter(id);

        if (transmitter == null)
            return addTransmitter(id, entity);

        //CommonSimpleRadio.info("Failed to add transmitter {} to frequency {} as they already exist", id, this.frequency);
        return transmitter;
    }
    @Override
    public Transmitter addTransmitter(UUID id, Entity entity) {
        return addTransmitter(new RadioTransmitter(this, entity, id));
    }

    @Override
    public Transmitter removeTransmitter(Predicate<Transmitter> criteria) {
        Optional<Transmitter> first = transmitters.stream()
                .filter(criteria)
                .findFirst();

        transmitters.removeIf(criteria);
        if (!this.validate()) frequencies.remove(this);

        return first.orElse(null);
    }
    @Override
    public Transmitter removeTransmitter(Transmitter transmitter) {
        return removeTransmitter(transmitter::equals);
    }
    @Override
    public Transmitter removeTransmitter(Entity owner) {
        return removeTransmitter(transmitter -> owner.equals(transmitter.getOwner()));
    }
    @Override
    public Transmitter removeTransmitter(WorldlyPosition location) {
        return removeTransmitter(transmitter -> location.equals(transmitter.getPosition()));
    }
    @Override
    public Transmitter removeTransmitter(UUID id) {
        return removeTransmitter(transmitter -> id.equals(transmitter.getReference()));
    }

    public void serverTick(int tickCount) {
        for (Transmitter transmitter : transmitters) {
            ((RadioTransmitter) transmitter).tick(tickCount);
        }
        for (Receiver receiver : receivers) {
            ((RadioReceiver) receiver).tick(tickCount);
        }

        // retired the 'pending' thing it was pretty stupid in hindsight
    }

    public boolean validate() {
        if (this.receivers.getContent().isEmpty() && this.transmitters.getContent().isEmpty()) {
            this.invalidate();
            return false;
        }

        return true;
    }

    public void invalidate() {
        this.isValid = false;
    }

    @Override
    public String toString() {
        return this.frequency + this.modulation.shorthand;
    }
}
