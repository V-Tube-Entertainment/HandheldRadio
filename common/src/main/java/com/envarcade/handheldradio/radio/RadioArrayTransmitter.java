package com.envarcade.handheldradio.radio;

import com.envarcade.handheldradio.central.Frequency;
import com.envarcade.handheldradio.central.WorldlyPosition;
import net.minecraft.core.Direction;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.UUID;

/**
 * The transmitting half of a dish array, which sends as far down its axis as {@link RadioArrayReceiver} hears.
 */
public class RadioArrayTransmitter extends RadioTransmitter {
    /** Blocks along one side of the array, or 0 while it is incomplete. */
    public int size;

    public Vector3f facing = new Vector3f(0, 1, 0);

    public RadioArrayTransmitter(Frequency frequency, WorldlyPosition location, UUID id) {
        super(frequency, location, id);
    }

    public void setFacing(Direction direction) {
        this.facing = direction.step();
    }

    public Vector3f getAim() {
        return rotation == null ? facing : rotation.transform(facing, new Vector3f());
    }

    @Override
    public float getPower(Frequency.Modulation modulation) {
        return super.getPower(modulation) * RadioArrayReceiver.gain(size);
    }

    @Override
    public float getPower(Frequency.Modulation modulation, @Nullable WorldlyPosition to) {
        float power = getPower(modulation);
        WorldlyPosition self = getLocation();
        if (self == null || to == null) return power;

        return power * RadioArrayReceiver.beam(size).strength(self, getAim(), to);
    }

    @Override
    public boolean shouldRouteTo(RadioSource source, RadioRouter destination) {
        // The array does not hear itself, or everything said into it would come straight back down its wires.
        if (destination.getReference().equals(getReference())) return false;

        return super.shouldRouteTo(source, destination);
    }
}
