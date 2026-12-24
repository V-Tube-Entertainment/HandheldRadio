package com.envarcade.handheldradio.core.registry.blocks;

import com.envarcade.handheldradio.CompatCore;
import com.envarcade.handheldradio.central.AuditoryBlockEntity;
import com.envarcade.handheldradio.central.Listening;
import com.envarcade.handheldradio.central.Speaking;
import com.envarcade.handheldradio.central.WorldlyPosition;
import com.envarcade.handheldradio.core.registry.SimpleRadioBlockEntities;
import com.envarcade.handheldradio.core.registry.SimpleRadioBlocks;
import com.envarcade.handheldradio.platform.Services;
import com.envarcade.handheldradio.radio.Intercom;
import com.envarcade.handheldradio.radio.RadioListener;
import com.envarcade.handheldradio.radio.RadioSpeaker;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public class IntercomBlockEntity extends AuditoryBlockEntity implements Listening, Speaking {
    /** Ticks between looking for what this is aboard, which changes as cars are coupled and uncoupled. */
    private static final int INTERVAL = 20;

    @Nullable
    public Intercom intercom;

    public IntercomBlockEntity(BlockPos pos, BlockState state) {
        super(SimpleRadioBlockEntities.INTERCOM, pos, state);
    }

    public static void tick(Level level, BlockPos pos, BlockState state, IntercomBlockEntity block) {
        if (level.isClientSide) return;
        if (!block.active && block.id != null) block.activate();
        if (block.intercom == null) return;

        block.intercom.talking = state.getValue(IntercomBlock.TALKING);
        if (level.getGameTime() % INTERVAL == 0) block.intercom.vehicle = Services.COMPAT.vehicleAt(level, pos);
    }

    @Override
    public void activate() {
        WorldlyPosition location = CompatCore.modifyPosition(WorldlyPosition.of(worldPosition, level, worldPosition));
        this.listener = SimpleRadioBlocks.INTERCOM.getOrCreateListener(location, id, getBlockState());
        this.speaker = SimpleRadioBlocks.INTERCOM.getOrCreateSpeaker(location, id, getBlockState());
        this.intercom = Intercom.connect((RadioListener) listener, (RadioSpeaker) speaker);
        this.intercom.vehicle = Services.COMPAT.vehicleAt(level, worldPosition);
        super.activate();
    }

    @Override
    public void deactivate() {
        if (intercom != null) {
            stopListening(id, false);
            stopSpeaking(id, false);
            intercom.disconnect();
            this.intercom = null;
        }
        super.deactivate();
        this.listener = null;
    }

    @Override
    public void loadAdditional(CompoundTag tag, HolderLookup.Provider provider) {
        super.loadAdditional(tag, provider);
        loadTag(tag);
    }
}
