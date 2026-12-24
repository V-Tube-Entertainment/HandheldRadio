package com.envarcade.handheldradio.gametest.tests;

import com.envarcade.handheldradio.CommonSimpleRadio;
import com.envarcade.handheldradio.ServerSimpleRadioApi;
import com.envarcade.handheldradio.central.DishTarget;
import com.envarcade.handheldradio.central.Frequency;
import com.envarcade.handheldradio.central.WorldlyPosition;
import com.envarcade.handheldradio.compat.create.CreateContent;
import com.envarcade.handheldradio.compat.create.TrackingBearingBlockEntity;
import com.envarcade.handheldradio.core.registry.blocks.DishArrayBlockEntity;
import com.envarcade.handheldradio.gametest.SimpleRadioTestHelper;
import com.envarcade.handheldradio.gametest.TestHolder;
import com.envarcade.handheldradio.radio.RadioArrayReceiver;
import com.envarcade.handheldradio.radio.RadioTransmitter;
import dev.ryanhcode.sable.api.SubLevelAssemblyHelper;
import dev.ryanhcode.sable.api.physics.handle.RigidBodyHandle;
import dev.ryanhcode.sable.companion.math.BoundingBox3i;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.joml.Quaterniond;
import org.joml.Vector3d;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Dish arrays kept on target by a tracking bearing.
 */
@TestHolder(namespace = CommonSimpleRadio.ID, dir = "dish", name = "tracking")
public class TrackingBearingTest {
    private static final BlockPos MOTOR = new BlockPos(4, 1, 4);
    private static final BlockPos BEARING = MOTOR.above();
    private static final BlockPos MIDDLE = BEARING.above(2);

    private static TrackingBearingBlockEntity place(SimpleRadioTestHelper helper) {
        helper.setBlock(BEARING, CreateContent.TRACKING_BEARING.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
        return (TrackingBearingBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(BEARING));
    }

    private static RadioArrayReceiver receiver(UUID id) {
        return ServerSimpleRadioApi.getInstance().getRouter(id, "RadioArrayReceiver") instanceof RadioArrayReceiver router ? router : null;
    }

    private static void assertAimed(SimpleRadioTestHelper helper, UUID id, WorldlyPosition target, String when) {
        RadioArrayReceiver receiver = receiver(id);
        helper.assertTrue(receiver != null, "The array is gone " + when);
        Vector3f direction = new Vector3f(target).sub(receiver.getLocation()).normalize();
        double error = Math.toDegrees(direction.angle(receiver.getAim()));
        helper.assertTrue(error < 1.5, "It is " + error + " degrees off target " + when);
    }

    @GameTest(template = "field", timeoutTicks = 400)
    public static void bearingFollowsRadio(SimpleRadioTestHelper helper) {
        DishArrayBlockEntity array = DishArrayTest.build(helper, MIDDLE, Direction.EAST, 1, "914.11");
        UUID id = array.id;
        TrackingBearingBlockEntity bearing = place(helper);

        Frequency frequency = array.frequency;
        WorldlyPosition centre = WorldlyPosition.of(helper.absolutePos(MIDDLE), helper.getLevel());
        RadioTransmitter station = SignalTest.station(frequency, DishArrayTest.away(centre, -300, 150, 80));
        bearing.setTarget(new DishTarget(Optional.of(station.getReference()), BlockPos.ZERO, helper.getLevel().dimension()));

        Vector3f[] held = new Vector3f[1];
        helper.runAtTickTime(15, () -> MovingDishArrayTest.motor(helper));
        helper.runAtTickTime(125, () -> {
            helper.assertTrue(bearing.isRunning(), "The bearing did not start");
            assertAimed(helper, id, station.getLocation(), "at first");
            helper.assertTrue(bearing.getSignalPower() == 15 && bearing.getSignalPercentage() == 100, "It is on target with a signal of " + bearing.getSignalPercentage());
            station.setPosition(DishArrayTest.away(centre, 200, 20, -250));
        });
        helper.runAtTickTime(235, () -> {
            assertAimed(helper, id, station.getLocation(), "after it moved");
            helper.setBlock(MOTOR, Blocks.AIR);
        });
        helper.runAtTickTime(245, () -> {
            held[0] = new Vector3f(receiver(id).getAim());
            station.setPosition(DishArrayTest.away(centre, -200, 20, 250));
        });
        helper.runAtTickTime(265, () -> {
            helper.assertTrue(bearing.isRunning() && receiver(id).getAim().angle(held[0]) < 0.01, "It did not hold still without power");
            frequency.removeTransmitter(station);
            helper.succeed();
        });
    }

    @GameTest(template = "field", timeoutTicks = 300)
    public static void bearingHomesInOnBeacon(SimpleRadioTestHelper helper) {
        DishArrayBlockEntity array = DishArrayTest.build(helper, MIDDLE, Direction.EAST, 1, "914.33");
        UUID id = array.id;
        TrackingBearingBlockEntity bearing = place(helper);
        WorldlyPosition centre = WorldlyPosition.of(helper.absolutePos(MIDDLE), helper.getLevel());
        RadioTransmitter other = SignalTest.station(array.frequency, DishArrayTest.away(centre, 60, 0, 60));
        RadioTransmitter beacon = SignalTest.station(array.frequency, DishArrayTest.away(centre, -900, 40, 500));
        beacon.distress = true;
        beacon.setActive(false);

        Vector3f[] before = new Vector3f[1];
        helper.runAtTickTime(15, () -> MovingDishArrayTest.motor(helper));
        helper.runAtTickTime(30, () -> before[0] = new Vector3f(receiver(id).getAim()));
        helper.runAtTickTime(50, () -> {
            helper.assertTrue(receiver(id).getAim().angle(before[0]) < 0.01, "It turned without a beacon");
            beacon.setActive(true);
        });
        helper.runAtTickTime(170, () -> {
            assertAimed(helper, id, beacon.getLocation(), "after the beacon went off");
            bearing.setTarget(new DishTarget(Optional.of(other.getReference()), BlockPos.ZERO, helper.getLevel().dimension()));
        });
        helper.runAtTickTime(280, () -> {
            assertAimed(helper, id, other.getLocation(), "with a target of its own");
            array.frequency.removeTransmitter(beacon);
            array.frequency.removeTransmitter(other);
            helper.succeed();
        });
    }

    @GameTest(template = "field", timeoutTicks = 300)
    public static void bearingMakesUpForVehicle(SimpleRadioTestHelper helper) {
        DishArrayBlockEntity array = DishArrayTest.build(helper, MIDDLE, Direction.EAST, 1, "914.22");
        UUID id = array.id;
        for (int x = 1; x <= 7; x++) for (int z = 1; z <= 7; z++) {
            if (x != 4 || z != 4) helper.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
        }
        BlockPos target = helper.absolutePos(MIDDLE).offset(400, 100, 300);
        place(helper).setTarget(new DishTarget(Optional.empty(), target, helper.getLevel().dimension()));

        ServerSubLevel[] vehicle = new ServerSubLevel[1];
        helper.runAtTickTime(12, () -> {
            MovingDishArrayTest.motor(helper);
            List<BlockPos> blocks = new ArrayList<>();
            for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(0, 1, 0), new BlockPos(8, 6, 8))) {
                if (!helper.getBlockState(pos).isAir()) blocks.add(helper.absolutePos(pos));
            }
            vehicle[0] = SubLevelAssemblyHelper.assembleBlocks(helper.getLevel(), helper.absolutePos(MOTOR), blocks, BoundingBox3i.from(blocks));
        });
        helper.runAtTickTime(20, () -> RigidBodyHandle.of(vehicle[0]).teleport(
                new Vector3d(vehicle[0].logicalPose().position()).add(0, 0.5, 0), new Quaterniond().rotateY(Math.toRadians(100))));
        helper.runAtTickTime(140, () -> {
            assertAimed(helper, id, WorldlyPosition.of(target.getCenter().toVector3f(), helper.getLevel()), "on a vehicle");
            helper.succeed();
        });
    }
}
