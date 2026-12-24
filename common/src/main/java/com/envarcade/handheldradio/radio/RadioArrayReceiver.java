package com.envarcade.handheldradio.radio;

import com.envarcade.handheldradio.SimpleRadioLibrary;
import com.envarcade.handheldradio.SimpleRadioServerConfig;
import com.envarcade.handheldradio.central.Frequency;
import com.envarcade.handheldradio.central.Wiring;
import com.envarcade.handheldradio.central.WorldlyPosition;

import org.joml.Vector3f;

import java.util.List;
import java.util.UUID;

/**
 * The receiving half of a dish array. Shares its reference, and its wires, with the {@link RadioArrayTransmitter}.
 */
public class RadioArrayReceiver extends RadioDish {
    /** Blocks along one side of the array, or 0 while it is incomplete. */
    public int size;

    public RadioArrayTransmitter transmitter;

    public RadioArrayReceiver(Frequency frequency, WorldlyPosition location, UUID id) {
        super(frequency, location, id);
    }

    /** @return the power of an array this size next to that of the smallest one, which goes by surface area. */
    static float gain(int size) {
        return size * size / 9f;
    }

    /** Larger arrays reach further through a proportionally narrower beam. */
    public static Beam beam(int size) {
        SimpleRadioServerConfig.DishArray config = SimpleRadioLibrary.SERVER_CONFIG.dish_array;
        return new Beam(config.coneAngle * 3d / Math.max(3, size), config.offAxisPower, config.orbitalBonus);
    }

    /** Both halves are the same dish, so they point the same way. */
    @Override
    public Vector3f getAim() {
        return transmitter == null ? super.getAim() : transmitter.getAim();
    }

    @Override
    protected Beam getBeam() {
        return beam(size);
    }

    @Override
    public float getPower() {
        return super.getPower() * gain(size);
    }

    /** Wires connect to the transmitter; what is received goes out along those same wires. */
    @Override
    public List<Wiring> getWires() {
        return transmitter == null ? super.getWires() : transmitter.getWires();
    }
}
