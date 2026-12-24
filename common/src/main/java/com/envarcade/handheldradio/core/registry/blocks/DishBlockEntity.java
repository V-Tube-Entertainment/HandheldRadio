package com.envarcade.handheldradio.core.registry.blocks;

import com.envarcade.handheldradio.CommonSimpleRadio;
import com.envarcade.handheldradio.CompatCore;
import com.envarcade.handheldradio.central.Receiving;
import com.envarcade.handheldradio.central.WorldlyPosition;
import com.envarcade.handheldradio.core.registry.SimpleRadioBlockEntities;
import com.envarcade.handheldradio.core.registry.SimpleRadioBlocks;
import com.envarcade.handheldradio.core.registry.SimpleRadioSounds;
import com.envarcade.handheldradio.radio.RadioDish;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A directional receiver. Everything here mirrors {@link ReceiverBlockEntity} except that the router is a
 * {@link RadioDish} and is kept told which way the block points.
 */
public class DishBlockEntity extends CatalyzingBlockEntity implements Receiving {
    public boolean isDirty = true;
    public int antennaPower = 0;

    public DishBlockEntity(BlockPos pos, BlockState state) {
        super(SimpleRadioBlockEntities.DISH, pos, state);
    }

    @Override
    public BlockPos getAdaptorLocation() {
        // The adaptor sits behind the dish, opposite the face it points out of.
        return getBlockPos().relative(getBlockState().getValue(DishBlock.FACING).getOpposite());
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

    public static void tick(Level level, BlockPos pos, BlockState blockState, DishBlockEntity blockEntity) {
        if (blockEntity.frequency != null && blockEntity.id != null && !blockEntity.active) {
            blockEntity.activate();
        }
        CatalyzingBlockEntity.tick(level, pos, blockState, blockEntity);

        if (blockEntity.receiver != null) blockEntity.receiver.setActive(blockEntity.catalyst != null);
        blockEntity.updateSignal();

        if (!blockEntity.catalyzed) return;

        if (blockEntity.isDirty && level.getGameTime() % 200 == 0 && !level.isClientSide) {
            blockEntity.antennaPower = blockEntity.calculateAntennaPower(blockEntity.getAdaptorLocation(), level);

            if (blockEntity.receiver instanceof RadioDish dish) {
                dish.antennaPower = blockEntity.antennaPower;
                // Re-read the facing here too, so rotating the block re-aims the dish without a relog.
                dish.setFacing(blockState.getValue(DishBlock.FACING));
            }

            level.sendBlockUpdated(pos, blockState, blockState, Block.UPDATE_CLIENTS);
            blockEntity.setChanged();
            blockEntity.isDirty = false;
        }
    }

    @Override
    public void deactivate() {
        if (this.frequency != null)
            stopReceiving(frequency.getFrequency(), frequency.getModulation(), id, level.isClientSide);

        // Clean up the invalidated routers.
        super.deactivate();
    }

    @Override
    public void activate() {
        CommonSimpleRadio.info("Activating dish with reference {}", id);
        WorldlyPosition location = CompatCore.modifyPosition(WorldlyPosition.of(worldPosition, level, worldPosition));

        this.receiver = SimpleRadioBlocks.DISH.getOrCreateReceiver(location, frequency, id, this.getBlockState());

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
