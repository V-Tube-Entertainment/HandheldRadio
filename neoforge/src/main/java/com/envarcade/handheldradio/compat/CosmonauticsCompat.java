package com.envarcade.handheldradio.compat;

import com.envarcade.handheldradio.CommonSimpleRadio;
import com.envarcade.handheldradio.SimpleRadioLibrary;
import com.envarcade.handheldradio.central.WorldlyPosition;
import dev.devce.rocketnautics.api.orbit.DeepSpaceHelper;
import dev.devce.rocketnautics.content.orbit.DeepSpaceData;
import dev.devce.rocketnautics.content.orbit.DeepSpaceInstance;
import dev.devce.rocketnautics.content.orbit.universe.CubePlanet;
import dev.devce.rocketnautics.shaded.hipparchus.geometry.euclidean.threed.Vector3D;
import dev.devce.rocketnautics.shaded.orekit.frames.Frame;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3d;

/**
 * Integration with Create: Cosmonautics, which models dimensions as celestial bodies that orbit each other. Its ships
 * share one dimension while in space, where each has a plot to itself that is unrelated to where it really is.
 *
 * <p>Here every place is found on one map of the whole universe, so that the distance between any two is the real one.
 *
 * <p>This class touches Cosmonautics types directly, so every caller must gate on
 * {@link com.envarcade.handheldradio.CompatCore#COSMONAUTICS} being loaded first. Note that Cosmonautics shades
 * Orekit and Hipparchus into its own package; the imports above are deliberately the relocated names, and would
 * need revisiting if upstream changes its shade configuration.
 */
public class CosmonauticsCompat {
    private static boolean warned = false;

    @Nullable
    private static DeepSpaceData data(WorldlyPosition position) {
        MinecraftServer server = position.level == null ? null : position.level.getServer();
        return server == null || DeepSpaceData.tooSoon(server) ? null : DeepSpaceData.getInstance(server);
    }

    @Nullable
    private static DeepSpaceInstance shipAt(WorldlyPosition position, DeepSpaceData data) {
        return data.getInstanceForPos(position.blockPos().getX(), position.blockPos().getZ());
    }

    /** @return where this is in the universe, in metres, or null if it is on no planet and no ship. */
    @Nullable
    private static Vector3D locate(WorldlyPosition position, DeepSpaceData data) {
        if (!DeepSpaceHelper.isDeepSpace(position.level)) {
            CubePlanet planet = data.getUniverse().getPlanetByDimension(position.level.dimension());
            return planet == null ? null : locate(position, planet, data);
        }
        DeepSpaceInstance ship = shipAt(position, data);
        return ship == null ? null : locate(ship, data);
    }

    @Nullable
    public static Vector3D locate(DeepSpaceInstance ship, DeepSpaceData data) {
        // A ship can be ahead of everyone else's time while it is speeding through its orbit. What counts is
        // where it is around the body it orbits, and where that body is now.
        return ship.isCorrupted() ? null : onMap(ship.getPosition().getFrame(), ship.getPosition().getCurrentPosition(), data);
    }

    public static Vector3D locate(WorldlyPosition position, CubePlanet planet, DeepSpaceData data) {
        // What Cosmonautics calls global here is still relative to the planet's own centre.
        Vector3D local = DeepSpaceHelper.localPositionToGlobalPositionAndRotation(
                new Vector3d(position.x, position.y, position.z), null, position.level, planet, data.getUniverseTime()
        ).left().getPosition();
        return onMap(planet.orekitFrame(), local, data);
    }

    private static Vector3D onMap(Frame frame, Vector3D position, DeepSpaceData data) {
        return frame.getStaticTransformTo(Frame.getRoot(), data.getUniverseTime()).transformPosition(position);
    }

    /** @return whether these are aboard different ships in space. */
    public static boolean isApart(WorldlyPosition one, WorldlyPosition other) {
        Level level = one.level;
        if (level == null || level != other.level || !DeepSpaceHelper.isDeepSpace(level)) return false;

        DeepSpaceData data = data(one);
        return data != null && shipAt(one, data) != shipAt(other, data);
    }

    /**
     * @return the real distance between two places in blocks of radio range, or null when they are in the same place, or
     * either is somewhere Cosmonautics knows nothing about.
     */
    @Nullable
    public static Double orbitalDistance(WorldlyPosition from, WorldlyPosition to) {
        if (!SimpleRadioLibrary.SERVER_CONFIG.compatibilities.cosmonautics.orbitalDistance) return null;

        try {
            if (from.level == to.level && !isApart(from, to)) return null;

            DeepSpaceData data = data(from);
            Vector3D start = data == null ? null : locate(from, data);
            Vector3D end = start == null ? null : locate(to, data);
            return end == null ? null : inBlocks(start.distance(end));
        } catch (Exception | LinkageError exception) {
            // Asked for every bit of audio, so once is enough.
            if (!warned) CommonSimpleRadio.warn("Failed to find the distance between two worlds: {}", exception.toString());
            warned = true;
            return null;
        }
    }

    public static double inBlocks(double metres) {
        return metres * SimpleRadioLibrary.SERVER_CONFIG.compatibilities.cosmonautics.distanceScale;
    }
}
