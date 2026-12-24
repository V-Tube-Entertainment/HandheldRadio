package com.envarcade.handheldradio.core.registry.blocks;

import com.envarcade.handheldradio.CompatCore;
import com.envarcade.handheldradio.central.AuditoryBlockEntity;
import com.envarcade.handheldradio.central.Transmitting;
import com.envarcade.handheldradio.central.WorldlyPosition;
import com.envarcade.handheldradio.core.registry.SimpleRadioBlockEntities;
import com.envarcade.handheldradio.core.registry.SimpleRadioBlocks;
import com.envarcade.handheldradio.core.registry.SimpleRadioSounds;
import com.envarcade.handheldradio.radio.RadioSource;
import com.envarcade.handheldradio.radio.RadioTransmitter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Repeats the same signal for as long as it is lit. */
public class DistressBeaconBlockEntity extends AuditoryBlockEntity implements Transmitting {
    /** Ticks from one signal to the next, a little more than one lasts. */
    public static final int INTERVAL = 100;

    private int next = 0;

    public DistressBeaconBlockEntity(BlockPos pos, BlockState state) {
        super(SimpleRadioBlockEntities.DISTRESS_BEACON, pos, state);
    }

    public static void tick(Level level, BlockPos pos, BlockState state, DistressBeaconBlockEntity beacon) {
        if (beacon.frequency != null && beacon.id != null && !beacon.active) beacon.activate();
        if (beacon.transmitter == null) return;

        boolean lit = state.getValue(DistressBeaconBlock.LIT);
        beacon.transmitter.setActive(lit);
        if (level.isClientSide) return;

        if (!lit) {
            beacon.next = 0;
        } else if (beacon.next-- <= 0) {
            beacon.next = INTERVAL;
            beacon.signal();
        }
    }

    private void signal() {
        WorldlyPosition location = CompatCore.modifyPosition(WorldlyPosition.of(worldPosition, level, worldPosition));
        level.playSound(null, location.x, location.y, location.z, SimpleRadioSounds.DISTRESS_SIGNAL, SoundSource.BLOCKS, 0.25f, 1);

        RadioSource source = new RadioSource(id, location, SimpleRadioSounds.DISTRESS_SIGNAL, 1);
        source.seed = level.random.nextLong();
        source.activity = 1;
        transmitter.accept(source);
    }

    @Override
    public void activate() {
        WorldlyPosition location = CompatCore.modifyPosition(WorldlyPosition.of(worldPosition, level, worldPosition));
        this.transmitter = SimpleRadioBlocks.DISTRESS_BEACON.getOrCreateTransmitter(location, frequency, id, getBlockState());
        if (transmitter instanceof RadioTransmitter radio) radio.distress = true;
        super.activate();
    }

    @Override
    public void deactivate() {
        if (frequency != null) stopTransmitting(frequency.getFrequency(), frequency.getModulation(), id, level.isClientSide);
        super.deactivate();
    }

    @Override
    public void loadAdditional(CompoundTag tag, HolderLookup.Provider provider) {
        super.loadAdditional(tag, provider);
        loadTag(tag);
    }
}
