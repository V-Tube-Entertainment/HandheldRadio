package com.envarcade.handheldradio.gametest.tests;

import com.envarcade.handheldradio.CommonSimpleRadio;
import com.envarcade.handheldradio.ServerSimpleRadioApi;
import com.envarcade.handheldradio.core.registry.blocks.DishArrayBlockEntity;
import com.envarcade.handheldradio.gametest.SimpleRadioTestHelper;
import com.envarcade.handheldradio.gametest.TestHolder;
import com.envarcade.handheldradio.radio.RadioArrayReceiver;
import com.simibubi.create.content.contraptions.ControlledContraptionEntity;
import dev.ryanhcode.sable.api.SubLevelAssemblyHelper;
import dev.ryanhcode.sable.api.physics.handle.RigidBodyHandle;
import dev.ryanhcode.sable.companion.math.BoundingBox3i;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaterniond;
import org.joml.Vector3d;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * A dish array on a bearing that is itself on a vehicle, so that two things turn it at once.
 */
@TestHolder(namespace = CommonSimpleRadio.ID, dir = "dish", name = "vehicle_bearing")
public class VehicleBearingTest {
    private static final BlockPos MIDDLE = new BlockPos(4, 4, 4);

    @GameTest(template = "field", timeoutTicks = 200)
    public static void bearingOnVehicleTurnsArray(SimpleRadioTestHelper helper) {
        DishArrayBlockEntity array = DishArrayTest.build(helper, MIDDLE, Direction.EAST, 1, "912.33");
        for (int x = 2; x <= 6; x++) for (int z = 2; z <= 6; z++) {
            if (x != 4 || z != 4) helper.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
        }
        UUID id = array.id;

        ServerSubLevel[] vehicle = new ServerSubLevel[1];
        helper.runAtTickTime(12, () -> {
            helper.assertTrue(array.size == 3, "The array did not form");
            MovingDishArrayTest.bearing(helper);

            List<BlockPos> blocks = new ArrayList<>();
            for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(0, 1, 0), new BlockPos(8, 6, 8))) {
                if (!helper.getBlockState(pos).isAir()) blocks.add(helper.absolutePos(pos));
            }
            vehicle[0] = SubLevelAssemblyHelper.assembleBlocks(
                    helper.getLevel(), helper.absolutePos(new BlockPos(4, 1, 4)), blocks, BoundingBox3i.from(blocks)
            );
        });
        helper.runAtTickTime(30, () -> {
            Vector3d target = new Vector3d(vehicle[0].logicalPose().position()).add(0, 60, 0);
            RigidBodyHandle.of(vehicle[0]).teleport(target, new Quaterniond().rotateY(Math.toRadians(90)));
        });
        helper.runAtTickTime(34, () -> {
            Vector3d stored = vehicle[0].logicalPose().transformPositionInverse(new Vector3d(vehicle[0].logicalPose().position()));
            var found = helper.getLevel().getEntitiesOfClass(ControlledContraptionEntity.class, new AABB(BlockPos.containing(stored.x, stored.y, stored.z)).inflate(10));
            helper.assertTrue(found.size() == 1, "The bearing is turning " + found.size() + " structures");

            RadioArrayReceiver receiver = (RadioArrayReceiver) ServerSimpleRadioApi.getInstance().getRouter(id, "RadioArrayReceiver");
            helper.assertTrue(receiver != null && receiver.isActive() && receiver.carrier != null, "The array is not being carried");

            Vec3 onBearing = found.get(0).applyRotation(new Vec3(1, 0, 0), 1);
            Vector3d expected = vehicle[0].logicalPose().orientation().transform(new Vector3d(onBearing.x, onBearing.y, onBearing.z));
            double turned = Math.toDegrees(expected.angle(vehicle[0].logicalPose().orientation().transform(new Vector3d(1, 0, 0))));
            helper.assertTrue(turned > 5, "The bearing has only turned " + turned + " degrees");
            double error = Math.toDegrees(expected.angle(new Vector3d(receiver.getAim())));
            helper.assertTrue(error < 5, "The aim is " + error + " degrees off");

            double distance = new Vector3d(receiver.getLocation()).distance(vehicle[0].logicalPose().position());
            helper.assertTrue(distance < 6, "The router is " + distance + " blocks from the vehicle");
            helper.succeed();
        });
    }
}
