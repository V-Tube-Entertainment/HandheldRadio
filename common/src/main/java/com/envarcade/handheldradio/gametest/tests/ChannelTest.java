package com.envarcade.handheldradio.gametest.tests;

import com.envarcade.handheldradio.CommonSimpleRadio;
import com.envarcade.handheldradio.ServerSimpleRadioApi;
import com.envarcade.handheldradio.central.AuditoryBlockEntity;
import com.envarcade.handheldradio.central.Frequency;
import com.envarcade.handheldradio.central.Socket;
import com.envarcade.handheldradio.central.WorldlyPosition;
import com.envarcade.handheldradio.core.registry.CatalystRegistry;
import com.envarcade.handheldradio.core.registry.SimpleRadioBlocks;
import com.envarcade.handheldradio.core.registry.SimpleRadioFrequencing;
import com.envarcade.handheldradio.core.registry.SimpleRadioItems;
import com.envarcade.handheldradio.core.registry.blocks.AnnouncerBlock.Mode;
import com.envarcade.handheldradio.core.registry.blocks.AnnouncerBlockEntity;
import com.envarcade.handheldradio.core.registry.blocks.DistressBeaconBlock;
import com.envarcade.handheldradio.core.registry.blocks.DistressBeaconBlockEntity;
import com.envarcade.handheldradio.core.registry.blocks.RelayBlockEntity;
import com.envarcade.handheldradio.core.registry.entities.Wire;
import com.envarcade.handheldradio.core.registry.items.CipherKeyItem;
import com.envarcade.handheldradio.gametest.SimpleRadioTestHelper;
import com.envarcade.handheldradio.gametest.TestHolder;
import com.envarcade.handheldradio.radio.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static com.envarcade.handheldradio.core.SimpleRadioComponents.*;

/** Keys, distress beacons and announcements. */
@TestHolder(namespace = CommonSimpleRadio.ID, dir = "dish", name = "channels")
public class ChannelTest {
    private static final BlockPos FIRST = new BlockPos(2, 2, 2), SECOND = new BlockPos(6, 2, 6);

    private static Frequency frequency(String name) {
        return ServerSimpleRadioApi.getInstance().frequencies().getOrCreate(name, Frequency.Modulation.FREQUENCY);
    }

    private static RadioReceiver receiver(Frequency frequency, WorldlyPosition at) {
        RadioReceiver receiver = (RadioReceiver) frequency.addReceiver(UUID.randomUUID(), at);
        receiver.frequencingType(SimpleRadioFrequencing.RECEIVER);
        receiver.carrier = () -> true;
        return receiver;
    }

    /** What a speaker behind the receiver is given. */
    private static List<RadioSource> listen(RadioReceiver receiver) {
        List<RadioSource> heard = new ArrayList<>();
        RadioRouter end = new RadioRouter(receiver.getLocation());
        end.setAcceptingCriteria(source -> {
            heard.add((RadioSource) source);
            return false;
        });
        receiver.addRouter(end);
        return heard;
    }

    @GameTest(template = "field", timeoutTicks = 100)
    public static void keyDecidesWhoUnderstands(SimpleRadioTestHelper helper) {
        Frequency frequency = frequency("915.11");
        WorldlyPosition at = WorldlyPosition.of(helper.absolutePos(FIRST), helper.getLevel()), there = WorldlyPosition.of(helper.absolutePos(SECOND), helper.getLevel());
        UUID key = UUID.randomUUID();
        RadioTransmitter transmitter = SignalTest.station(frequency, at);
        RadioReceiver open = receiver(frequency, there), same = receiver(frequency, there), other = receiver(frequency, there);
        same.setCipher(key);
        other.setCipher(UUID.randomUUID());
        List<List<RadioSource>> heard = List.of(listen(open), listen(same), listen(other));

        transmitter.setCipher(key);
        transmitter.accept(new RadioSource(UUID.randomUUID(), at, "minecraft:block.note_block.bell", 1));
        for (List<RadioSource> one : heard) helper.assertTrue(one.size() == 1, "A receiver got " + one.size() + " signals");
        helper.assertTrue(heard.get(0).getFirst().cipher != null, "It can be understood without a key");
        helper.assertTrue(heard.get(1).getFirst().cipher == null, "It cannot be understood with the key");
        helper.assertTrue(heard.get(2).getFirst().cipher != null, "It can be understood with another key");

        transmitter.setCipher(null);
        transmitter.accept(new RadioSource(UUID.randomUUID(), at, "minecraft:block.note_block.bell", 1));
        for (List<RadioSource> one : heard) helper.assertTrue(one.size() == 2 && one.get(1).cipher == null, "Something sent openly was not understood");

        for (RadioReceiver receiver : List.of(open, same, other)) frequency.removeReceiver(receiver);
        frequency.removeTransmitter(transmitter);

        short[] audio = new short[960];
        for (int i = 0; i < audio.length; i++) audio[i] = (short) (Math.sin(i / 9d) * 12000);
        short[] scrambled = audio.clone();
        RadioSpeaker.scramble(scrambled);
        double product = 0, a = 0, b = 0;
        for (int i = 0; i < audio.length; i++) {
            product += (double) audio[i] * scrambled[i];
            a += (double) audio[i] * audio[i];
            b += (double) scrambled[i] * scrambled[i];
        }
        helper.assertTrue(b > 0 && Math.abs(product / Math.sqrt(a * b)) < 0.2, "The static still has the original in it");
        helper.succeed();
    }

    @GameTest(template = "field", timeoutTicks = 100)
    public static void relayPassesOnWhatItCannotRead(SimpleRadioTestHelper helper) {
        helper.setBlock(FIRST, SimpleRadioBlocks.RELAY);
        for (Direction side : Direction.Plane.HORIZONTAL) helper.setBlock(FIRST.relative(side), Blocks.STONE);
        RelayBlockEntity relay = helper.getBlockEntity(FIRST);
        relay.frequency = frequency("915.22");
        relay.catalyst = CatalystRegistry.getCatalysts().getFirst();

        helper.runAtTickTime(10, () -> {
            WorldlyPosition tower = WorldlyPosition.of(helper.absolutePos(FIRST), helper.getLevel());
            UUID key = UUID.randomUUID();
            RadioTransmitter transmitter = SignalTest.station(relay.frequency, DishArrayTest.away(tower, 2200, 0, 0));
            RadioReceiver far = receiver(relay.frequency, DishArrayTest.away(tower, -2200, 0, 0));
            far.setCipher(key);
            List<RadioSource> heard = listen(far);

            transmitter.setCipher(key);
            transmitter.accept(new RadioSource(UUID.randomUUID(), transmitter.getLocation(), "minecraft:block.note_block.bell", 1));
            SignalReport arrives = SignalReport.measure(transmitter, (RadioReceiver) relay.receiver), leaves = SignalReport.measure((RadioTransmitter) relay.transmitter, far);
            boolean understood = heard.size() == 1 && heard.getFirst().relayHops == 1 && heard.getFirst().cipher == null;
            relay.frequency.removeReceiver(far);
            relay.frequency.removeTransmitter(transmitter);
            helper.assertTrue(understood, "It did not come through the relay readable: " + heard.size() + " " + arrives + " " + leaves);
            helper.succeed();
        });
    }

    @GameTest(template = "field", timeoutTicks = 100)
    public static void keyLocksRadios(SimpleRadioTestHelper helper) {
        helper.setBlock(FIRST, SimpleRadioBlocks.RADIO);
        AuditoryBlockEntity radio = helper.getBlockEntity(FIRST);
        radio.frequency = frequency("915.33");
        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        ItemStack key = new ItemStack(SimpleRadioItems.CIPHER_KEY), copy = new ItemStack(SimpleRadioItems.CIPHER_KEY);

        helper.runAtTickTime(10, () -> {
            player.setItemInHand(InteractionHand.MAIN_HAND, key);
            key.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
            UUID cipher = key.get(CIPHER);
            helper.assertTrue(cipher != null, "The key was not cut");

            player.setItemInHand(InteractionHand.OFF_HAND, copy);
            key.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
            helper.assertTrue(cipher.equals(copy.get(CIPHER)), "The key was not copied");

            ItemStack handheld = new ItemStack(SimpleRadioItems.TRANSCEIVER);
            player.setItemInHand(InteractionHand.OFF_HAND, handheld);
            key.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
            helper.assertTrue(cipher.equals(handheld.get(CIPHER)), "The transceiver was not locked");

            BlockPos pos = helper.absolutePos(FIRST);
            UseOnContext context = new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(pos.getCenter(), Direction.UP, pos, false));
            key.useOn(context);
            helper.assertTrue(cipher.equals(radio.cipher) && cipher.equals(((RadioRouter) radio.receiver).cipher), "The radio was not locked");

            var registries = helper.getLevel().registryAccess();
            CompoundTag saved = radio.saveWithoutMetadata(registries);
            helper.assertTrue(saved.hasUUID("cipher") && saved.getUUID("cipher").equals(cipher), "The lock is not saved");
            helper.assertTrue(!radio.getUpdateTag(registries).contains("cipher"), "The key is sent to everyone");
            ItemStack dropped = new ItemStack(SimpleRadioItems.RADIO);
            radio.saveToItem(dropped, registries);
            helper.assertTrue(cipher.equals(dropped.get(CIPHER)), "The lock is lost when it is picked up");

            key.useOn(context);
            helper.assertTrue(radio.cipher == null && ((RadioRouter) radio.receiver).cipher == null, "The radio was not unlocked");
            helper.assertTrue(CipherKeyItem.toggle(handheld, cipher) == null, "The transceiver was not unlocked");
            helper.succeed();
        });
    }

    @GameTest(template = "field", timeoutTicks = 300)
    public static void beaconRepeatsWhilePowered(SimpleRadioTestHelper helper) {
        helper.setBlock(FIRST, SimpleRadioBlocks.DISTRESS_BEACON);
        DistressBeaconBlockEntity beacon = helper.getBlockEntity(FIRST);
        beacon.frequency = frequency("915.44");
        RadioReceiver receiver = receiver(beacon.frequency, DishArrayTest.away(WorldlyPosition.of(helper.absolutePos(FIRST), helper.getLevel()), 2000, 0, 0));
        List<RadioSource> heard = listen(receiver);

        helper.runAtTickTime(20, () -> {
            helper.assertTrue(heard.isEmpty() && !beacon.transmitter.isActive(), "It calls without having been switched on");
            helper.setBlock(FIRST.east(), Blocks.REDSTONE_BLOCK);
        });
        helper.runAtTickTime(20 + 2 * DistressBeaconBlockEntity.INTERVAL + 20, () -> {
            helper.assertBlockProperty(FIRST, DistressBeaconBlock.LIT, true);
            helper.assertTrue(heard.size() == 3, "It called " + heard.size() + " times");
            helper.assertTrue(heard.stream().allMatch(source -> source.sound.equals("handheldradio:distress_signal")), "It sent something else");
            helper.setBlock(FIRST.east(), Blocks.AIR);
        });
        helper.runAtTickTime(20 + 2 * DistressBeaconBlockEntity.INTERVAL + 25, () -> {
            helper.assertTrue(!beacon.transmitter.isActive(), "It is still on the air");
            beacon.frequency.removeReceiver(receiver);
            helper.succeed();
        });
    }

    @GameTest(template = "field", timeoutTicks = 200)
    public static void announcerRepeatsMessage(SimpleRadioTestHelper helper) {
        helper.setBlock(FIRST, SimpleRadioBlocks.ANNOUNCER);
        helper.setBlock(SECOND, SimpleRadioBlocks.SPEAKER);
        AnnouncerBlockEntity announcer = helper.getBlockEntity(FIRST);

        // Three frames a tick at most, the way they arrive from a microphone, with a second of silence half way.
        List<byte[]> frames = new ArrayList<>();
        var encoder = CommonRadioPlugin.serverApi.createEncoder();
        for (int i = 0; i < 50; i++) {
            short[] audio = new short[960];
            for (int sample = 0; sample < audio.length; sample++) audio[sample] = (short) (Math.sin((i * 960 + sample) / 20d) * 9000);
            frames.add(encoder.encode(audio));
        }
        List<byte[]> heard = new ArrayList<>();
        List<Long> times = new ArrayList<>();
        UUID voice = UUID.randomUUID();
        WorldlyPosition mouth = WorldlyPosition.of(helper.absolutePos(FIRST.above()), helper.getLevel());

        helper.runAtTickTime(10, () -> {
            Wire.connect(announcer, (Socket) helper.getBlockEntity(SECOND), helper.getLevel());
            ((RadioSpeaker) ((AuditoryBlockEntity) helper.getBlockEntity(SECOND)).speaker).acceptCriteria = source -> {
                if (source.getData().length > 0) {
                    heard.add(source.getData());
                    times.add(helper.getLevel().getGameTime());
                }
                return false;
            };
            announcer.toggleRecording();
        });
        for (int half = 0; half < 2; half++) {
            for (int tick = 0; tick < 10; tick++) {
                int from = half * 25 + tick * 5 / 2, to = half * 25 + (tick + 1) * 5 / 2;
                helper.runAtTickTime(15 + half * 30 + tick, () -> frames.subList(from, to).forEach(frame -> ServerSimpleRadioApi.getInstance().sendAudio(mouth, voice, frame)));
            }
        }
        helper.runAtTickTime(60, () -> {
            helper.assertTrue(announcer.getMode() == Mode.RECORDING, "It stopped recording");
            announcer.toggleRecording();
            helper.assertTrue(heard.isEmpty(), "It passed on what was said while recording");

            VoiceRecording recording = announcer.getRecording();
            helper.assertTrue(recording.size() == 50, "It recorded " + recording.size() + " frames");
            helper.assertTrue(recording.duration() >= 1900 && recording.duration() <= 2100, "The recording lasts " + recording.duration());
            VoiceRecording loaded = VoiceRecording.load(recording.save());
            helper.assertTrue(loaded.size() == 50 && loaded.duration() == recording.duration(), "The recording is not saved");
            helper.assertTrue(!announcer.getUpdateTag(helper.getLevel().registryAccess()).contains("recording"), "The recording is sent to everyone");

            helper.setBlock(FIRST.west(), Blocks.REDSTONE_BLOCK);
        });
        helper.runAtTickTime(170, () -> { // wires take their time
            helper.assertTrue(announcer.getMode() == Mode.IDLE, "It is still playing");
            helper.assertTrue(heard.size() == 50, "The speaker heard " + heard.size() + " frames");
            for (int i = 0; i < 50; i++) helper.assertTrue(java.util.Arrays.equals(heard.get(i), frames.get(i)), "Frame " + i + " is a different one");

            // At no point may a speaker run out before the pause.
            for (int i = 0; i < 25; i++) helper.assertTrue((times.get(i) - times.getFirst()) * 50 <= i * 20, "Frame " + i + " came too late");
            long pause = times.get(25) - times.get(24);
            helper.assertTrue(pause >= 15 && pause <= 25, "The pause lasted " + pause + " ticks");
            helper.succeed();
        });
    }
}
