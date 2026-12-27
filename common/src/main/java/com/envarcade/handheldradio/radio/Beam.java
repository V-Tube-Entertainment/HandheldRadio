package com.envarcade.handheldradio.radio;

import com.envarcade.handheldradio.CompatCore;
import com.envarcade.handheldradio.central.WorldlyPosition;
import org.joml.Vector3f;

/**
 * How much of its power an aimed router has towards a particular place.
 *
 * @param cone         half-angle of the beam, in degrees
 * @param offAxisPower fraction of power left outside the beam
 * @param orbitalBonus multiplier for reaching another dimension while aimed at the sky
 */
public record Beam(double cone, double offAxisPower, double orbitalBonus) {
    /** How far above the horizon counts as aimed at the sky, as the vertical part of the aim. */
    private static final float SKYWARD = 0.5f;

    public float strength(WorldlyPosition self, Vector3f aim, WorldlyPosition other) {
        // Another world, or another ship in space, has no meaningful bearing within this one, so a dish pointed at the sky counts as
        // aimed at it: from here, another world is up.
        if (self.level != null && other.level != null && (self.level != other.level || CompatCore.isApart(self, other))) {
            return (float) (aim.y < SKYWARD ? offAxisPower : orbitalBonus);
        }

        Vector3f bearing = new Vector3f(other.x - self.x, other.y - self.y, other.z - self.z);
        if (bearing.lengthSquared() < 1.0e-6f) return 1;

        double dot = Math.max(-1d, Math.min(1d, bearing.normalize().dot(aim)));
        double alignment = Math.toDegrees(Math.acos(dot));
        double edge = Math.max(1d, cone);
        if (alignment >= edge) return (float) offAxisPower;

        // Linear falloff across the beam: full strength on axis, down to the off-axis floor at its edge.
        return (float) (offAxisPower + (1d - offAxisPower) * (1d - (alignment / edge)));
    }
}
