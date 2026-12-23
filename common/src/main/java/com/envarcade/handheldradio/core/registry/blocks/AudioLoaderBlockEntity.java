package com.envarcade.handheldradio.core.registry.blocks;

import com.envarcade.handheldradio.CommonSimpleRadio;
import com.envarcade.handheldradio.CompatCore;
import com.envarcade.handheldradio.SimpleRadioLibrary;
import com.envarcade.handheldradio.central.Transmitting;
import com.envarcade.handheldradio.central.WorldlyPosition;
import com.envarcade.handheldradio.core.registry.SimpleRadioBlockEntities;
import com.envarcade.handheldradio.core.registry.SimpleRadioBlocks;
import com.envarcade.handheldradio.core.registry.SimpleRadioSounds;
import com.envarcade.handheldradio.radio.RadioSource;
import com.envarcade.handheldradio.radio.RadioTransmitter;
import com.envarcade.handheldradio.routers.Router;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Clearable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Broadcasts a music disc over a frequency.
 *
 * <p>The heavy lifting already exists: a {@link RadioSource} can carry a sound identifier instead of voice data,
 * and the client resolves anything that is not a registered sound event through the compatibility layer — which
 * is how an Etched record's URL becomes audible. This block is little more than somewhere to put the disc and
 * the decision of when to start and stop.
 *
 * <p>Playback is a single source rather than a stream of them: the client starts the track on receipt and keeps
 * playing it, keyed by {@link #playbackSeed}. Stopping means sending a second source with the same seed, an
 * empty sound and zero volume, which is the protocol ClientRadioManager already understands.
 */
public class AudioLoaderBlockEntity extends CatalyzingBlockEntity implements Transmitting, Clearable {
    public boolean isDirty = true;
    public int antennaPower = 0;

    /** The disc currently loaded. Empty when the block is idle. */
    public ItemStack record = ItemStack.EMPTY;

    /** Identifies the current playback to the client so it can be stopped again. Zero when nothing is playing. */
    public long playbackSeed = 0;

    private boolean playing = false;

    /** Ticks until the current track is re-announced. See {@link #broadcast}. */
    private int resendIn = 0;

    /** Ticks until the block may explain again why it is sitting idle. */
    private int reportIn = 0;

    /** How often an idle block explains itself, in ticks. */
    private static final int REPORT_INTERVAL = 100;

    /** How often a playing track is re-announced, in ticks. */
    private static final int RESEND_INTERVAL = 20;

    public AudioLoaderBlockEntity(BlockPos pos, BlockState state) {
        super(SimpleRadioBlockEntities.AUDIO_LOADER, pos, state);
    }

    @Override
    public BlockPos getAdaptorLocation() {
        return getBlockPos().relative(getBlockState().getValue(AudioLoaderBlock.FACING).getOpposite());
    }

    public boolean hasRecord() {
        return !record.isEmpty();
    }

    /**
     * @return the previously held disc, so the block can hand it back to whoever ejected it.
     */
    public ItemStack setRecord(ItemStack stack) {
        ItemStack previous = this.record;

        stopPlayback();
        this.record = stack == null ? ItemStack.EMPTY : stack;
        this.setChanged();

        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }

        return previous;
    }

    /**
     * Mods that move blocks clear them after copying their contents. Without this the disc stays behind, and gets
     * dropped as a second copy when the original block is taken away.
     */
    @Override
    public void clearContent() {
        setRecord(ItemStack.EMPTY);
    }

    // ---- Playback ---- \\

    /**
     * Keeps the current track announced on the frequency.
     *
     * <p>A single source is not enough: whatever is listening has to already be registered on the frequency at
     * the moment it goes out, so a receiver that loads afterwards, is retuned mid-track, or comes back from a
     * chunk unload would never hear anything. Re-announcing is cheap because the client dedupes by seed — an
     * identical sound on the same seed only refreshes volume and position rather than restarting the track.
     */
    /**
     * Explains, at most every {@link #REPORT_INTERVAL} ticks, why the block is doing nothing. Every reason it can
     * be idle is otherwise invisible, which makes a silent audio loader impossible to diagnose in-game.
     */
    private void reportIdle(String reason) {
        if (level == null || level.isClientSide) return;

        // Only when a disc is actually loaded: an empty loader sitting in a corner is not a problem, and should
        // not fill the log saying so.
        if (!hasRecord()) return;

        if (reportIn > 0) {
            reportIn--;
            return;
        }

        reportIn = REPORT_INTERVAL;
        CommonSimpleRadio.info("Audio loader at {} is idle: {}", worldPosition, reason);
    }

    private void tickPlayback() {
        if (!hasRecord()) {
            stopPlayback();
            return;
        }

        if (resendIn > 0) {
            resendIn--;
            if (playing) return;
        }

        broadcast(!playing);
        resendIn = RESEND_INTERVAL;
    }

    private void broadcast(boolean fresh) {
        if (level == null || level.isClientSide) return;

        if (transmitter == null) {
            CommonSimpleRadio.warn("Audio loader at {} has no transmitter; is a frequency set?", worldPosition);
            return;
        }
        if (frequency == null) {
            CommonSimpleRadio.warn("Audio loader at {} has no frequency", worldPosition);
            return;
        }
        if (!transmitter.isValid()) {
            CommonSimpleRadio.warn("Audio loader at {} has an invalidated transmitter", worldPosition);
            return;
        }

        String sound = CompatCore.getSound(level.registryAccess(), record);
        if (sound == null || sound.isEmpty()) {
            CommonSimpleRadio.warn("Audio loader at {} could not resolve a sound from {}", worldPosition, record);
            return;
        }

        if (fresh) {
            this.playbackSeed = level.random.nextLong();
            this.playing = true;

            CommonSimpleRadio.info(
                    "Audio loader at {} broadcasting '{}' on {} to {} receiver(s)",
                    worldPosition, sound, frequency.getFrequency(), frequency.getReceivers().size()
            );
        }

        WorldlyPosition location = CompatCore.modifyPosition(WorldlyPosition.of(worldPosition, level, worldPosition));

        RadioSource source = new RadioSource(id, location, sound, SimpleRadioLibrary.SERVER_CONFIG.audio_loader.volume.floatValue());
        source.seed = this.playbackSeed;
        source.pitch = 1f;

        transmitter.accept(source);
    }

    private void stopPlayback() {
        this.resendIn = 0;
        if (!playing) return;
        this.playing = false;

        if (level == null || level.isClientSide) return;
        if (transmitter == null) return;

        WorldlyPosition location = CompatCore.modifyPosition(WorldlyPosition.of(worldPosition, level, worldPosition));

        // An empty sound at zero volume on the same seed is the stop signal the client already listens for.
        RadioSource source = new RadioSource(id, location, "", 0f);
        source.seed = this.playbackSeed;

        transmitter.accept(source);
        this.playbackSeed = 0;
    }

    @Override
    public void markDirty() {
        this.isDirty = true;
    }

    public static void tick(Level level, BlockPos pos, BlockState blockState, AudioLoaderBlockEntity blockEntity) {
        if (blockEntity.frequency != null && blockEntity.id != null && !blockEntity.active) {
            blockEntity.activate();
        }
        CatalyzingBlockEntity.tick(level, pos, blockState, blockEntity);

        boolean powered = blockEntity.catalyst != null;

        // Must come before the transmitter is switched off: an inactive transmitter drops everything it is given,
        // including the stop signal, which would leave the track playing on every client.
        if (!powered || !blockEntity.catalyzed) blockEntity.stopPlayback();

        if (blockEntity.transmitter != null) blockEntity.transmitter.setActive(powered);

        if (!blockEntity.catalyzed) {
            blockEntity.reportIdle("nothing behind it at " + blockEntity.getAdaptorLocation() + " to act as an adaptor");
            return;
        }

        if (level.isClientSide) return;

        // Keep broadcasting while the block is genuinely ready; stop the moment it is not.
        if (powered) {
            blockEntity.tickPlayback();
        } else {
            blockEntity.reportIdle("no catalyst inserted; right-click it with an amethyst block or gilded blackstone");
        }

        if (blockEntity.isDirty && level.getGameTime() % 200 == 0) {
            blockEntity.antennaPower = blockEntity.calculateAntennaPower(blockEntity.getAdaptorLocation(), level);
            Router router = blockEntity.getRouter();
            if (router instanceof RadioTransmitter transmitter) transmitter.antennaPower = blockEntity.antennaPower;

            level.sendBlockUpdated(pos, blockState, blockState, Block.UPDATE_CLIENTS);
            blockEntity.setChanged();
            blockEntity.isDirty = false;
        }
    }

    @Override
    public void deactivate() {
        stopPlayback();

        if (this.frequency != null)
            stopTransmitting(frequency.getFrequency(), frequency.getModulation(), id, level.isClientSide);

        super.deactivate();
    }

    @Override
    public void activate() {
        CommonSimpleRadio.info("Activating audio loader with reference {}", id);
        WorldlyPosition location = CompatCore.modifyPosition(WorldlyPosition.of(worldPosition, level, worldPosition));

        this.transmitter = SimpleRadioBlocks.AUDIO_LOADER.getOrCreateTransmitter(location, frequency, id, this.getBlockState());

        if (!level.isClientSide) {
            level.playSound(
                    null, location.x, location.y, location.z,
                    SimpleRadioSounds.RADIO_OPEN,
                    SoundSource.PLAYERS,
                    1f, 1f
            );
        }

        super.activate();
        markDirty();
    }

    @Override
    public void setRemoved() {
        stopPlayback();
        super.setRemoved();
    }

    @Override
    public int getAntennaPower() {
        return this.antennaPower;
    }

    // ---- Persistence ---- \\

    @Override
    public void saveTag(CompoundTag tag) {
        super.saveTag(tag);

        tag.putInt("antennaPower", antennaPower);
    }

    @Override
    public void loadAdditional(CompoundTag tag, HolderLookup.Provider provider) {
        super.loadAdditional(tag, provider);
        loadTag(tag);

        if (tag.contains("antennaPower")) {
            this.antennaPower = tag.getInt("antennaPower");
        }

        if (tag.contains("record")) {
            this.record = ItemStack.parseOptional(provider, tag.getCompound("record"));
        } else {
            this.record = ItemStack.EMPTY;
        }
    }

    @Override
    public void saveAdditional(CompoundTag tag, HolderLookup.Provider provider) {
        saveTag(tag);

        if (!this.record.isEmpty()) {
            tag.put("record", this.record.save(provider));
        }

        super.saveAdditional(tag, provider);
    }
}
