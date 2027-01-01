package com.envarcade.handheldradio.core.registry.blocks;

import com.envarcade.handheldradio.CompatCore;
import com.envarcade.handheldradio.radio.CommonRadioPlugin;
import com.envarcade.handheldradio.SimpleRadioLibrary;
import com.envarcade.handheldradio.central.AuditoryBlockEntity;
import com.envarcade.handheldradio.central.Listening;
import com.envarcade.handheldradio.radio.Source;
import com.envarcade.handheldradio.central.WorldlyPosition;
import com.envarcade.handheldradio.core.registry.SimpleRadioBlockEntities;
import com.envarcade.handheldradio.core.registry.SimpleRadioBlocks;
import com.envarcade.handheldradio.core.registry.blocks.AnnouncerBlock.Mode;
import com.envarcade.handheldradio.platform.Services;
import com.envarcade.handheldradio.radio.RadioListener;
import com.envarcade.handheldradio.radio.RadioSource;
import com.envarcade.handheldradio.radio.VoiceRecording;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

public class AnnouncerBlockEntity extends AuditoryBlockEntity implements Listening {
    /** Milliseconds that frames are sent ahead of time, so that speakers do not run out in between ticks. */
    private static final int LEAD = 150;

    private VoiceRecording recording = new VoiceRecording();

    private Mode mode = Mode.IDLE;
    /** Ticks since it started recording or playing. */
    private int elapsed;
    /** The frame to play next. */
    private int next;
    /** Only one voice is recorded at a time, as the frames of several do not go together. */
    @Nullable
    private UUID voice;

    /** The trains seen last on each side, or null before the first look: one that is there already is not arriving. */
    @Nullable
    private UUID[] trains;

    public AnnouncerBlockEntity(BlockPos pos, BlockState state) {
        super(SimpleRadioBlockEntities.ANNOUNCER, pos, state);
    }

    // ---- Controls ---- \

    /** Plays the message from the start, unless it is busy or has none. */
    public void play() {
        if (mode != Mode.IDLE || recording.isEmpty() || listener == null) return;
        this.next = 0;
        setMode(Mode.PLAYING);
    }

    public Component togglePlaying() {
        if (mode == Mode.PLAYING) {
            stop();
            return Component.translatable("message.handheldradio.announcer.stopped");
        }
        if (mode == Mode.RECORDING) return toggleRecording();
        play();
        return mode == Mode.PLAYING ? Component.translatable("message.handheldradio.announcer.playing", seconds()) : Component.translatable("message.handheldradio.announcer.empty");
    }

    public Component toggleRecording() {
        if (mode == Mode.RECORDING) {
            stop();
            return recording.isEmpty() ? Component.translatable("message.handheldradio.announcer.empty") : Component.translatable("message.handheldradio.announcer.recorded", seconds());
        }
        stop();
        this.recording = new VoiceRecording();
        this.voice = null;
        setMode(Mode.RECORDING);
        return Component.translatable("message.handheldradio.announcer.recording", SimpleRadioLibrary.SERVER_CONFIG.announcer.maxSeconds);
    }

    public Mode getMode() {
        return mode;
    }

    public VoiceRecording getRecording() {
        return recording;
    }

    private String seconds() {
        return String.valueOf(Math.max(1, Math.round(recording.duration() / 1000f)));
    }

    private void stop() {
        if (mode == Mode.PLAYING) send(new byte[0]); // the end of what was being said
        setMode(Mode.IDLE);
    }

    private void setMode(Mode mode) {
        this.mode = mode;
        this.elapsed = 0;
        setChanged();
        BlockState state = level.getBlockState(worldPosition);
        if (state.getBlock() instanceof AnnouncerBlock && state.getValue(AnnouncerBlock.MODE) != mode) {
            level.setBlock(worldPosition, state.setValue(AnnouncerBlock.MODE, mode), Block.UPDATE_ALL);
        }
    }

    // ---- Work ---- \

    public static void tick(Level level, BlockPos pos, BlockState state, AnnouncerBlockEntity announcer) {
        if (!announcer.active && announcer.id != null) announcer.activate();
        if (level.isClientSide || announcer.listener == null) return;

        // It was unloaded or moved in the middle of something.
        if (state.getValue(AnnouncerBlock.MODE) != announcer.mode) announcer.setMode(announcer.mode);

        if (level.getGameTime() % 10 == 0) announcer.watchStations();

        switch (announcer.mode) {
            case RECORDING -> {
                if (++announcer.elapsed >= SimpleRadioLibrary.SERVER_CONFIG.announcer.maxSeconds * 20) announcer.stop();
            }
            case PLAYING -> {
                int until = announcer.elapsed++ * 50 + LEAD;
                VoiceRecording recording = announcer.recording;
                while (announcer.next < recording.size() && recording.time(announcer.next) <= until) announcer.send(recording.frame(announcer.next++));
                if (until - LEAD >= recording.duration()) announcer.stop();
            }
        }
    }

    private void watchStations() {
        boolean first = trains == null;
        if (first) trains = new UUID[6];

        boolean arriving = false;
        for (Direction side : Direction.values()) {
            BlockPos station = worldPosition.relative(side);
            UUID train = level.isLoaded(station) ? Services.COMPAT.trainArriving(level, station) : null;
            if (train != null && !train.equals(trains[side.ordinal()])) arriving = true;
            trains[side.ordinal()] = train;
        }
        if (arriving && !first) play();
    }

    private Source hear(Source source) {
        if (mode == Mode.RECORDING && source.getData() != null) {
            if (voice == null) voice = source.getOwner();
            if (source.getOwner().equals(voice)) recording.add(elapsed * 50, source.getData());
        }
        return null; // it is not a microphone as well
    }

    private void send(byte[] frame) {
        if (!(listener instanceof RadioListener listener)) return;

        WorldlyPosition location = CompatCore.modifyPosition(WorldlyPosition.of(worldPosition, level, worldPosition));
        RadioSource source = new RadioSource(id, location, frame.clone(), 1); // or a replay would be taken for an echo
        if (frame.length == 0) listener.getDecoder(id).resetState();
        else source.activity = CommonRadioPlugin.analyzeActivity(listener.getDecoder(id).decode(frame));

        listener.compileActivity(source);
        listener.route(source);
    }

    // ---- Block entity ---- \

    @Override
    public void activate() {
        WorldlyPosition location = CompatCore.modifyPosition(WorldlyPosition.of(worldPosition, level, worldPosition));
        this.listener = SimpleRadioBlocks.ANNOUNCER.getOrCreateListener(location, id, getBlockState());
        this.listener.transformer(this::hear);
        super.activate();
    }

    @Override
    public void deactivate() {
        if (active) stopListening(id, level.isClientSide);
        super.deactivate();
        this.listener = null;
    }

    @Override
    public void loadAdditional(CompoundTag tag, HolderLookup.Provider provider) {
        super.loadAdditional(tag, provider);
        loadTag(tag);
        this.recording = VoiceRecording.load(tag.getCompound("recording"));
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider provider) {
        super.saveAdditional(tag, provider);
        if (!recording.isEmpty()) tag.put("recording", recording.save());
    }

    /** Players have no use for the recording itself, and it is not small. */
    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider provider) {
        CompoundTag tag = super.getUpdateTag(provider);
        tag.remove("recording");
        return tag;
    }
}
