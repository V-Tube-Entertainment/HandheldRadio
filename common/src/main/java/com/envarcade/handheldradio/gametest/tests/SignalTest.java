package com.envarcade.handheldradio.gametest.tests;

import com.envarcade.handheldradio.CommonSimpleRadio;
import com.envarcade.handheldradio.ServerSimpleRadioApi;
import com.envarcade.handheldradio.SimpleRadioLibrary;
import com.envarcade.handheldradio.central.DishTarget;
import com.envarcade.handheldradio.central.Frequency;
import com.envarcade.handheldradio.central.WorldlyPosition;
import com.envarcade.handheldradio.core.SimpleRadioComponents;
import com.envarcade.handheldradio.core.registry.CatalystRegistry;
import com.envarcade.handheldradio.core.registry.SimpleRadioBlocks;
import com.envarcade.handheldradio.core.registry.SimpleRadioFrequencing;
import com.envarcade.handheldradio.core.registry.SimpleRadioItems;
import com.envarcade.handheldradio.core.registry.blocks.DishArrayBlockEntity;
import com.envarcade.handheldradio.core.registry.blocks.ReceiverBlockEntity;
import com.envarcade.handheldradio.core.registry.items.SignalMeterItem;
import com.envarcade.handheldradio.gametest.SimpleRadioTestHelper;
import com.envarcade.handheldradio.gametest.TestHolder;
import com.envarcade.handheldradio.radio.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;

import java.util.Optional;
import java.util.UUID;

/**
 * Measuring how well radios come through.
 */
@TestHolder(namespace = CommonSimpleRadio.ID, dir = "dish", name = "signal")
public class SignalTest {
    private static final BlockPos MIDDLE = new BlockPos(4, 5, 4);

    /** A transmitter that is not in any block, to be put wherever a test needs one. */
    public static RadioTransmitter station(Frequency frequency, WorldlyPosition at) {
        RadioTransmitter transmitter = (RadioTransmitter) frequency.addTransmitter(UUID.randomUUID(), at);
        transmitter.frequencingType(SimpleRadioFrequencing.TRANSMITTER);
        transmitter.carrier = () -> true; // or it would be cleaned up for lack of a block
        return transmitter;
    }

    private static Frequency frequency(String name) {
        return ServerSimpleRadioApi.getInstance().frequencies().getOrCreate(name, Frequency.Modulation.FREQUENCY);
    }

    @GameTest(template = "field", timeoutTicks = 100)
    public static void reportMatchesWhatIsHeard(SimpleRadioTestHelper helper) {
        Frequency frequency = frequency("913.11");
        WorldlyPosition at = WorldlyPosition.of(helper.absolutePos(MIDDLE), helper.getLevel());
        RadioReceiver receiver = (RadioReceiver) frequency.addReceiver(UUID.randomUUID(), at);
        receiver.frequencingType(SimpleRadioFrequencing.RECEIVER);
        RadioTransmitter transmitter = station(frequency, DishArrayTest.away(at, 50, 0, 0));

        float[] heard = {-1};
        receiver.setAcceptingCriteria(source -> {
            heard[0] = source.getPower();
            return false;
        });

        float previous = 2;
        boolean faded = false, lost = false;
        for (int distance = 50; distance <= 6400; distance *= 2) {
            transmitter.setPosition(DishArrayTest.away(at, distance, 0, 0));
            heard[0] = -1;
            transmitter.accept(new RadioSource(UUID.randomUUID(), transmitter.getLocation(), "minecraft:block.note_block.bell", 1));

            SignalReport report = SignalReport.strongest(receiver);
            float expected = Math.clamp(heard[0] / transmitter.frequencingType.getDiminishThreshold(frequency.getModulation()), 0, 1);
            helper.assertTrue(report != null && Math.abs(report.strength() - expected) < 0.001f, "At " + distance + " blocks the report is " + report + " but " + expected + " is heard");
            helper.assertTrue(report.strength() <= previous, "It got stronger further away");
            helper.assertTrue(report.strength() > 0 == SignalReport.redstone(report) > 0, "Comparators disagree with the report");
            previous = report.strength();
            faded |= previous < 1;
            lost |= previous == 0;
        }
        frequency.removeReceiver(receiver);
        frequency.removeTransmitter(transmitter);
        helper.assertTrue(faded && lost, "It never went out of range");
        helper.succeed();
    }

    /** Other dimensions are out of reach, however strong the signal, unless the server allows it. */
    @GameTest(template = "field", timeoutTicks = 100)
    public static void otherDimensionsAreOptional(SimpleRadioTestHelper helper) {
        Frequency frequency = frequency("913.44");
        WorldlyPosition here = WorldlyPosition.of(helper.absolutePos(MIDDLE), helper.getLevel());
        WorldlyPosition there = new WorldlyPosition(here.x / 8, here.y, here.z / 8, helper.getLevel().getServer().getLevel(Level.NETHER));
        RadioTransmitter transmitter = station(frequency, here);
        RadioReceiver receiver = (RadioReceiver) frequency.addReceiver(UUID.randomUUID(), there);
        receiver.frequencingType(SimpleRadioFrequencing.RECEIVER);

        boolean before = SimpleRadioLibrary.SERVER_CONFIG.frequency.crossDimensional;
        SignalReport closed, open;
        try {
            SimpleRadioLibrary.SERVER_CONFIG.frequency.crossDimensional = false;
            closed = SignalReport.measure(transmitter, receiver);
            SimpleRadioLibrary.SERVER_CONFIG.frequency.crossDimensional = true;
            open = SignalReport.measure(transmitter, receiver);
        } finally {
            SimpleRadioLibrary.SERVER_CONFIG.frequency.crossDimensional = before;
        }
        frequency.removeReceiver(receiver);
        frequency.removeTransmitter(transmitter);
        helper.assertTrue(closed.strength() == 0, "The Nether is in reach without being allowed: " + closed);
        helper.assertTrue(open.strength() > 0 && open.distance() == -1, "The Nether is not in reach although it is allowed: " + open);
        helper.succeed();
    }

    @GameTest(template = "field", timeoutTicks = 200)
    public static void comparatorShowsSignal(SimpleRadioTestHelper helper) {
        helper.setBlock(MIDDLE, SimpleRadioBlocks.RECEIVER);
        ReceiverBlockEntity receiver = helper.getBlockEntity(MIDDLE);
        receiver.frequency = frequency("913.22");
        receiver.catalyst = CatalystRegistry.getCatalysts().get(0);

        RadioTransmitter[] transmitter = new RadioTransmitter[1];
        helper.runAtTickTime(45, () -> {
            helper.assertTrue(power(helper) == 0, "There is a signal without a transmitter");
            transmitter[0] = station(receiver.frequency, WorldlyPosition.of(helper.absolutePos(MIDDLE.above(3)), helper.getLevel()));
        });
        helper.runAtTickTime(70, () -> {
            helper.assertTrue(power(helper) == 15, "A transmitter right here gives " + power(helper));
            transmitter[0].setActive(false);
        });
        helper.runAtTickTime(95, () -> {
            helper.assertTrue(power(helper) == 0, "There is still a signal after the transmitter was switched off");
            receiver.frequency.removeTransmitter(transmitter[0]);
            helper.succeed();
        });
    }

    private static int power(SimpleRadioTestHelper helper) {
        return helper.getBlockState(MIDDLE).getAnalogOutputSignal(helper.getLevel(), helper.absolutePos(MIDDLE));
    }

    @GameTest(template = "field", timeoutTicks = 100)
    public static void meterReadsLinkedRadio(SimpleRadioTestHelper helper) {
        DishArrayBlockEntity array = DishArrayTest.build(helper, MIDDLE, Direction.UP, 1, "913.33");
        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        player.setPos(helper.absolutePos(new BlockPos(1, 2, 1)).getCenter());
        helper.runAtTickTime(15, () -> {
            ItemStack meter = new ItemStack(SimpleRadioItems.SIGNAL_METER);
            SignalMeterItem.link(meter, player, array.id, array.frequency, array.getBlockPos(), helper.getLevel());
            helper.assertTrue(meter.get(SimpleRadioComponents.DISH_TARGET).findRouter() != null, "The link does not lead to the array");

            SignalReport report = SignalMeterItem.read(meter, player);
            helper.assertTrue(report != null && report.transmitter() == array.transmitter, "It read " + report);
            helper.assertTrue(report.strength() > 0.5f && report.strength() < 1 && report.aim() < 0.2f, "Right behind an array it read " + report);

            ItemStack saved = ItemStack.parse(helper.getLevel().registryAccess(), meter.save(helper.getLevel().registryAccess())).orElseThrow();
            helper.assertTrue(saved.get(SimpleRadioComponents.DISH_TARGET).equals(new DishTarget(Optional.of(array.id), array.getBlockPos(), helper.getLevel().dimension())), "The link was not saved");
            helper.succeed();
        });
    }

    @GameTest(template = "field", timeoutTicks = 100)
    public static void dishTiltsWithinLimits(SimpleRadioTestHelper helper) {
        DishArrayBlockEntity array = DishArrayTest.build(helper, MIDDLE, Direction.EAST, 1, "913.44");
        helper.runAtTickTime(15, () -> {
            RadioArrayTransmitter transmitter = (RadioArrayTransmitter) array.transmitter;
            org.joml.Vector3f up = new org.joml.Vector3f(1, 1, 0).normalize(), behind = new org.joml.Vector3f(-1, 0.2f, 0).normalize();

            transmitter.tiltTowards(up, 0.1f);
            helper.assertTrue(Math.abs(transmitter.getAim().angle(transmitter.getUntiltedAim()) - 0.1f) < 0.01f, "It did not tilt at the given speed");
            for (int i = 0; i < 40; i++) transmitter.tiltTowards(up, 0.1f);
            helper.assertTrue(transmitter.getAim().angle(up) < 0.01f, "It does not point where it should");
            helper.assertTrue(((RadioArrayReceiver) array.receiver).getAim().angle(up) < 0.01f, "The receiving half points elsewhere");
            for (int i = 0; i < 60; i++) transmitter.tiltTowards(behind, 0.1f);
            helper.assertTrue(transmitter.getAim().angle(transmitter.getUntiltedAim()) < RadioArrayTransmitter.MAX_TILT + 0.01f, "It leans over too far");
            transmitter.tilt = null;
            helper.succeed();
        });
    }
}
