package com.envarcade.handheldradio.radio;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.ByteArrayTag;
import net.minecraft.nbt.Tag;

import java.util.ArrayList;
import java.util.List;

/** A message as it came from the microphone: frames of encoded audio, and when each of them is due. */
public class VoiceRecording {
    /** Milliseconds of audio in a frame. */
    private static final int FRAME = 20;
    /** Frames never arrive quite on time. Only a gap longer than this was somebody pausing. */
    private static final int PAUSE = 200;
    private static final int MAX_BYTES = 256 * 1024;

    private final List<byte[]> frames = new ArrayList<>();
    private final List<Integer> times = new ArrayList<>();
    private int start, bytes;

    /** @param at when this was heard, in milliseconds since any fixed moment */
    public void add(int at, byte[] frame) {
        if (bytes + frame.length > MAX_BYTES) return;
        if (frames.isEmpty()) {
            if (frame.length == 0) return;
            this.start = at; // leaves out the silence before the first word
        }

        int heard = at - start, due = duration();
        times.add(heard - due > PAUSE ? heard : due);
        frames.add(frame);
        bytes += frame.length;
    }

    public boolean isEmpty() {
        return frames.isEmpty();
    }

    public int size() {
        return frames.size();
    }

    public byte[] frame(int index) {
        return frames.get(index);
    }

    public int time(int index) {
        return times.get(index);
    }

    /** @return how long this lasts, in milliseconds. */
    public int duration() {
        return times.isEmpty() ? 0 : times.getLast() + FRAME;
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        ListTag list = new ListTag();
        for (byte[] frame : frames) list.add(new ByteArrayTag(frame));
        tag.put("frames", list);
        tag.putIntArray("times", times);
        return tag;
    }

    public static VoiceRecording load(CompoundTag tag) {
        VoiceRecording recording = new VoiceRecording();
        ListTag list = tag.getList("frames", Tag.TAG_BYTE_ARRAY);
        int[] times = tag.getIntArray("times");
        for (int i = 0; i < Math.min(list.size(), times.length); i++) {
            byte[] frame = ((ByteArrayTag) list.get(i)).getAsByteArray();
            recording.frames.add(frame);
            recording.times.add(times[i]);
            recording.bytes += frame.length;
        }
        return recording;
    }
}
