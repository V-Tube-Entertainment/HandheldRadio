package com.envarcade.handheldradio.radio;

import com.envarcade.handheldradio.SimpleRadioLibrary;
import com.envarcade.handheldradio.SimpleRadioServerConfig;
import com.envarcade.handheldradio.central.Frequency;
import com.envarcade.handheldradio.central.Wiring;
import com.envarcade.handheldradio.central.WorldlyPosition;

import net.minecraft.core.Direction;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.List;
import java.util.UUID;

/**
 * The receiving half of a dish array, which hears far along the direction it points and is close to deaf anywhere else.
 * Shares its reference, and its wires, with the {@link RadioArrayTransmitter}.
 */
public class RadioArrayReceiver extends RadioReceiver {
    /** Unit vector the array points along. See {@link #getAim} for where that is in the world. */
    public Vector3f facing = new Vector3f(0, 1, 0);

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

    public void setFacing(Direction direction) {
        this.facing = new Vector3f(direction.getStepX(), direction.getStepY(), direction.getStepZ());
    }

    /**
     * @return the unit vector the array points along in world space, which turns with whatever vehicle it is on.
     * Both halves are the same dish, so they point the same way.
     */
    public Vector3f getAim() {
        if (transmitter != null) return transmitter.getAim();
        return rotation == null ? facing : rotation.transform(facing, new Vector3f());
    }

    @Override
    public float getPower() {
        return super.getPower() * gain(size);
    }

    @Override
    public float getPower(@Nullable WorldlyPosition from) {
        float power = getPower();
        WorldlyPosition self = getLocation();
        if (self == null || from == null) return power;

        return power * beam(size).strength(self, getAim(), from);
    }

    /** Wires connect to the transmitter; what is received goes out along those same wires. */
    @Override
    public List<Wiring> getWires() {
        return transmitter == null ? super.getWires() : transmitter.getWires();
    }
}
