package com.envarcade.handheldradio.gametest.tests;

import com.envarcade.handheldradio.CommonSimpleRadio;
import com.envarcade.handheldradio.ServerSimpleRadioApi;
import com.envarcade.handheldradio.central.AuditoryBlockEntity;
import com.envarcade.handheldradio.central.Frequency;
import com.envarcade.handheldradio.core.registry.SimpleRadioBlocks;
import com.envarcade.handheldradio.core.registry.blocks.AudioLoaderBlockEntity;
import com.envarcade.handheldradio.gametest.SimpleRadioTestHelper;
import com.envarcade.handheldradio.gametest.TestHolder;
import com.envarcade.handheldradio.routers.Router;
import com.simibubi.create.content.contraptions.AssemblyException;
import com.simibubi.create.content.contraptions.OrientedContraptionEntity;
import com.simibubi.create.content.contraptions.StructureTransform;
import com.simibubi.create.content.contraptions.bearing.BearingContraption;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.phys.AABB;

import java.util.UUID;

/**
 * Radios picked up and put back down by ordinary Create contraptions, which carry blocks as an entity.
 */
@TestHolder(namespace = CommonSimpleRadio.ID, dir = "moving", name = "contraptions")
public class ContraptionTest {
    private static final BlockPos BEARING = new BlockPos(2, 2, 2);
    private static final BlockPos RADIO = new BlockPos(1, 3, 2);
    private static final BlockPos LOADER = new BlockPos(3, 3, 2);

    @GameTest(template = "platform", timeoutTicks = 200)
    public static void radioSurvivesContraption(SimpleRadioTestHelper helper) {
        helper.setBlock(new BlockPos(2, 3, 2), Blocks.SLIME_BLOCK);
        helper.setBlock(RADIO, SimpleRadioBlocks.RADIO);
        helper.setBlock(LOADER, SimpleRadioBlocks.AUDIO_LOADER);
        ((AudioLoaderBlockEntity) helper.getBlockEntity(LOADER)).setRecord(new ItemStack(Items.MUSIC_DISC_CAT));

        UUID[] id = new UUID[1];
        BearingContraption contraption = new BearingContraption(false, Direction.UP);
        helper.runAtTickTime(2, () -> {
            AuditoryBlockEntity radio = helper.getBlockEntity(RADIO);
            radio.frequency = ServerSimpleRadioApi.getInstance().frequencies().getOrCreate("902.22", Frequency.Modulation.FREQUENCY);
            id[0] = radio.id;
        });
        helper.runAtTickTime(10, () -> {
            helper.assertTrue(ServerSimpleRadioApi.getInstance().getRouter(id[0]) != null, "The radio never started");
            try {
                helper.assertTrue(contraption.assemble(helper.getLevel(), helper.absolutePos(BEARING)), "Nothing was assembled");
            } catch (AssemblyException e) {
                throw new RuntimeException(e);
            }
            contraption.removeBlocksFromWorld(helper.getLevel(), BlockPos.ZERO);
            contraption.startMoving(helper.getLevel());

            // Creating the entity prepares the contraption's storage. It never has to join the level for that.
            OrientedContraptionEntity.create(helper.getLevel(), contraption, Direction.NORTH);
        });
        helper.runAtTickTime(40, () -> {
            helper.assertBlockPresent(Blocks.AIR, RADIO);
            helper.assertTrue(ServerSimpleRadioApi.getInstance().getRouter(id[0]) == null, "A router was left behind");

            // Put it back down half a turn round and two blocks up.
            contraption.addBlocksToWorld(helper.getLevel(), new StructureTransform(
                    contraption.anchor.above(2), Direction.Axis.Y, Rotation.CLOCKWISE_180, Mirror.NONE
            ));
        });
        helper.runAtTickTime(50, () -> {
            BlockPos radio = LOADER.above(2), loader = RADIO.above(2);
            helper.assertBlockPresent(SimpleRadioBlocks.RADIO, radio);
            helper.assertBlockPresent(SimpleRadioBlocks.AUDIO_LOADER, loader);

            Router router = ServerSimpleRadioApi.getInstance().getRouter(id[0]);
            helper.assertTrue(router != null, "The radio did not start again");
            helper.assertTrue(router.getLocation().blockPos().equals(helper.absolutePos(radio)), "The router is at " + router.getLocation());
            Frequency frequency = ServerSimpleRadioApi.getInstance().frequencies().get("902.22", Frequency.Modulation.FREQUENCY);
            helper.assertTrue(frequency != null && frequency.getReceiver(id[0]) != null, "The radio is no longer tuned in");

            helper.assertTrue(((AudioLoaderBlockEntity) helper.getBlockEntity(loader)).hasRecord(), "The disc was lost");
            int dropped = helper.getLevel().getEntitiesOfClass(
                    ItemEntity.class, new AABB(helper.absolutePos(LOADER)).inflate(5), item -> item.getItem().is(Items.MUSIC_DISC_CAT)
            ).size();
            helper.assertTrue(dropped == 0, "The disc was duplicated");
            helper.succeed();
        });
    }
}
