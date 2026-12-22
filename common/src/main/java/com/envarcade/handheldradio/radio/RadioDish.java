package com.envarcade.handheldradio.radio;

import com.envarcade.handheldradio.SimpleRadioLibrary;
import com.envarcade.handheldradio.SimpleRadioServerConfig;
import com.envarcade.handheldradio.central.Frequency;
import com.envarcade.handheldradio.central.WorldlyPosition;
import net.minecraft.core.Direction;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.UUID;

/**
 * A receiver that only listens in the direction it is pointed.
 *
 * <p>Aimed down its axis a dish hears far further than any plain receiver; aimed anywhere else it is close to
 * deaf. That trade is the whole point of the block, and it is what makes an interplanetary link something you
 * set up deliberately rather than something that happens by accident.
 *
 * <p>A dish pointed at the sky additionally gets a bonus on transmissions arriving from another celestial body,
 * which is where the reach needed to talk to orbit comes from.
 */
public class RadioDish extends RadioReceiver {
    /** Unit vector the dish points along, in world space. */
    public Vector3f facing = new Vector3f(0, 1, 0);

    public RadioDish(Frequency frequency, WorldlyPosition location, UUID id) {
        super(frequency, location, id);
    }

    public void setFacing(Direction direction) {
        this.facing = new Vector3f(direction.getStepX(), direction.getStepY(), direction.getStepZ());
    }

    @Override
    public float getPower(@Nullable WorldlyPosition from) {
        SimpleRadioServerConfig.Dish config = SimpleRadioLibrary.SERVER_CONFIG.dish;

        float power = getPower();
        if (from == null) return power;

        WorldlyPosition self = getLocation();
        if (self == null) return power;

        // A transmission from another dimension has no meaningful bearing within this one, so a dish pointed at
        // the sky counts as aimed at it: from here, another world is up.
        if (self.level != null && from.level != null && self.level != from.level) {
            if (facing.y <= 0) return power * config.offAxisPower.floatValue();

            return power * config.orbitalBonus.floatValue();
        }

        Vector3f toSource = new Vector3f(from.x - self.x, from.y - self.y, from.z - self.z);
        if (toSource.lengthSquared() < 1.0e-6f) return power;

        toSource.normalize();

        double dot = Math.max(-1d, Math.min(1d, toSource.dot(facing)));
        double alignment = Math.toDegrees(Math.acos(dot));
        double cone = Math.max(1d, config.coneAngle);

        if (alignment >= cone) return power * config.offAxisPower.floatValue();

        // Linear falloff across the beam: full strength on axis, down to the off-axis floor at its edge.
        double factor = config.offAxisPower + (1d - config.offAxisPower) * (1d - (alignment / cone));
        return power * (float) factor;
    }
}
