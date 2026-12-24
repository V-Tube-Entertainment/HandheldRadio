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
    /** Unit vector the block points along. See {@link #getAim} for where that is in the world. */
    public Vector3f facing = new Vector3f(0, 1, 0);

    public RadioDish(Frequency frequency, WorldlyPosition location, UUID id) {
        super(frequency, location, id);
    }

    public void setFacing(Direction direction) {
        this.facing = new Vector3f(direction.getStepX(), direction.getStepY(), direction.getStepZ());
    }

    /**
     * @return the unit vector the dish points along in world space, which turns with whatever vehicle it is on.
     */
    public Vector3f getAim() {
        return rotation == null ? facing : rotation.transform(facing, new Vector3f());
    }

    protected Beam getBeam() {
        SimpleRadioServerConfig.Dish config = SimpleRadioLibrary.SERVER_CONFIG.dish;
        return new Beam(config.coneAngle, config.offAxisPower, config.orbitalBonus);
    }

    @Override
    public float getPower(@Nullable WorldlyPosition from) {
        float power = getPower();
        WorldlyPosition self = getLocation();
        if (self == null || from == null) return power;

        return power * getBeam().strength(self, getAim(), from);
    }
}
