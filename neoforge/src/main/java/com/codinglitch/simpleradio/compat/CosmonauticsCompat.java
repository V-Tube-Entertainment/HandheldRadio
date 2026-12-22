package com.codinglitch.simpleradio.compat;

import com.codinglitch.simpleradio.CommonSimpleRadio;
import com.codinglitch.simpleradio.SimpleRadioLibrary;
import com.codinglitch.simpleradio.central.WorldlyPosition;
import dev.devce.rocketnautics.api.orbit.DeepSpaceHelper;
import dev.devce.rocketnautics.content.orbit.universe.CubePlanet;
import dev.devce.rocketnautics.content.orbit.universe.UniverseDefinition;
import dev.devce.rocketnautics.shaded.orekit.time.AbsoluteDate;
import dev.devce.rocketnautics.shaded.orekit.utils.TimeStampedPVCoordinates;
import it.unimi.dsi.fastutil.Pair;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3d;

/**
 * Integration with Create: Cosmonautics, which models Minecraft dimensions as celestial bodies orbiting in a
 * shared frame.
 *
 * <p>SimpleRadio otherwise treats every cross-dimensional hop identically, charging a flat
 * {@code dimensionalInterference} regardless of where the two ends actually are. Where Cosmonautics is present,
 * both ends can instead be projected into its orbital frame and the true separation measured, so reaching the
 * moon is easy near approach and hard at conjunction.
 *
 * <p>This class touches Cosmonautics types directly, so every caller must gate on
 * {@link com.codinglitch.simpleradio.CompatCore#COSMONAUTICS} being loaded first. Note that Cosmonautics shades
 * Orekit and Hipparchus into its own package; the imports above are deliberately the relocated names, and would
 * need revisiting if upstream changes its shade configuration.
 */
public class CosmonauticsCompat {
    /** Orbital distances are in metres and astronomical in size; this brings them into radio range. */
    private static double scale() {
        return SimpleRadioLibrary.SERVER_CONFIG.compatibilities.cosmonautics.distanceScale;
    }

    /**
     * Projects a position into the universe's global frame.
     *
     * @return null when this dimension is not a celestial body Cosmonautics knows about, e.g. an ordinary
     * modded dimension, or when no universe is loaded.
     */
    @Nullable
    public static Vector3d globalPosition(WorldlyPosition position) {
        Level level = position.level;
        if (level == null) return null;

        UniverseDefinition universe = DeepSpaceHelper.getUniverse(level).orElse(null);
        if (universe == null) return null;

        CubePlanet planet = universe.getPlanetByDimension(level.dimension());
        if (planet == null) return null;

        AbsoluteDate date = DeepSpaceHelper.getDateByTicks(level.getGameTime());

        // No velocity: we want where the antenna is, not where it is heading.
        Pair<TimeStampedPVCoordinates, ?> global = DeepSpaceHelper.localPositionToGlobalPositionAndRotation(
                new Vector3d(position.x, position.y, position.z), null, level, planet, date
        );
        if (global == null || global.left() == null) return null;

        var coordinates = global.left().getPosition();
        return new Vector3d(coordinates.getX(), coordinates.getY(), coordinates.getZ());
    }

    /**
     * @return the separation between two positions in the orbital frame, converted to blocks, or null when
     * either end is not on a body Cosmonautics models.
     */
    @Nullable
    public static Double orbitalDistance(WorldlyPosition from, WorldlyPosition to) {
        if (!SimpleRadioLibrary.SERVER_CONFIG.compatibilities.cosmonautics.orbitalDistance) return null;

        try {
            Vector3d fromGlobal = globalPosition(from);
            if (fromGlobal == null) return null;

            Vector3d toGlobal = globalPosition(to);
            if (toGlobal == null) return null;

            return fromGlobal.distance(toGlobal) * scale();
        } catch (Throwable throwable) {
            // Orbital mechanics is a lot of machinery to have between a player and hearing their friend; if it
            // throws, fall back to the flat penalty rather than dropping the transmission.
            CommonSimpleRadio.warn("Failed to compute orbital distance, falling back: {}", throwable.toString());
            return null;
        }
    }
}
