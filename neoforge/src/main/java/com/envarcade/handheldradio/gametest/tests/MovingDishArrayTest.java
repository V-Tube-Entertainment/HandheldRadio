package com.envarcade.handheldradio.gametest.tests;

import com.envarcade.handheldradio.CommonSimpleRadio;
import com.envarcade.handheldradio.ServerSimpleRadioApi;
import com.envarcade.handheldradio.central.Socket;
import com.envarcade.handheldradio.core.registry.SimpleRadioBlocks;
import com.envarcade.handheldradio.core.registry.blocks.DishArrayBlockEntity;
import com.envarcade.handheldradio.core.registry.entities.Wire;
import com.envarcade.handheldradio.gametest.SimpleRadioTestHelper;
import com.envarcade.handheldradio.gametest.TestHolder;
import com.envarcade.handheldradio.radio.*;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.api.equipment.goggles.IProxyHoveringInformation;
import com.simibubi.create.content.contraptions.ControlledContraptionEntity;
import com.simibubi.create.content.contraptions.bearing.IBearingBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Dish arrays turned by a powered mechanical bearing.
 */
@TestHolder(namespace = CommonSimpleRadio.ID, dir = "dish", name = "moving_arrays")
public class MovingDishArrayTest {
    private static final BlockPos MOTOR = new BlockPos(4, 1, 4);
    private static final BlockPos BEARING = MOTOR.above();
    private static final BlockPos MIDDLE = BEARING.above(2);
    private static final BlockPos SPEAKER = new BlockPos(7, 1, 4);

    private static Block create(String name) {
        return BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("create", name));
    }

    static void motor(SimpleRadioTestHelper helper) {
        helper.setBlock(MOTOR, create("creative_motor").defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
    }

    static void bearing(SimpleRadioTestHelper helper) {
        helper.setBlock(MOTOR, create("creative_motor").defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
        helper.setBlock(BEARING, create("mechanical_bearing").defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
    }

    /** The structure the bearing is turning. */
    private static ControlledContraptionEntity contraption(SimpleRadioTestHelper helper) {
        var found = helper.getLevel().getEntitiesOfClass(ControlledContraptionEntity.class, new AABB(helper.absolutePos(MIDDLE)).inflate(2));
        helper.assertTrue(found.size() == 1, "The bearing is turning " + found.size() + " structures");
        return found.get(0);
    }

    private static RadioArrayTransmitter transmitter(UUID id) {
        return ServerSimpleRadioApi.getInstance().getRouter(id, "RadioArrayTransmitter") instanceof RadioArrayTransmitter router ? router : null;
    }

    private static RadioArrayReceiver receiver(UUID id) {
        return ServerSimpleRadioApi.getInstance().getRouter(id, "RadioArrayReceiver") instanceof RadioArrayReceiver router ? router : null;
    }

    @GameTest(template = "field", timeoutTicks = 300)
    public static void arrayWorksOnBearing(SimpleRadioTestHelper helper) {
        DishArrayBlockEntity array = DishArrayTest.build(helper, MIDDLE, Direction.EAST, 1, "912.11");
        helper.setBlock(SPEAKER, SimpleRadioBlocks.SPEAKER);
        UUID id = array.id;

        Wire[] wire = new Wire[1];
        Vector3f[] aim = new Vector3f[1];
        AtomicInteger heard = new AtomicInteger();
        helper.runAtTickTime(15, () -> {
            helper.assertTrue(array.size == 3, "The array did not form");
            wire[0] = Wire.connect(array, (Socket) helper.getBlockEntity(SPEAKER), helper.getLevel());
            helper.assertTrue(wire[0] != null, "The wire did not connect");
            ((RadioSpeaker) ((Socket) helper.getBlockEntity(SPEAKER)).getRouter()).acceptCriteria = source -> {
                heard.incrementAndGet();
                return false;
            };
        });
        helper.runAtTickTime(20, () -> {
            receiver(id).accept(new RadioSource(UUID.randomUUID(), receiver(id).getLocation(), "minecraft:block.note_block.bell", 1));
            bearing(helper);
        });
        helper.runAtTickTime(40, () -> {
            helper.assertTrue(heard.getAndSet(0) == 1, "The speaker did not hear the array while it stood still");
            contraption(helper);

            // No glue was used, so this is the array holding itself together.
            for (BlockPos pos : BlockPos.betweenClosed(MIDDLE.offset(0, -1, -1), MIDDLE.offset(0, 1, 1))) {
                helper.assertTrue(helper.getBlockState(pos).isAir(), "Left behind: " + helper.getBlockState(pos));
            }
            helper.assertTrue(transmitter(id) != null && receiver(id) != null, "The routers are gone");
            aim[0] = new Vector3f(transmitter(id).getAim());
        });
        helper.runAtTickTime(45, () -> {
            RadioArrayTransmitter transmitter = transmitter(id);
            RadioArrayReceiver receiver = receiver(id);
            IBearingBlockEntity bearing = (IBearingBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(BEARING));

            float turned = (float) Math.toDegrees(transmitter.getAim().angle(aim[0]));
            helper.assertTrue(turned > 5, "The aim only turned " + turned + " degrees");
            Vector3f expected = new Vector3f(1, 0, 0).rotateY((float) Math.toRadians(bearing.getInterpolatedAngle(1)));
            float error = (float) Math.toDegrees(receiver.getAim().angle(expected));
            helper.assertTrue(error < 10, "The aim is " + error + " degrees away from where the bearing has turned it");
            helper.assertTrue(receiver.getLocation().blockPos().equals(helper.absolutePos(MIDDLE)), "The router is at " + receiver.getLocation());
            helper.assertTrue(receiver.isActive() && receiver.size == 3 && receiver.getPower() > 0, "The receiver is not working");

            var ahead = DishArrayTest.away(receiver.getLocation(), receiver.getAim().x * 500, 0, receiver.getAim().z * 500);
            var behind = DishArrayTest.away(receiver.getLocation(), receiver.getAim().x * -500, 0, receiver.getAim().z * -500);
            helper.assertTrue(receiver.getPower(ahead) > receiver.getPower(behind) * 10, "It is not aimed where it points");

            helper.assertTrue(wire[0].isAlive(), "The wire broke");
            receiver.accept(new RadioSource(UUID.randomUUID(), receiver.getLocation(), "minecraft:block.note_block.bell", 1));
        });
        // Garbage collection has come by several times at this point.
        helper.runAtTickTime(110, () -> {
            helper.assertTrue(heard.getAndSet(0) == 1, "The speaker did not hear the array while it was turning");
            helper.assertTrue(transmitter(id) != null && transmitter(id).isValid(), "The routers did not last");
            helper.assertTrue(wire[0].isAlive(), "The wire did not last");
            helper.setBlock(MOTOR, Blocks.AIR);
        });
        helper.runAtTickTime(140, () -> {
            helper.assertBlockPresent(SimpleRadioBlocks.DISH_ARRAY, MIDDLE);
            DishArrayBlockEntity placed = helper.getBlockEntity(MIDDLE);
            helper.assertTrue(placed.size == 3 && placed.id.equals(id), "It was put down as size " + placed.size);
            helper.assertTrue(placed.receiver == receiver(id) && placed.transmitter == transmitter(id), "The block has other routers than the ones registered");
            helper.assertTrue(receiver(id).carrier == null && receiver(id).isActive(), "The block did not take over");
            Vector3f facing = placed.getBlockState().getValue(BlockStateProperties.FACING).step();
            helper.assertTrue(receiver(id).getAim().angle(facing) < 0.01, "The aim is not where the block points");
            helper.assertTrue(wire[0].isAlive(), "The wire broke when it was put down");

            long routers = ServerSimpleRadioApi.getInstance().getRouters().stream().filter(router -> router.getReference().equals(id)).count();
            helper.assertTrue(routers == 2, "There are " + routers + " routers rather than 2");
            receiver(id).accept(new RadioSource(UUID.randomUUID(), receiver(id).getLocation(), "minecraft:block.note_block.bell", 1));
        });
        helper.runAtTickTime(160, () -> {
            helper.assertTrue(heard.get() == 1, "The speaker did not hear the array after it was put down");
            helper.succeed();
        });
    }

    /** Goggles, the wrench and the recipes made from Create's parts. */
    @GameTest(template = "field", timeoutTicks = 100)
    public static void arrayFitsInWithCreate(SimpleRadioTestHelper helper) {
        DishArrayBlockEntity array = DishArrayTest.build(helper, MIDDLE, Direction.UP, 1, "912.44");
        helper.runAtTickTime(15, () -> {
            List<Component> tooltip = new ArrayList<>();
            boolean shown = (Object) array instanceof IHaveGoggleInformation goggles && goggles.addToGoggleTooltip(tooltip, false);
            helper.assertTrue(shown && tooltip.size() == 5, "Goggles show " + tooltip);

            BlockPos panel = helper.absolutePos(MIDDLE.offset(1, 0, 1));
            var state = helper.getLevel().getBlockState(panel);
            helper.assertTrue(state.getBlock() instanceof IProxyHoveringInformation proxy
                    && proxy.getInformationSource(helper.getLevel(), panel, state).equals(array.getBlockPos()), "Panels do not lead goggles to the array");
            helper.assertTrue(state.is(BlockTags.create(ResourceLocation.fromNamespaceAndPath("create", "wrench_pickup"))), "Wrenches do not pick panels up");

            var recipes = helper.getLevel().getRecipeManager();
            for (String name : List.of("dish_array", "dish_panel")) {
                helper.assertTrue(recipes.byKey(CommonSimpleRadio.id(name + "_from_create")).isPresent(), "No Create recipe for " + name);
                helper.assertTrue(recipes.byKey(CommonSimpleRadio.id(name)).isEmpty(), "The plain recipe for " + name + " is still there");
            }
            helper.succeed();
        });
    }

    /** A contraption that has been saved and loaded picks its array back up. */
    @GameTest(template = "field", timeoutTicks = 300)
    public static void arraySurvivesReload(SimpleRadioTestHelper helper) {
        DishArrayBlockEntity array = DishArrayTest.build(helper, MIDDLE, Direction.EAST, 1, "912.22");
        UUID id = array.id;
        helper.runAtTickTime(15, () -> bearing(helper));
        helper.runAtTickTime(40, () -> {
            ControlledContraptionEntity entity = contraption(helper);
            helper.assertTrue(receiver(id) != null, "The array is not being moved");

            CompoundTag saved = new CompoundTag();
            entity.saveAsPassenger(saved);
            entity.discard();
            helper.assertTrue(receiver(id) == null, "The router outlived its contraption");
            helper.getLevel().addFreshEntity(EntityType.loadEntityRecursive(saved, helper.getLevel(), loaded -> loaded));
        });
        helper.runAtTickTime(50, () -> {
            RadioArrayReceiver receiver = receiver(id);
            helper.assertTrue(receiver != null && receiver.isActive() && receiver.size == 3, "The array did not come back");
            helper.succeed();
        });
    }
}
