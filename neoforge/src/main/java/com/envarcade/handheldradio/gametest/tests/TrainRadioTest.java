package com.envarcade.handheldradio.gametest.tests;

import com.envarcade.handheldradio.CommonSimpleRadio;
import com.envarcade.handheldradio.ServerSimpleRadioApi;
import com.envarcade.handheldradio.central.AuditoryBlockEntity;
import com.envarcade.handheldradio.central.WorldlyPosition;
import com.envarcade.handheldradio.core.registry.SimpleRadioBlocks;
import com.envarcade.handheldradio.core.registry.blocks.AnnouncerBlock.Mode;
import com.envarcade.handheldradio.core.registry.blocks.AnnouncerBlockEntity;
import com.envarcade.handheldradio.core.registry.blocks.IntercomBlock;
import com.envarcade.handheldradio.gametest.SimpleRadioTestHelper;
import com.envarcade.handheldradio.gametest.TestHolder;
import com.envarcade.handheldradio.radio.CommonRadioPlugin;
import com.envarcade.handheldradio.radio.RadioSpeaker;
import com.simibubi.create.content.contraptions.AbstractContraptionEntity;
import com.simibubi.create.content.trains.entity.Train;
import com.simibubi.create.content.trains.station.GlobalStation;
import com.simibubi.create.content.trains.station.StationBlockEntity;
import com.simibubi.create.content.trains.track.TrackTargetingBehaviour;
import dev.ryanhcode.sable.api.SubLevelAssemblyHelper;
import dev.ryanhcode.sable.companion.math.BoundingBox3i;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

/** Announcements at stations, and intercoms aboard whatever moves. */
@TestHolder(namespace = CommonSimpleRadio.ID, dir = "dish", name = "trains")
public class TrainRadioTest {
    private static final BlockPos BEARING = new BlockPos(4, 2, 4), HUB = BEARING.above();

    private static void intercom(SimpleRadioTestHelper helper, BlockPos pos, Direction facing, boolean talking) {
        helper.setBlock(pos, SimpleRadioBlocks.INTERCOM.defaultBlockState().setValue(IntercomBlock.FACING, facing).setValue(IntercomBlock.TALKING, talking));
    }

    private static UUID id(SimpleRadioTestHelper helper, BlockPos pos) {
        return ((AuditoryBlockEntity) helper.getBlockEntity(pos)).id;
    }

    private static RadioSpeaker speaker(SimpleRadioTestHelper helper, UUID id) {
        RadioSpeaker speaker = (RadioSpeaker) ServerSimpleRadioApi.getInstance().getRouter(id, "RadioSpeaker");
        helper.assertTrue(speaker != null, "An intercom is gone");
        return speaker;
    }

    private static AtomicInteger count(RadioSpeaker speaker) {
        AtomicInteger heard = new AtomicInteger();
        speaker.acceptCriteria = source -> {
            heard.incrementAndGet();
            return false;
        };
        return heard;
    }

    private static void say(WorldlyPosition at) {
        byte[] frame = CommonRadioPlugin.serverApi.createEncoder().encode(new short[960]);
        ServerSimpleRadioApi.getInstance().sendAudio(WorldlyPosition.of(at.position(), at.level), UUID.randomUUID(), frame);
    }

    /** One end of the vehicle is switched on, the other is not, and one more stands on the ground nearby. */
    @GameTest(template = "field", timeoutTicks = 200)
    public static void intercomWorksOnContraption(SimpleRadioTestHelper helper) {
        BlockPos east = HUB.east(), west = HUB.west(), ashore = new BlockPos(1, 1, 1);
        helper.setBlock(HUB, Blocks.SLIME_BLOCK);
        intercom(helper, east, Direction.EAST, true);
        intercom(helper, west, Direction.WEST, false);
        intercom(helper, ashore, Direction.EAST, true);

        UUID[] ids = new UUID[3];
        AtomicInteger[] heard = new AtomicInteger[3];
        helper.runAtTickTime(10, () -> {
            ids[0] = id(helper, east);
            ids[1] = id(helper, west);
            ids[2] = id(helper, ashore);
            for (int i = 0; i < 3; i++) heard[i] = count(speaker(helper, ids[i]));
            say(speaker(helper, ids[0]).getLocation());
        });
        helper.runAtTickTime(15, () -> {
            for (AtomicInteger one : heard) helper.assertTrue(one.get() == 0, "One spoke without being aboard anything");
            MovingDishArrayTest.bearing(helper);
        });
        helper.runAtTickTime(50, () -> {
            helper.assertBlockPresent(Blocks.AIR, east);
            for (int i = 0; i < 3; i++) heard[i] = count(speaker(helper, ids[i]));
            say(speaker(helper, ids[0]).getLocation());
        });
        helper.runAtTickTime(55, () -> {
            helper.assertTrue(heard[1].getAndSet(0) == 1, "The other end did not hear it");
            helper.assertTrue(heard[0].get() == 0, "It repeats what was said into it");
            helper.assertTrue(heard[2].get() == 0, "It was heard on the ground");

            // Only the one that is off is within reach of this.
            BlockPos at = speaker(helper, ids[1]).getLocation().blockPos();
            var found = helper.getLevel().getEntitiesOfClass(AbstractContraptionEntity.class, new AABB(helper.absolutePos(HUB)).inflate(2));
            helper.assertTrue(found.size() == 1, "There are " + found.size() + " contraptions");
            AbstractContraptionEntity entity = found.getFirst();
            BlockPos local = null;
            for (var block : entity.getContraption().getBlocks().values()) {
                if (block.state().getBlock() instanceof IntercomBlock && block.state().getValue(IntercomBlock.TALKING)) local = block.pos();
            }
            helper.assertTrue(entity.handlePlayerInteraction(helper.makeMockPlayer(GameType.CREATIVE), local, Direction.UP, InteractionHand.MAIN_HAND), "It cannot be switched aboard " + at);
        });
        helper.runAtTickTime(60, () -> say(speaker(helper, ids[0]).getLocation()));
        helper.runAtTickTime(65, () -> {
            helper.assertTrue(heard[1].get() == 0, "It was heard after being switched off");
            helper.succeed();
        });
    }

    @GameTest(template = "field", timeoutTicks = 100)
    public static void intercomWorksOnVehicle(SimpleRadioTestHelper helper) {
        for (int x = 1; x <= 7; x++) helper.setBlock(new BlockPos(x, 2, 4), Blocks.STONE);
        BlockPos front = new BlockPos(1, 3, 4), back = new BlockPos(7, 3, 4);
        intercom(helper, front, Direction.EAST, true);
        intercom(helper, back, Direction.WEST, false);
        intercom(helper, new BlockPos(7, 1, 1), Direction.WEST, false);

        UUID[] ids = new UUID[3];
        AtomicInteger[] heard = new AtomicInteger[2];
        helper.runAtTickTime(10, () -> {
            ids[0] = id(helper, front);
            ids[1] = id(helper, back);
            ids[2] = id(helper, new BlockPos(7, 1, 1));
            List<BlockPos> blocks = new ArrayList<>();
            for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(1, 2, 4), new BlockPos(7, 3, 4))) {
                if (!helper.getBlockState(pos).isAir()) blocks.add(helper.absolutePos(pos));
            }
            SubLevelAssemblyHelper.assembleBlocks(helper.getLevel(), helper.absolutePos(new BlockPos(4, 2, 4)), blocks, BoundingBox3i.from(blocks));
        });
        helper.runAtTickTime(40, () -> {
            heard[0] = count(speaker(helper, ids[1]));
            heard[1] = count(speaker(helper, ids[2]));
            say(speaker(helper, ids[0]).getLocation());
        });
        helper.runAtTickTime(45, () -> {
            helper.assertTrue(heard[0].get() == 1, "The other end did not hear it");
            helper.assertTrue(heard[1].get() == 0, "It was heard on the ground");
            helper.succeed();
        });
    }

    /** Puts a train at the station by hand, as running one there takes a whole railway. */
    private static void trainAt(StationBlockEntity block, GlobalStation station) {
        try {
            var field = TrackTargetingBehaviour.class.getDeclaredField("edgePoint");
            field.setAccessible(true);
            field.set(block.edgePoint, station);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(e);
        }
    }

    @GameTest(template = "field", timeoutTicks = 100)
    public static void trainSetsOffAnnouncement(SimpleRadioTestHelper helper) {
        BlockPos stationPos = new BlockPos(4, 1, 4), announcerPos = stationPos.east();
        helper.setBlock(stationPos, BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("create", "track_station")));
        helper.setBlock(announcerPos, SimpleRadioBlocks.ANNOUNCER);
        AnnouncerBlockEntity announcer = helper.getBlockEntity(announcerPos);
        StationBlockEntity block = (StationBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(stationPos));

        Train train = new Train(UUID.randomUUID(), UUID.randomUUID(), null, List.of(), List.of(), false, 0);
        GlobalStation station = new GlobalStation();
        station.id = UUID.randomUUID();
        train.navigation.distanceToDestination = 20;
        train.navigation.destination = station;

        int[] played = {0};
        Mode[] last = {Mode.IDLE};
        helper.onEachTick(() -> {
            if (block.getStation() != station) trainAt(block, station);
            if (announcer.getMode() == Mode.PLAYING && last[0] != Mode.PLAYING) played[0]++;
            last[0] = announcer.getMode();
        });
        helper.runAtTickTime(5, () -> {
            announcer.toggleRecording();
            byte[] frame = CommonRadioPlugin.serverApi.createEncoder().encode(new short[960]);
            for (int i = 0; i < 5; i++) ServerSimpleRadioApi.getInstance().sendAudio(WorldlyPosition.of(helper.absolutePos(announcerPos), helper.getLevel()), new UUID(1, 1), frame);
        });
        helper.runAtTickTime(8, announcer::toggleRecording);
        helper.runAtTickTime(25, () -> {
            helper.assertTrue(played[0] == 0, "It played without a train");
            station.nearestTrain = new WeakReference<>(train);
        });
        helper.runAtTickTime(60, () -> {
            helper.assertTrue(played[0] == 1, "It played " + played[0] + " times for one train");
            station.nearestTrain = new WeakReference<>(null);
        });
        helper.runAtTickTime(75, () -> station.nearestTrain = new WeakReference<>(train));
        helper.runAtTickTime(95, () -> {
            helper.assertTrue(played[0] == 2, "It did not play when the train came back");
            helper.succeed();
        });
    }
}
