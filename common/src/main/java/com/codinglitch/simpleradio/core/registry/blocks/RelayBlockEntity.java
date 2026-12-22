package com.codinglitch.simpleradio.core.registry.blocks;

import com.codinglitch.simpleradio.CommonSimpleRadio;
import com.codinglitch.simpleradio.CompatCore;
import com.codinglitch.simpleradio.central.Receiving;
import com.codinglitch.simpleradio.central.Transmitting;
import com.codinglitch.simpleradio.central.WorldlyPosition;
import com.codinglitch.simpleradio.core.registry.SimpleRadioBlockEntities;
import com.codinglitch.simpleradio.core.registry.SimpleRadioBlocks;
import com.codinglitch.simpleradio.core.registry.SimpleRadioSounds;
import com.codinglitch.simpleradio.radio.RadioReceiver;
import com.codinglitch.simpleradio.radio.RadioRelay;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A relay tower: a receiver and a transmitter on the same frequency, wired directly to each other, where the
 * transmitting half restores the signal instead of passing on whatever is left of it.
 *
 * <p>Both halves share this block entity's {@code id}, which is safe because receivers and transmitters live in
 * separate maps on a frequency.
 */
public class RelayBlockEntity extends CatalyzingBlockEntity implements Receiving, Transmitting {
    public boolean isDirty = true;
    public int antennaPower = 0;

    public RelayBlockEntity(BlockPos pos, BlockState state) {
        super(SimpleRadioBlockEntities.RELAY, pos, state);
    }

    @Override
    public BlockPos getAdaptorLocation() {
        return getBlockPos().relative(getBlockState().getValue(RelayBlock.FACING).getOpposite());
    }

    @Override
    public void setRemoved() {
        if (level != null && !level.isClientSide && this.receiver != null) {
            WorldlyPosition position = this.receiver.getPosition();
            if (position != null) {
                level.playSound(
                        null, position.x, position.y, position.z,
                        SimpleRadioSounds.RADIO_CLOSE,
                        SoundSource.PLAYERS,
                        1f, 1f
                );
            }
        }

        super.setRemoved();
    }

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
    }

    @Override
    public void saveAdditional(CompoundTag tag, HolderLookup.Provider provider) {
        saveTag(tag);
        super.saveAdditional(tag, provider);
    }

    @Override
    public void markDirty() {
        this.isDirty = true;
    }

    public static void tick(Level level, BlockPos pos, BlockState blockState, RelayBlockEntity blockEntity) {
        if (blockEntity.frequency != null && blockEntity.id != null && !blockEntity.active) {
            blockEntity.activate();
        }
        CatalyzingBlockEntity.tick(level, pos, blockState, blockEntity);

        boolean powered = blockEntity.catalyst != null;
        if (blockEntity.receiver != null) blockEntity.receiver.setActive(powered);
        if (blockEntity.transmitter != null) blockEntity.transmitter.setActive(powered);

        if (!blockEntity.catalyzed) return;

        if (blockEntity.isDirty && level.getGameTime() % 200 == 0 && !level.isClientSide) {
            blockEntity.antennaPower = blockEntity.calculateAntennaPower(blockEntity.getAdaptorLocation(), level);

            // The antenna serves both halves: it decides how faint a signal the tower can pick up, and how far
            // the rebroadcast carries.
            if (blockEntity.receiver instanceof RadioReceiver receiver) receiver.antennaPower = blockEntity.antennaPower;
            if (blockEntity.transmitter instanceof RadioRelay relay) relay.antennaPower = blockEntity.antennaPower;

            level.sendBlockUpdated(pos, blockState, blockState, Block.UPDATE_CLIENTS);
            blockEntity.setChanged();
            blockEntity.isDirty = false;
        }
    }

    @Override
    public void deactivate() {
        if (this.frequency != null) {
            stopReceiving(frequency.getFrequency(), frequency.getModulation(), id, level.isClientSide);
            stopTransmitting(frequency.getFrequency(), frequency.getModulation(), id, level.isClientSide);
        }

        // Clean up the invalidated routers.
        super.deactivate();
    }

    @Override
    public void activate() {
        CommonSimpleRadio.info("Activating relay with reference {}", id);
        WorldlyPosition location = CompatCore.modifyPosition(WorldlyPosition.of(worldPosition, level, worldPosition));

        this.receiver = SimpleRadioBlocks.RELAY.getOrCreateReceiver(location, frequency, id, this.getBlockState());
        this.transmitter = SimpleRadioBlocks.RELAY.getOrCreateTransmitter(location, frequency, id, this.getBlockState());

        // Feed everything this tower hears straight back out. RadioSource#willShort stops the rebroadcast from
        // looping back into this same tower.
        this.receiver.addRouter(this.transmitter);

        if (!level.isClientSide) {
            level.playSound(
                    null, location.x, location.y, location.z,
                    SimpleRadioSounds.RADIO_OPEN,
                    SoundSource.PLAYERS,
                    1f, 1f
            );
        }

        // Mark this block as active.
        super.activate();
        markDirty();
    }

    @Override
    public int getAntennaPower() {
        return this.antennaPower;
    }
}
