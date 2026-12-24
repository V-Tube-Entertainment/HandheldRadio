package com.envarcade.handheldradio.gametest.tests;

import com.envarcade.handheldradio.CommonSimpleRadio;
import com.envarcade.handheldradio.ServerSimpleRadioApi;
import com.envarcade.handheldradio.SimpleRadioLibrary;
import com.envarcade.handheldradio.central.AuditoryBlockEntity;
import com.envarcade.handheldradio.central.Frequency;
import com.envarcade.handheldradio.central.Socket;
import com.envarcade.handheldradio.central.WorldlyPosition;
import com.envarcade.handheldradio.core.registry.SimpleRadioBlocks;
import com.envarcade.handheldradio.core.registry.blocks.AudioLoaderBlockEntity;
import com.envarcade.handheldradio.core.registry.blocks.DishArrayBlockEntity;
import com.envarcade.handheldradio.core.registry.blocks.DishBlock;
import com.envarcade.handheldradio.core.registry.entities.Wire;
import com.envarcade.handheldradio.gametest.SimpleRadioTestHelper;
import com.envarcade.handheldradio.gametest.TestHolder;
import com.envarcade.handheldradio.radio.RadioArrayReceiver;
import com.envarcade.handheldradio.radio.RadioDish;
import com.envarcade.handheldradio.radio.RadioRouter;
import com.envarcade.handheldradio.radio.RadioSpeaker;
import com.envarcade.handheldradio.routers.Router;
import dev.ryanhcode.sable.api.SubLevelAssemblyHelper;
import dev.ryanhcode.sable.api.physics.handle.RigidBodyHandle;
import dev.ryanhcode.sable.companion.math.BoundingBox3i;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaterniond;
import org.joml.Vector3d;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Radios on Sable sub-levels, which is also what Create Aeronautics vehicles and Create: Loconautics trains are.
 * A sub-level's blocks are stored in a far away plot and only appear to be where the vehicle is.
 */
@TestHolder(namespace = CommonSimpleRadio.ID, dir = "moving", name = "sublevels")
public class SubLevelTest {
    private static final BlockPos LEFT = new BlockPos(0, 4, 2);
    private static final BlockPos RIGHT = new BlockPos(4, 4, 2);

    /** Assembles a stone beam and everything standing on it into a vehicle. */
    private static ServerSubLevel assemble(SimpleRadioTestHelper helper) {
        List<BlockPos> blocks = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(0, 3, 0), new BlockPos(4, 6, 4))) {
            if (!helper.getBlockState(pos).isAir()) blocks.add(helper.absolutePos(pos));
        }
        return SubLevelAssemblyHelper.assembleBlocks(
                helper.getLevel(), helper.absolutePos(new BlockPos(2, 3, 2)), blocks, BoundingBox3i.from(blocks)
        );
    }

    private static void beam(SimpleRadioTestHelper helper) {
        for (int x = 0; x <= 4; x++) helper.setBlock(new BlockPos(x, 3, 2), Blocks.STONE);
    }

    /** Straight up only: sideways would take the vehicle out of the chunks the test keeps loaded. */
    private static void fly(ServerSubLevel vehicle, double height, double yaw) {
        Vector3d target = new Vector3d(vehicle.logicalPose().position()).add(0, height, 0);
        RigidBodyHandle.of(vehicle).teleport(target, new Quaterniond().rotateY(Math.toRadians(yaw)));
    }

    private static Vector3d expected(ServerSubLevel vehicle, Router router) {
        Vec3 center = router.getLocation().realLocation().getCenter();
        return vehicle.logicalPose().transformPosition(new Vector3d(center.x, center.y, center.z));
    }

    private static Router find(UUID id, SimpleRadioTestHelper helper) {
        Router router = ServerSimpleRadioApi.getInstance().getRouter(id);
        helper.assertTrue(router != null, "The router disappeared");
        return router;
    }

    @GameTest(template = "platform", timeoutTicks = 200)
    public static void routersFollowVehicle(SimpleRadioTestHelper helper) {
        beam(helper);
        helper.setBlock(LEFT, SimpleRadioBlocks.SPEAKER);
        helper.setBlock(RIGHT, SimpleRadioBlocks.MICROPHONE);

        ServerSubLevel[] vehicle = new ServerSubLevel[1];
        UUID[] ids = new UUID[2];
        Vec3[] start = new Vec3[2];
        helper.runAtTickTime(10, () -> {
            ids[0] = ((AuditoryBlockEntity) helper.getBlockEntity(LEFT)).id;
            ids[1] = ((AuditoryBlockEntity) helper.getBlockEntity(RIGHT)).id;
            for (int i = 0; i < 2; i++) start[i] = new Vec3(find(ids[i], helper).getLocation().position());
            vehicle[0] = assemble(helper);
        });
        helper.runAtTickTime(20, () -> fly(vehicle[0], 60, 90));
        helper.runAtTickTime(60, () -> {
            for (int i = 0; i < 2; i++) {
                Router router = find(ids[i], helper);
                Vec3 at = new Vec3(router.getLocation().position());
                Vector3d expected = expected(vehicle[0], router);
                // A tick of lag behind the physics is fine; a falling vehicle covers a block or two in that time.
                helper.assertTrue(expected.distance(at.x, at.y, at.z) < 3, "Router at " + at + " but its block is at " + expected);
                helper.assertTrue(at.distanceTo(start[i]) > 15, "Router never moved from " + at);
            }
            helper.succeed();
        });
    }

    @GameTest(template = "platform", timeoutTicks = 200)
    public static void radioStaysTuned(SimpleRadioTestHelper helper) {
        beam(helper);
        helper.setBlock(LEFT, SimpleRadioBlocks.RADIO);

        // Nothing else uses this frequency, so it is empty for a moment while the radio is being moved.
        AuditoryBlockEntity radio = helper.getBlockEntity(LEFT);
        radio.frequency = ServerSimpleRadioApi.getInstance().frequencies().getOrCreate("903.33", Frequency.Modulation.FREQUENCY);
        UUID id = radio.id;

        helper.runAtTickTime(10, () -> assemble(helper));
        helper.runAtTickTime(40, () -> {
            Frequency frequency = ServerSimpleRadioApi.getInstance().frequencies().get("903.33", Frequency.Modulation.FREQUENCY);
            helper.assertTrue(frequency != null && frequency.getReceiver(id) != null, "The radio is no longer tuned in");
            helper.succeed();
        });
    }

    @GameTest(template = "platform", timeoutTicks = 200)
    public static void wiresFollowVehicle(SimpleRadioTestHelper helper) {
        beam(helper);
        helper.setBlock(LEFT, SimpleRadioBlocks.SPEAKER);
        helper.setBlock(RIGHT, SimpleRadioBlocks.SPEAKER); // not a microphone, which would overhear other tests

        ServerSubLevel[] vehicle = new ServerSubLevel[1];
        Wire[] wire = new Wire[1];
        helper.runAtTickTime(10, () -> {
            wire[0] = Wire.connect(
                    (Socket) helper.getBlockEntity(LEFT), (Socket) helper.getBlockEntity(RIGHT), helper.getLevel()
            );
            helper.assertTrue(wire[0] != null, "The wire did not connect");
        });
        helper.runAtTickTime(15, () -> vehicle[0] = assemble(helper));
        helper.runAtTickTime(25, () -> fly(vehicle[0], 60, 90));
        helper.runAtTickTime(60, () -> {
            helper.assertTrue(wire[0].isAlive(), "The wire broke");
            RadioRouter from = wire[0].getFromRouter();
            helper.assertTrue(from != null && from.hasWire(wire[0]), "The wire disconnected");
            double distance = wire[0].position().distanceTo(new Vec3(from.getLocation().position()));
            helper.assertTrue(distance < 5, "The wire was left " + distance + " blocks behind");
            helper.succeed();
        });
    }

    @GameTest(template = "platform", timeoutTicks = 200)
    public static void microphoneHearsVehicle(SimpleRadioTestHelper helper) {
        beam(helper);
        helper.setBlock(LEFT, SimpleRadioBlocks.SPEAKER);
        helper.setBlock(RIGHT, SimpleRadioBlocks.MICROPHONE);

        ServerSubLevel[] vehicle = new ServerSubLevel[1];
        UUID[] ids = new UUID[2];
        AtomicInteger heard = new AtomicInteger();
        AtomicBoolean sound = new AtomicBoolean();
        helper.runAtTickTime(10, () -> {
            ids[0] = ((AuditoryBlockEntity) helper.getBlockEntity(LEFT)).id;
            ids[1] = ((AuditoryBlockEntity) helper.getBlockEntity(RIGHT)).id;
            Wire.connect((Socket) helper.getBlockEntity(LEFT), (Socket) helper.getBlockEntity(RIGHT), helper.getLevel());
        });
        helper.runAtTickTime(15, () -> vehicle[0] = assemble(helper));
        helper.runAtTickTime(25, () -> fly(vehicle[0], 60, 90));
        helper.runAtTickTime(50, () -> {
            ((RadioSpeaker) find(ids[0], helper)).acceptCriteria = source -> {
                heard.incrementAndGet();
                return false;
            };

            // A block on the vehicle makes noise at its stored position, as a jukebox or note block would.
            BlockPos stored = find(ids[1], helper).getLocation().realLocation();
            // Listening to anything but voices is off by default.
            boolean soundListening = SimpleRadioLibrary.SERVER_CONFIG.router.soundListening;
            SimpleRadioLibrary.SERVER_CONFIG.router.soundListening = true;
            helper.getLevel().playSound(null, stored, SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.BLOCKS, 1, 1);
            SimpleRadioLibrary.SERVER_CONFIG.router.soundListening = soundListening;
        });
        helper.runAtTickTime(70, () -> {
            sound.set(heard.getAndSet(0) > 0);
            ServerSimpleRadioApi.getInstance().sendAudio(
                    WorldlyPosition.of(find(ids[1], helper).getLocation().realLocation(), helper.getLevel()),
                    UUID.randomUUID(), new byte[]{}
            );
        });
        helper.runAtTickTime(90, () -> {
            helper.assertTrue(heard.get() > 0 && sound.get(), "Picked up on the vehicle: voice " + (heard.get() > 0) + ", sound " + sound.get());
            helper.succeed();
        });
    }

    @GameTest(template = "platform", timeoutTicks = 200)
    public static void dishTurnsWithVehicle(SimpleRadioTestHelper helper) {
        beam(helper);
        helper.setBlock(LEFT, SimpleRadioBlocks.DISH.defaultBlockState().setValue(DishBlock.FACING, Direction.NORTH));

        ServerSubLevel[] vehicle = new ServerSubLevel[1];
        UUID[] id = new UUID[1];
        helper.runAtTickTime(2, () -> {
            AuditoryBlockEntity dish = helper.getBlockEntity(LEFT);
            dish.frequency = ServerSimpleRadioApi.getInstance().frequencies().getOrCreate("901.11", Frequency.Modulation.FREQUENCY);
            id[0] = dish.id;
        });
        helper.runAtTickTime(10, () -> vehicle[0] = assemble(helper));
        helper.runAtTickTime(20, () -> fly(vehicle[0], 60, 90));
        helper.runAtTickTime(24, () -> {
            RadioDish dish = (RadioDish) find(id[0], helper);
            dish.antennaPower = 100;

            Vector3d ahead = vehicle[0].logicalPose().orientation().transform(new Vector3d(0, 0, -1));
            helper.assertTrue(Math.abs(ahead.x) > 0.8, "The vehicle did not turn: " + ahead);
            WorldlyPosition self = dish.getLocation();
            float aimed = dish.getPower(new WorldlyPosition(
                    (float) (self.x + ahead.x * 100), (float) (self.y + ahead.y * 100), (float) (self.z + ahead.z * 100), self.level
            ));
            float old = dish.getPower(new WorldlyPosition(self.x, self.y, self.z - 100, self.level));
            helper.assertTrue(aimed > old, "The dish still points where it did before turning (" + aimed + " ahead, " + old + " north)");
            helper.succeed();
        });
    }

    @GameTest(template = "platform", timeoutTicks = 200)
    public static void dishArrayTurnsWithVehicle(SimpleRadioTestHelper helper) {
        beam(helper);
        DishArrayBlockEntity built = DishArrayTest.build(helper, new BlockPos(2, 5, 2), Direction.NORTH, 1, "901.22");
        UUID id = built.id;

        ServerSubLevel[] vehicle = new ServerSubLevel[1];
        helper.runAtTickTime(15, () -> {
            helper.assertTrue(built.size == 3, "The array did not form");
            vehicle[0] = assemble(helper);
        });
        helper.runAtTickTime(25, () -> fly(vehicle[0], 60, 90));
        helper.runAtTickTime(29, () -> { // before a vehicle this top-heavy starts to tumble
            RadioArrayReceiver receiver = (RadioArrayReceiver) ServerSimpleRadioApi.getInstance().getRouter(id, "RadioArrayReceiver");
            helper.assertTrue(receiver != null && receiver.size == 3 && receiver.isActive(), "The array fell apart");

            Vector3d ahead = vehicle[0].logicalPose().orientation().transform(new Vector3d(0, 0, -1));
            double error = Math.toDegrees(ahead.angle(new Vector3d(receiver.getAim())));
            helper.assertTrue(Math.abs(ahead.x) > 0.8 && error < 15, "The aim is " + error + " degrees off from " + ahead);
            helper.succeed();
        });
    }

    @GameTest(template = "platform", timeoutTicks = 200)
    public static void discIsNotDuplicated(SimpleRadioTestHelper helper) {
        beam(helper);
        helper.setBlock(LEFT, SimpleRadioBlocks.AUDIO_LOADER);
        ((AudioLoaderBlockEntity) helper.getBlockEntity(LEFT)).setRecord(new ItemStack(Items.MUSIC_DISC_CAT));

        ServerSubLevel[] vehicle = new ServerSubLevel[1];
        helper.runAtTickTime(10, () -> {
            vehicle[0] = assemble(helper);

            int inside = 0;
            for (BlockPos pos : BlockPos.betweenClosed(
                    BlockPos.containing(vehicle[0].logicalPose().transformPositionInverse(Vec3.atCenterOf(helper.absolutePos(new BlockPos(0, 3, 0))))),
                    BlockPos.containing(vehicle[0].logicalPose().transformPositionInverse(Vec3.atCenterOf(helper.absolutePos(new BlockPos(4, 6, 4)))))
            )) {
                if (helper.getLevel().getBlockEntity(pos) instanceof AudioLoaderBlockEntity loader && loader.hasRecord()) inside++;
            }
            int dropped = helper.getLevel().getEntitiesOfClass(
                    ItemEntity.class, new AABB(helper.absolutePos(LEFT)).inflate(4), item -> item.getItem().is(Items.MUSIC_DISC_CAT)
            ).size();
            helper.assertTrue(inside == 1 && dropped == 0, "Expected one disc in the loader; found " + inside + " inside and " + dropped + " dropped");
            helper.succeed();
        });
    }
}
