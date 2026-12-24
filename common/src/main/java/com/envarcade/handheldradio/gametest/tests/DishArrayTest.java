package com.envarcade.handheldradio.gametest.tests;

import com.envarcade.handheldradio.CommonSimpleRadio;
import com.envarcade.handheldradio.ServerSimpleRadioApi;
import com.envarcade.handheldradio.central.Frequency;
import com.envarcade.handheldradio.central.WorldlyPosition;
import com.envarcade.handheldradio.core.registry.CatalystRegistry;
import com.envarcade.handheldradio.core.registry.SimpleRadioBlocks;
import com.envarcade.handheldradio.core.registry.SimpleRadioFrequencing;
import com.envarcade.handheldradio.core.registry.blocks.DishArrayBlock;
import com.envarcade.handheldradio.core.registry.blocks.DishArrayBlockEntity;
import com.envarcade.handheldradio.core.registry.blocks.DishPanelBlock;
import com.envarcade.handheldradio.gametest.SimpleRadioTestHelper;
import com.envarcade.handheldradio.gametest.TestHolder;
import com.envarcade.handheldradio.radio.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.world.level.block.Blocks;

import java.util.UUID;

/**
 * Dish arrays coming together, falling apart, and being aimed.
 */
@TestHolder(namespace = CommonSimpleRadio.ID, dir = "dish", name = "arrays")
public class DishArrayTest {
    private static final BlockPos MIDDLE = new BlockPos(4, 5, 4);

    private static BlockPos cell(BlockPos middle, Direction facing, int a, int b) {
        return switch (facing.getAxis()) {
            case X -> middle.offset(0, a, b);
            case Y -> middle.offset(a, 0, b);
            case Z -> middle.offset(a, b, 0);
        };
    }

    /** Adds every ring of panels up to this radius. They are left facing any which way, as a player might. */
    public static void panels(SimpleRadioTestHelper helper, BlockPos middle, Direction facing, int radius) {
        for (int a = -radius; a <= radius; a++) {
            for (int b = -radius; b <= radius; b++) {
                BlockPos pos = cell(middle, facing, a, b);
                if (helper.getBlockState(pos).isAir()) helper.setBlock(pos, SimpleRadioBlocks.DISH_PANEL);
            }
        }
    }

    public static DishArrayBlockEntity build(SimpleRadioTestHelper helper, BlockPos middle, Direction facing, int radius, String frequency) {
        helper.setBlock(middle, SimpleRadioBlocks.DISH_ARRAY.defaultBlockState().setValue(DishArrayBlock.FACING, facing));
        panels(helper, middle, facing, radius);

        DishArrayBlockEntity array = helper.getBlockEntity(middle);
        array.frequency = ServerSimpleRadioApi.getInstance().frequencies().getOrCreate(frequency, Frequency.Modulation.FREQUENCY);
        array.catalyst = CatalystRegistry.getCatalysts().get(0);
        return array;
    }

    private static int formed(SimpleRadioTestHelper helper, Direction facing) {
        int count = 0;
        for (int a = -3; a <= 3; a++) {
            for (int b = -3; b <= 3; b++) {
                var state = helper.getBlockState(cell(MIDDLE, facing, a, b));
                if (state.getBlock() instanceof DishPanelBlock && state.getValue(DishPanelBlock.FORMED) && state.getValue(DishPanelBlock.FACING) == facing) count++;
            }
        }
        return count;
    }

    private static void assertSize(SimpleRadioTestHelper helper, DishArrayBlockEntity array, int size) {
        int panels = size == 0 ? 0 : size * size - 1;
        int formed = formed(helper, array.getBlockState().getValue(DishArrayBlock.FACING));
        helper.assertTrue(array.size == size && formed == panels, "Expected size " + size + ", but it is " + array.size + " with " + formed + " panels");
        helper.assertTrue(array.getBlockState().getValue(DishArrayBlock.FORMED) == size > 0, "The controller does not show the right state");
    }

    private static void growsAndShrinks(SimpleRadioTestHelper helper, Direction facing) {
        DishArrayBlockEntity array = build(helper, MIDDLE, facing, 0, "911.11");
        helper.runAtTickTime(15, () -> {
            assertSize(helper, array, 0);
            helper.assertTrue(!array.receiver.isActive() && !array.transmitter.isActive(), "It works without any panels");
            panels(helper, MIDDLE, facing, 1);
        });
        helper.runAtTickTime(30, () -> {
            assertSize(helper, array, 3);
            helper.assertTrue(array.receiver.isActive() && array.transmitter.isActive(), "It does not work when complete");
            panels(helper, MIDDLE, facing, 3);
        });
        helper.runAtTickTime(45, () -> {
            assertSize(helper, array, 7);
            helper.setBlock(cell(MIDDLE, facing, 3, -3), Blocks.AIR);
        });
        helper.runAtTickTime(60, () -> {
            assertSize(helper, array, 5);
            helper.setBlock(cell(MIDDLE, facing, 0, 1), Blocks.AIR);
        });
        helper.runAtTickTime(75, () -> {
            assertSize(helper, array, 0);
            panels(helper, MIDDLE, facing, 1);
        });
        helper.runAtTickTime(90, () -> {
            assertSize(helper, array, 5);
            helper.setBlock(MIDDLE, Blocks.AIR);
            helper.assertTrue(formed(helper, facing) == 0, "Panels stayed hidden after the controller was removed");
        });
        helper.runAtTickTime(95, () -> {
            helper.assertTrue(ServerSimpleRadioApi.getInstance().getRouter(array.id) == null, "A router was left behind");
            helper.succeed();
        });
    }

    @GameTest(template = "field", timeoutTicks = 200)
    public static void upwardArrayGrowsAndShrinks(SimpleRadioTestHelper helper) {
        growsAndShrinks(helper, Direction.UP);
    }

    @GameTest(template = "field", timeoutTicks = 200)
    public static void uprightArrayGrowsAndShrinks(SimpleRadioTestHelper helper) {
        growsAndShrinks(helper, Direction.WEST);
    }

    /** Two arrays side by side: neither takes panels from the other. */
    @GameTest(template = "field", timeoutTicks = 200)
    public static void neighboursKeepTheirPanels(SimpleRadioTestHelper helper) {
        DishArrayBlockEntity one = build(helper, new BlockPos(1, 3, 4), Direction.UP, 1, "911.22");
        DishArrayBlockEntity two = build(helper, new BlockPos(4, 3, 4), Direction.UP, 1, "911.22");
        helper.runAtTickTime(15, () -> {
            for (int x = 0; x <= 5; x++) for (int z = 2; z <= 6; z++) {
                if (helper.getBlockState(new BlockPos(x, 3, z)).isAir()) helper.setBlock(new BlockPos(x, 3, z), SimpleRadioBlocks.DISH_PANEL);
            }
        });
        helper.runAtTickTime(40, () -> {
            helper.assertTrue(one.size == 3 && two.size == 3, "Sizes are " + one.size + " and " + two.size);
            helper.succeed();
        });
    }

    public static WorldlyPosition away(WorldlyPosition from, double x, double y, double z) {
        return new WorldlyPosition((float) (from.x + x), (float) (from.y + y), (float) (from.z + z), from.level);
    }

    @GameTest(template = "field", timeoutTicks = 200)
    public static void arrayIsDirectional(SimpleRadioTestHelper helper) {
        DishArrayBlockEntity array = build(helper, MIDDLE, Direction.NORTH, 1, "911.33");
        helper.runAtTickTime(15, () -> {
            RadioArrayReceiver receiver = (RadioArrayReceiver) array.receiver;
            RadioArrayTransmitter transmitter = (RadioArrayTransmitter) array.transmitter;
            WorldlyPosition at = receiver.getLocation();
            WorldlyPosition ahead = away(at, 0, 0, -1000), behind = away(at, 0, 0, 1000);
            Frequency.Modulation fm = Frequency.Modulation.FREQUENCY;

            helper.assertTrue(receiver.getPower(ahead) > receiver.getPower(behind) * 10, "It hears as well from behind");
            helper.assertTrue(transmitter.getPower(fm, ahead) > transmitter.getPower(fm, behind) * 10, "It sends as well backwards");

            // A larger one reaches further, but through a narrower beam.
            WorldlyPosition aside = away(at, 260, 0, -1000);
            float small = receiver.getPower(ahead), smallAside = receiver.getPower(aside);
            receiver.size = 7;
            helper.assertTrue(receiver.getPower(ahead) > small * 5, "A 7x7 has too little reach");
            helper.assertTrue(receiver.getPower(aside) / receiver.getPower(ahead) < smallAside / small, "A 7x7 has no narrower beam");
            helper.succeed();
        });
    }

    /** What an array sends reaches everyone in its beam at the strength meant for them, and does not come back to itself. */
    @GameTest(template = "field", timeoutTicks = 200)
    public static void arrayTransmits(SimpleRadioTestHelper helper) {
        DishArrayBlockEntity array = build(helper, MIDDLE, Direction.UP, 1, "911.44");
        helper.runAtTickTime(15, () -> {
            WorldlyPosition at = array.transmitter.getLocation();
            float[] power = {-1, -1, -1};
            WorldlyPosition[] places = {away(at, 1500, 0, 0), away(at, 0, 1500, 0), away(at, 0, 1500, 0)};
            UUID[] ids = new UUID[3];
            for (int i = 0; i < 3; i++) {
                int index = i;
                ids[i] = UUID.randomUUID();
                RadioReceiver receiver = (RadioReceiver) array.frequency.addReceiver(ids[i], places[i]);
                receiver.frequencingType(SimpleRadioFrequencing.RECEIVER);
                receiver.setAcceptingCriteria(source -> {
                    power[index] = source.getPower();
                    return false;
                });
            }
            boolean[] echo = {false};
            array.receiver.setAcceptingCriteria(source -> echo[0] = true);

            array.transmitter.accept(new RadioSource(UUID.randomUUID(), at, "minecraft:block.note_block.bell", 1));
            for (UUID id : ids) array.frequency.removeReceiver(id);
            for (UUID id : ids) ServerSimpleRadioApi.getInstance().removeRouter(id);

            helper.assertTrue(!echo[0], "The array heard itself");
            helper.assertTrue(power[0] == -1, "It reached far off to the side");
            helper.assertTrue(power[1] > 0, "It did not reach a receiver straight ahead");
            helper.assertTrue(power[1] == power[2], "Receivers in the same place got " + power[1] + " and " + power[2]);
            helper.succeed();
        });
    }
}
