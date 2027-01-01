package com.envarcade.handheldradio.gametest.tests;

import com.envarcade.handheldradio.CommonSimpleRadio;
import com.envarcade.handheldradio.ServerSimpleRadioApi;
import com.envarcade.handheldradio.central.Frequency;
import com.envarcade.handheldradio.central.WorldlyPosition;
import com.envarcade.handheldradio.core.registry.SimpleRadioItems;
import com.envarcade.handheldradio.gametest.SimpleRadioTestHelper;
import com.envarcade.handheldradio.gametest.TestHolder;
import com.envarcade.handheldradio.radio.*;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import static com.envarcade.handheldradio.core.SimpleRadioComponents.*;

/** What becomes of a voice between the microphone and the listener. */
@TestHolder(namespace = CommonSimpleRadio.ID, dir = "dish", name = "voices")
public class VoiceTest {
    private static final BlockPos FIRST = new BlockPos(1, 2, 1), SECOND = new BlockPos(7, 2, 7);

    private static List<byte[]> speech(int frames) {
        List<byte[]> speech = new ArrayList<>();
        var encoder = CommonRadioPlugin.serverApi.createEncoder();
        for (int i = 0; i < frames; i++) {
            short[] audio = new short[960];
            for (int sample = 0; sample < audio.length; sample++) audio[sample] = (short) (Math.sin((i * 960 + sample) / 20d) * 9000);
            speech.add(encoder.encode(audio));
        }
        encoder.close();
        return speech;
    }

    /** @return how many frames somebody can hear, out of everything this plays until it stops. */
    private static int play(VoiceStream stream) {
        int audible = 0;
        for (int i = 0; i < 1000; i++) {
            short[] audio = stream.get();
            if (audio == null) return audible;
            if (CommonRadioPlugin.isAudioValid(audio)) audible++;
        }
        return -1;
    }

    @GameTest(template = "field", timeoutTicks = 100)
    public static void voiceKeepsItsPace(SimpleRadioTestHelper helper) {
        VoiceStream stream = new VoiceStream(UUID.randomUUID());
        List<byte[]> speech = speech(50);

        // Everything arrives directly and, a little later, through a relay.
        for (int i = 0; i < speech.size() + 5; i++) {
            if (i < speech.size()) helper.assertTrue(stream.offer(speech.get(i), 0, 1, false, false) != null, "Frame " + i + " was refused");
            if (i >= 5) helper.assertTrue(stream.offer(speech.get(i - 5), 0, 1, false, false) == null, "Frame " + (i - 5) + " was let in twice");
        }
        stream.finish();
        helper.assertTrue(stream.start() && !stream.start(), "It does not start once");
        int heard = play(stream);
        helper.assertTrue(heard == 50, "50 frames came out as " + heard);
        helper.assertTrue(!stream.start(), "There is more to play");

        // Somebody who is talking is not left behind for good when the server stutters.
        for (byte[] frame : speech(50)) stream.offer(frame, 0, 1, false, true);
        stream.finish();
        stream.start();
        heard = play(stream);
        helper.assertTrue(heard > 5 && heard < 20, "It fell " + heard + " frames behind");
        stream.close();
        helper.succeed();
    }

    /** Through the voice chat's own player, against the clock. */
    @GameTest(template = "field", timeoutTicks = 200)
    public static void sentenceLastsAsLong(SimpleRadioTestHelper helper) {
        List<Long> times = Collections.synchronizedList(new ArrayList<>());
        VoiceStream stream = new VoiceStream(UUID.randomUUID()) {
            @Override
            public synchronized short[] get() {
                short[] audio = super.get();
                if (audio != null && CommonRadioPlugin.isAudioValid(audio)) times.add(System.nanoTime());
                return audio;
            }
        };
        Vec3 at = helper.absolutePos(FIRST).getCenter();
        var api = CommonRadioPlugin.serverApi;
        for (byte[] frame : speech(50)) {
            stream.offer(frame, 0, 1, false, false);
            stream.offer(frame, 0, 1, false, false);
        }
        stream.finish();
        helper.assertTrue(stream.start(), "It does not start");
        stream.play(api.createLocationalAudioChannel(UUID.randomUUID(), api.fromServerLevel(helper.getLevel()), api.createPosition(at.x, at.y, at.z)));

        helper.succeedWhen(() -> {
            helper.assertTrue(times.size() == 50 && stream.getChannel() == null, "It is still playing, after " + times.size() + " frames");
            long took = (times.getLast() - times.getFirst()) / 1_000_000;
            helper.assertTrue(took > 900 && took < 1300, "A second of speech took " + took + " ms");
            stream.close();
        });
    }

    @GameTest(template = "field", timeoutTicks = 100)
    public static void clearestCopyIsHeard(SimpleRadioTestHelper helper) {
        float[] activity = new float[3];
        for (int order = 0; order < 3; order++) {
            VoiceStream stream = new VoiceStream(UUID.randomUUID());
            for (byte[] frame : speech(5)) {
                if (order != 1) stream.offer(frame, 90, 1, false, false);
                if (order != 2) stream.offer(frame, 0, 1, false, false);
                if (order == 1) stream.offer(frame, 90, 1, false, false);
            }
            stream.finish();
            stream.start();
            for (short[] audio; (audio = stream.get()) != null; ) activity[order] += CommonRadioPlugin.analyzeActivity(audio);
            stream.close();
        }
        helper.assertTrue(activity[2] < activity[0] / 2, "A bad signal is as clear as a good one");
        helper.assertTrue(Math.abs(activity[0] - activity[1]) < activity[0] / 10, "It depends on which arrives first");
        helper.succeed();
    }

    @GameTest(template = "field", timeoutTicks = 100)
    public static void everyoneIsToldApart(SimpleRadioTestHelper helper) {
        WorldlyPosition at = WorldlyPosition.of(helper.absolutePos(FIRST), helper.getLevel());
        UUID one = UUID.randomUUID(), other = UUID.randomUUID(), microphone = UUID.randomUUID();
        RadioSource first = new RadioSource(one, at, new byte[0], 1), second = new RadioSource(other, at, new byte[0], 1);
        for (RadioSource source : List.of(first, second)) {
            source.delegate(microphone); // by the block, and by its listener
            source.delegate(microphone);
        }
        helper.assertTrue(first.getRealOwner().equals(one) && second.getRealOwner().equals(other), "Two people at a microphone became one");
        helper.assertTrue(!RadioSource.streamOf(first).equals(RadioSource.streamOf(second)), "They share a stream");
        helper.assertTrue(!RadioSpeaker.isMeantFor(one, first.getRealOwner()), "Somebody has to hear themselves");
        helper.assertTrue(RadioSpeaker.isMeantFor(other, first.getRealOwner()), "Nobody can hear them");
        helper.succeed();
    }

    private static ItemStack drop(SimpleRadioTestHelper helper, BlockPos pos, String frequency) {
        ItemStack stack = new ItemStack(SimpleRadioItems.TRANSCEIVER);
        stack.set(FREQUENCY, frequency);
        stack.set(MODULATION, Frequency.Modulation.FREQUENCY);
        Vec3 at = helper.absolutePos(pos).getCenter();
        ItemEntity item = new ItemEntity(helper.getLevel(), at.x, at.y, at.z, stack, 0, 0, 0);
        item.setNoGravity(true);
        item.setPickUpDelay(1000);
        helper.getLevel().addFreshEntity(item);
        return item.getItem();
    }

    private static List<Source> heard(SimpleRadioTestHelper helper, ItemStack stack) {
        List<Source> heard = new ArrayList<>();
        RadioSpeaker speaker = (RadioSpeaker) ServerSimpleRadioApi.getInstance().speakers().get((UUID) stack.get(REFERENCE));
        helper.assertTrue(speaker != null, "A radio has no speaker");
        speaker.acceptCriteria = source -> {
            heard.add(source);
            return false;
        };
        return heard;
    }

    @GameTest(template = "field", timeoutTicks = 100)
    public static void handheldHearsOnce(SimpleRadioTestHelper helper) {
        ItemStack near = drop(helper, FIRST, "916.11"), same = drop(helper, FIRST, "916.12"), far = drop(helper, SECOND, "916.11");
        helper.runAtTickTime(10, () -> {
            List<Source> own = heard(helper, near), others = heard(helper, far);
            WorldlyPosition mouth = WorldlyPosition.of(helper.absolutePos(FIRST), helper.getLevel());
            helper.assertTrue(ServerSimpleRadioApi.getInstance().listeners().getAt(mouth).size() == 2, "One of two radios in the same place does not listen");

            UUID voice = UUID.randomUUID();
            ServerSimpleRadioApi.getInstance().sendAudio(mouth, voice, speech(1).getFirst());
            helper.runAfterDelay(5, () -> {
                helper.assertTrue(others.size() == 1, "The other radio got it " + others.size() + " times");
                helper.assertTrue(others.getFirst().getRealOwner().equals(voice), "It does not know whose voice it is");
                helper.assertTrue(own.isEmpty(), "The radio repeats what is said into it");
                helper.succeed();
            });
        });
    }
}
