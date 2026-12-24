package com.envarcade.handheldradio.core.registry.blocks;

import com.envarcade.handheldradio.CompatCore;
import com.envarcade.handheldradio.central.Receiving;
import com.envarcade.handheldradio.central.Transmitting;
import com.envarcade.handheldradio.central.WorldlyPosition;
import com.envarcade.handheldradio.core.registry.SimpleRadioBlockEntities;
import com.envarcade.handheldradio.core.registry.SimpleRadioBlocks;
import com.envarcade.handheldradio.core.registry.SimpleRadioSounds;
import com.envarcade.handheldradio.radio.RadioArrayReceiver;
import com.envarcade.handheldradio.radio.RadioArrayTransmitter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Keeps track of which panels belong to a dish array, and runs the two routers it consists of.
 */
public class DishArrayBlockEntity extends CatalyzingBlockEntity implements Receiving, Transmitting {
    /** Rings of panels around the middle in the largest array. */
    public static final int MAX_RADIUS = 3;
    private static final int CHECK_INTERVAL = 10;

    // Panels are only told to look different here. Letting their neighbours respond would have them look for the array.
    private static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    /** Blocks along one side of the array, or 0 while it is incomplete. */
    public int size = 0;
    private boolean checked = false;

    public DishArrayBlockEntity(BlockPos pos, BlockState state) {
        super(SimpleRadioBlockEntities.DISH_ARRAY, pos, state);
    }

    // ---- Structure ---- \\

    /** @return the block this far along each of the two directions in which an array facing this way extends. */
    private static BlockPos cell(BlockPos middle, Direction facing, int a, int b) {
        return switch (facing.getAxis()) {
            case X -> middle.offset(0, a, b);
            case Y -> middle.offset(a, 0, b);
            case Z -> middle.offset(a, b, 0);
        };
    }

    private static boolean isLoaded(Level level, BlockPos middle, Direction facing) {
        return level.hasChunksAt(cell(middle, facing, -MAX_RADIUS, -MAX_RADIUS), cell(middle, facing, MAX_RADIUS, MAX_RADIUS));
    }

    /**
     * @return the array that a block facing this way is part of, or null if there is none.
     */
    @Nullable
    public static DishArrayBlockEntity findArray(LevelAccessor level, BlockPos pos, Direction facing) {
        for (int a = -MAX_RADIUS; a <= MAX_RADIUS; a++) {
            for (int b = -MAX_RADIUS; b <= MAX_RADIUS; b++) {
                BlockPos middle = cell(pos, facing, a, b);
                if (!level.hasChunkAt(middle)) continue;

                BlockState state = level.getBlockState(middle);
                if (!(state.getBlock() instanceof DishArrayBlock) || state.getValue(DishArrayBlock.FACING) != facing) continue;
                if (level.getBlockEntity(middle) instanceof DishArrayBlockEntity array
                        && Math.max(Math.abs(a), Math.abs(b)) <= array.size / 2) return array;
            }
        }
        return null;
    }

    /** Shows the panels around this spot that no longer belong to any array. */
    static void releasePanels(Level level, BlockPos middle, Direction facing) {
        for (int a = -MAX_RADIUS; a <= MAX_RADIUS; a++) {
            for (int b = -MAX_RADIUS; b <= MAX_RADIUS; b++) {
                BlockPos pos = cell(middle, facing, a, b);
                if (!level.hasChunkAt(pos)) continue;

                BlockState state = level.getBlockState(pos);
                if (!(state.getBlock() instanceof DishPanelBlock) || !state.getValue(DishPanelBlock.FORMED)) continue;
                if (state.getValue(DishPanelBlock.FACING) != facing || findArray(level, pos, facing) != null) continue;
                level.setBlock(pos, state.setValue(DishPanelBlock.FORMED, false), QUIET);
            }
        }
    }

    /** @return whether a whole ring of panels is there for the taking. Which way loose ones point does not matter. */
    private boolean isRingComplete(Direction facing, int radius) {
        for (int a = -radius; a <= radius; a++) {
            for (int b = -radius; b <= radius; b++) {
                if (Math.max(Math.abs(a), Math.abs(b)) != radius) continue;

                BlockState state = level.getBlockState(cell(worldPosition, facing, a, b));
                if (!(state.getBlock() instanceof DishPanelBlock)) return false;
                if (state.getValue(DishPanelBlock.FORMED) && radius > size / 2) return false; // another array's
            }
        }
        return true;
    }

    private void checkStructure() {
        Direction facing = getBlockState().getValue(DishArrayBlock.FACING);
        if (!isLoaded(level, worldPosition, facing)) return;
        this.checked = true;

        int radius = 0;
        while (radius < MAX_RADIUS && isRingComplete(facing, radius + 1)) radius++;

        int newSize = radius == 0 ? 0 : radius * 2 + 1;
        boolean changed = newSize != size;
        this.size = newSize;

        for (int a = -radius; a <= radius; a++) {
            for (int b = -radius; b <= radius; b++) {
                if (a == 0 && b == 0) continue;

                BlockPos pos = cell(worldPosition, facing, a, b);
                BlockState state = level.getBlockState(pos);
                BlockState formed = state.setValue(DishPanelBlock.FACING, facing).setValue(DishPanelBlock.FORMED, true);
                if (state != formed) level.setBlock(pos, formed, QUIET);
            }
        }

        BlockState formed = getBlockState().setValue(DishArrayBlock.FORMED, size > 0);
        if (getBlockState() != formed) level.setBlock(worldPosition, formed, QUIET);

        if (changed) {
            releasePanels(level, worldPosition, facing);
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
            setChanged();
        }
    }

    public Component getStatus() {
        if (size == 0) return Component.translatable("message.handheldradio.dish_array.incomplete");
        if (catalyst == null) return Component.translatable("message.handheldradio.dish_array.no_catalyst", size, size);
        return Component.translatable("message.handheldradio.dish_array.ready", size, size, String.valueOf(frequency));
    }

    // ---- Routers ---- \\

    public static void tick(Level level, BlockPos pos, BlockState state, DishArrayBlockEntity array) {
        if (!level.isClientSide && (!array.checked || level.getGameTime() % CHECK_INTERVAL == 0)) array.checkStructure();

        array.validate();
        if (array.frequency != null && array.id != null && !array.active) array.activate();

        if (array.receiver instanceof RadioArrayReceiver receiver && array.transmitter instanceof RadioArrayTransmitter transmitter) {
            Direction facing = state.getValue(DishArrayBlock.FACING);
            boolean working = array.catalyst != null && array.size > 0;

            receiver.size = transmitter.size = array.size;
            receiver.setFacing(facing);
            transmitter.setFacing(facing);
            receiver.setActive(working);
            transmitter.setActive(working);
        }
        array.updateSignal();
    }

    private void playSound(SoundEvent sound) {
        if (!level.isClientSide && receiver != null && receiver.getPosition() != null) {
            WorldlyPosition at = receiver.getPosition();
            level.playSound(null, at.x, at.y, at.z, sound, SoundSource.PLAYERS, 1f, 1f);
        }
    }

    @Override
    public void activate() {
        WorldlyPosition location = CompatCore.modifyPosition(WorldlyPosition.of(worldPosition, level, worldPosition));

        RadioArrayReceiver receiver = SimpleRadioBlocks.DISH_ARRAY.getOrCreateReceiver(location, frequency, id, getBlockState());
        RadioArrayTransmitter transmitter = SimpleRadioBlocks.DISH_ARRAY.getOrCreateTransmitter(location, frequency, id, getBlockState());
        receiver.transmitter = transmitter;
        this.receiver = receiver;
        this.transmitter = transmitter;

        playSound(SimpleRadioSounds.RADIO_OPEN);
        super.activate();
    }

    @Override
    public void deactivate() {
        if (this.active && this.frequency != null) {
            // Once a contraption has picked the routers up they are no longer this block's to remove.
            boolean carried = receiver instanceof RadioArrayReceiver router && router.carrier != null && router.validate();
            if (!carried) {
                stopReceiving(frequency.getFrequency(), frequency.getModulation(), id, level.isClientSide);
                stopTransmitting(frequency.getFrequency(), frequency.getModulation(), id, level.isClientSide);
            }
        }
        super.deactivate();
    }

    @Override
    public void setRemoved() {
        if (level != null && active) playSound(SimpleRadioSounds.RADIO_CLOSE);
        super.setRemoved();
    }

    @Override
    public BlockPos getAdaptorLocation() {
        return getBlockPos().relative(getBlockState().getValue(DishArrayBlock.FACING).getOpposite());
    }

    // ---- Data ---- \\

    @Override
    public void saveTag(CompoundTag tag) {
        super.saveTag(tag);
        tag.putInt("size", size);
    }

    @Override
    public void loadTag(CompoundTag tag) {
        super.loadTag(tag);
        this.size = tag.getInt("size");
        if (!tag.contains("catalyst")) this.catalyst = null; // so that clients notice when it is taken out
    }

    @Override
    public void loadAdditional(CompoundTag tag, HolderLookup.Provider provider) {
        super.loadAdditional(tag, provider);
        loadTag(tag);
    }
}
