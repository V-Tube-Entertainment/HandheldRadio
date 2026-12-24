package com.envarcade.handheldradio.radio;

import com.envarcade.handheldradio.central.Frequency;
import com.envarcade.handheldradio.central.WorldlyPosition;
import net.minecraft.core.Direction;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.UUID;

/**
 * The transmitting half of a dish array, which sends as far down its axis as {@link RadioArrayReceiver} hears.
 */
public class RadioArrayTransmitter extends RadioTransmitter {
    /** Blocks along one side of the array, or 0 while it is incomplete. */
    public int size;

    public Vector3f facing = new Vector3f(0, 1, 0);

    /** How far a dish can lean over on its mount, in radians. */
    public static final float MAX_TILT = (float) Math.toRadians(60);

    /** How the dish is leaning, relative to the block. Null for one that is not being steered. */
    @Nullable
    public Quaternionf tilt;

    public RadioArrayTransmitter(Frequency frequency, WorldlyPosition location, UUID id) {
        super(frequency, location, id);
    }

    public void setFacing(Direction direction) {
        this.facing = direction.step();
    }

    /** @return where the array points when it is not tilted. */
    public Vector3f getUntiltedAim() {
        return rotation == null ? new Vector3f(facing) : rotation.transform(facing, new Vector3f());
    }

    public Vector3f getAim() {
        if (tilt == null) return getUntiltedAim();

        Vector3f aim = tilt.transform(facing, new Vector3f());
        return rotation == null ? aim : rotation.transform(aim);
    }

    /**
     * Tilts the dish on its mount.
     *
     * @param direction where in the world it should point, of which it gets as close as {@link #MAX_TILT} allows
     * @param step      how far it may move for now, in radians
     */
    public void tiltTowards(Vector3f direction, float step) {
        Vector3f local = new Vector3f(direction);
        if (rotation != null) rotation.transformInverse(local);

        Quaternionf goal = new Quaternionf().rotationTo(facing, local);
        float angle = angle(goal);
        if (angle > MAX_TILT) goal = new Quaternionf().slerp(goal, MAX_TILT / angle);

        Quaternionf current = tilt == null ? new Quaternionf() : tilt;
        float remaining = angle(new Quaternionf(current).conjugate().mul(goal));
        this.tilt = remaining <= step ? goal : new Quaternionf(current).slerp(goal, step / remaining);
    }

    private static float angle(Quaternionf rotation) {
        return 2 * (float) Math.acos(Math.min(1, Math.abs(rotation.w)));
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
