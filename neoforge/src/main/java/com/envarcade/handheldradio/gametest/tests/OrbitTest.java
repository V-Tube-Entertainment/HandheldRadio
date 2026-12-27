package com.envarcade.handheldradio.gametest.tests;

import com.envarcade.handheldradio.CommonSimpleRadio;
import com.envarcade.handheldradio.ServerSimpleRadioApi;
import com.envarcade.handheldradio.central.Frequency;
import com.envarcade.handheldradio.central.WorldlyPosition;
import com.envarcade.handheldradio.compat.CosmonauticsCompat;
import com.envarcade.handheldradio.core.registry.SimpleRadioBlocks;
import com.envarcade.handheldradio.core.registry.SimpleRadioFrequencing;
import com.envarcade.handheldradio.core.registry.blocks.DishArrayBlock;
import com.envarcade.handheldradio.core.registry.blocks.DishArrayBlockEntity;
import com.envarcade.handheldradio.gametest.SimpleRadioTestHelper;
import com.envarcade.handheldradio.gametest.TestHolder;
import com.envarcade.handheldradio.radio.RadioArrayReceiver;
import com.envarcade.handheldradio.radio.RadioReceiver;
import com.envarcade.handheldradio.radio.RadioSource;
import com.envarcade.handheldradio.radio.RadioTransmitter;
import com.envarcade.handheldradio.radio.SignalReport;
import dev.devce.rocketnautics.content.orbit.DeepSpaceData;
import dev.devce.rocketnautics.content.orbit.DeepSpaceInstance;
import dev.devce.rocketnautics.content.orbit.universe.CubePlanet;
import dev.devce.rocketnautics.shaded.hipparchus.geometry.euclidean.threed.Vector3D;
import dev.devce.rocketnautics.shaded.orekit.utils.TimeStampedPVCoordinates;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

import java.util.UUID;

/**
 * Radio between the worlds and ships of Create: Cosmonautics.
 *
 * <p>These need an ordinary server, as Cosmonautics does not run on the game test server. See the build script for how.
 */
@TestHolder(namespace = CommonSimpleRadio.ID, dir = "dish", name = "orbit")
public class OrbitTest {
    private static final ResourceKey<Level> MOON = dimension("moon"), DEEP_SPACE = dimension("deep_space");

    private static ResourceKey<Level> dimension(String name) {
        return ResourceKey.create(Registries.DIMENSION, ResourceLocation.fromNamespaceAndPath("rocketnautics", name));
    }

    /** Launches a ship into a circular orbit around the overworld, this many metres from its centre. */
    private static DeepSpaceInstance launch(DeepSpaceData data, double radius, boolean opposite) {
        CubePlanet planet = data.getUniverse().getPlanetByDimension(Level.OVERWORLD);
        double speed = Math.sqrt(11 * planet.radius() * planet.radius() / radius);
        int side = opposite ? -1 : 1;
        DeepSpaceInstance ship = data.claimNewInstance(1);
        ship.getPosition().setLocalUniverseTicks(data.getUniverseTicks());
        ship.getPosition().init(data.getUniverse(), planet.orekitFrame(), new TimeStampedPVCoordinates(
                data.getUniverseTime(), new Vector3D(side * radius, 0, 0), new Vector3D(0, 0, side * speed)
        ));
        return ship;
    }

    private static void assertBetween(SimpleRadioTestHelper helper, String what, double value, double least, double most) {
        helper.assertTrue(value >= least && value <= most, what + " is " + value + " rather than from " + least + " to " + most);
    }

    @GameTest(template = "field", timeoutTicks = 100)
    public static void distancesAreReal(SimpleRadioTestHelper helper) {
        DeepSpaceData data = new DeepSpaceData();
        CubePlanet overworld = data.getUniverse().getPlanetByDimension(Level.OVERWORLD), moon = data.getUniverse().getPlanetByDimension(MOON);
        WorldlyPosition here = WorldlyPosition.of(helper.absolutePos(BlockPos.ZERO), helper.getLevel());

        // Both planets are cubes, so their corners are further from the middle than their radius.
        double orbit = moon.getPosition(data.getUniverseTime(), overworld.orekitFrame()).getNorm();
        double corners = (overworld.radius() + moon.radius()) * Math.sqrt(3);
        Vector3D base = CosmonauticsCompat.locate(here, overworld, data);
        assertBetween(helper, "The way to the moon", base.distance(CosmonauticsCompat.locate(here, moon, data)), orbit - corners, orbit + corners);
        helper.assertTrue(orbit > corners * 1.5, "The moon is too close for this to tell anything");
        CommonSimpleRadio.info("The moon orbits at {} metres, and is {} away from here", orbit, base.distance(CosmonauticsCompat.locate(here, moon, data)));

        DeepSpaceInstance ship = launch(data, 3_500_000, false), other = launch(data, 3_500_000, true);
        helper.assertTrue(data.getInstanceForPos(ship.getNegXCorner() + 5, ship.getNegZCorner() + 5) == ship, "The ship is not where its plot is");
        helper.assertTrue(data.getInstanceForPos(other.getNegXCorner() + 5, other.getNegZCorner() + 5) == other, "The other ship is not where its plot is");
        assertBetween(helper, "The way between two ships", CosmonauticsCompat.locate(ship, data).distance(CosmonauticsCompat.locate(other, data)), 6_999_000, 7_001_000);
        double up = CosmonauticsCompat.locate(ship, data).distance(base);
        assertBetween(helper, "The way to a ship", up, 100_000, 3_500_000 + overworld.radius() * Math.sqrt(3));
        CommonSimpleRadio.info("Distances are right");
        helper.succeed();
    }

    private static float listen(RadioTransmitter transmitter, RadioReceiver receiver) {
        float[] heard = {0};
        receiver.setAcceptingCriteria(source -> {
            heard[0] = source.getPower();
            return false;
        });
        transmitter.accept(new RadioSource(UUID.randomUUID(), transmitter.getLocation(), "minecraft:block.note_block.bell", 1));
        return heard[0];
    }

    private static RadioArrayReceiver array(Frequency frequency, WorldlyPosition at) {
        RadioArrayReceiver receiver = SimpleRadioBlocks.DISH_ARRAY.getOrCreateReceiver(
                at, frequency, UUID.randomUUID(), SimpleRadioBlocks.DISH_ARRAY.defaultBlockState().setValue(DishArrayBlock.FACING, Direction.UP)
        );
        receiver.setFacing(Direction.UP);
        receiver.size = 3;
        receiver.setActive(true);
        return receiver;
    }

    @GameTest(template = "field", timeoutTicks = 100)
    public static void worldsAndShipsHearEachOther(SimpleRadioTestHelper helper) {
        ServerLevel moon = helper.getLevel().getServer().getLevel(MOON), space = helper.getLevel().getServer().getLevel(DEEP_SPACE);
        helper.assertTrue(moon != null && space != null, "Cosmonautics has no dimensions here");
        DishArrayBlockEntity base = DishArrayTest.build(helper, new BlockPos(4, 5, 4), Direction.UP, 1, "917.11");
        helper.runAtTickTime(15, () -> {
            Frequency frequency = base.frequency;
            RadioTransmitter dish = (RadioTransmitter) base.transmitter;
            // Nowhere near the same coordinates, which should not matter.
            WorldlyPosition there = new WorldlyPosition(40_000, 120, -70_000, moon);

            RadioArrayReceiver receiver = array(frequency, there);
            SignalReport report = SignalReport.measure(dish, receiver);
            float heard = listen(dish, receiver);
            CommonSimpleRadio.info("Overworld to moon: {}, heard at {}", report, heard);
            DeepSpaceData data = DeepSpaceData.getInstance(helper.getLevel().getServer());
            CubePlanet overworld = data.getUniverse().getPlanetByDimension(Level.OVERWORLD), moonPlanet = data.getUniverse().getPlanetByDimension(MOON);
            double orbit = moonPlanet.getPosition(data.getUniverseTime(), overworld.orekitFrame()).getNorm();
            double corners = (overworld.radius() + moonPlanet.radius()) * Math.sqrt(3);
            assertBetween(helper, "The way to the moon", report.distance(), CosmonauticsCompat.inBlocks(orbit - corners), CosmonauticsCompat.inBlocks(orbit + corners));
            helper.assertTrue(heard > 0 && report.strength() > 0, "The moon does not hear the overworld");

            receiver.setFacing(Direction.DOWN);
            float away = listen(dish, receiver);
            helper.assertTrue(away < heard, "It does not matter where the array on the moon points");
            frequency.removeReceiver(receiver);

            RadioReceiver plain = (RadioReceiver) frequency.addReceiver(UUID.randomUUID(), there);
            plain.frequencingType(SimpleRadioFrequencing.RECEIVER);
            RadioTransmitter small = SignalTest.station(frequency, dish.getLocation());
            helper.assertTrue(listen(small, plain) == 0, "Ordinary radios reach the moon");
            frequency.removeReceiver(plain);

            DeepSpaceInstance ship = launch(data, 3_500_000, false), other = launch(data, 3_500_000, true);
            try {
                WorldlyPosition aboard = new WorldlyPosition(ship.getNegXCorner() + 8, 100, ship.getNegZCorner() + 8, space);
                WorldlyPosition aboardOther = new WorldlyPosition(other.getNegXCorner() + 8, 100, other.getNegZCorner() + 8, space);
                RadioArrayReceiver onShip = array(frequency, aboard);
                SignalReport up = SignalReport.measure(dish, onShip);
                float upHeard = listen(dish, onShip);
                small.setPosition(aboardOther);
                SignalReport across = SignalReport.measure(small, onShip);
                small.setPosition(DishArrayTest.away(aboard, 5, 0, 0));
                SignalReport within = SignalReport.measure(small, onShip);
                frequency.removeReceiver(onShip);

                CommonSimpleRadio.info("Overworld to ship: {}, heard at {}. Ship to ship: {}. Aboard: {}", up, upHeard, across, within);
                assertBetween(helper, "The way to the ship", up.distance(), 100, 9_000);
                helper.assertTrue(upHeard > 0, "The ship does not hear the overworld");
                assertBetween(helper, "The way between the ships", across.distance(), 6_900, 7_100);
                assertBetween(helper, "The way across one ship", within.distance(), 4, 6);
            } finally {
                data.retireInstance(ship.getId());
                data.retireInstance(other.getId());
                frequency.removeTransmitter(small);
            }
            CommonSimpleRadio.info("Worlds and ships hear each other");
            helper.succeed();
        });
    }
}
