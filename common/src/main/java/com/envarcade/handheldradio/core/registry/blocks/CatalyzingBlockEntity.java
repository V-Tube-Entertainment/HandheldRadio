package com.envarcade.handheldradio.core.registry.blocks;

import com.envarcade.handheldradio.central.AuditoryBlockEntity;
import com.envarcade.handheldradio.central.Catalyst;
import com.envarcade.handheldradio.core.registry.CatalystRegistry;
import com.envarcade.handheldradio.radio.RadioReceiver;
import com.envarcade.handheldradio.radio.SignalReport;
import org.jetbrains.annotations.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * A block entity containing a catalyst.
 */
public abstract class CatalyzingBlockEntity extends AuditoryBlockEntity {
    public Catalyst catalyst;
    public boolean catalyzed;

    public CatalyzingBlockEntity(BlockEntityType<?> blockEntityType, BlockPos pos, BlockState state) {
        super(blockEntityType, pos, state);
    }

    public ItemInteractionResult trySwapCatalyst(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult result) {
        ItemStack stack = player.getItemInHand(hand);

        if (this.catalyst == null) {
            if (!stack.isEmpty()) {
                Catalyst catalyst = CatalystRegistry.get(stack.getItem());
                if (catalyst != null) {
                    stack.shrink(1);
                    this.catalyst = catalyst;
                    level.sendBlockUpdated(pos, state, state, 2);
                    this.setChanged();

                    if (!level.isClientSide) {
                        level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 1, 1);
                    }

                    return ItemInteractionResult.SUCCESS;
                }
            }
        } else {
            if (stack.isEmpty()) {
                player.setItemInHand(hand, new ItemStack(this.catalyst.associate));
                this.catalyst = null;
                level.sendBlockUpdated(pos, state, state, 2);
                this.setChanged();

                if (!level.isClientSide) {
                    level.playSound(null, pos, SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.BLOCKS, 1, 1);
                }

                return ItemInteractionResult.SUCCESS;
            }
        }

        return null;
    }

    public static void tick(Level level, BlockPos pos, BlockState blockState, CatalyzingBlockEntity blockEntity) {
        BlockPos adaptorLocation = blockEntity.getAdaptorLocation();

        BlockState state = level.getBlockState(adaptorLocation);
        if (state.isAir()) {
            blockEntity.catalyzed = false;
        } else {
            blockEntity.catalyzed = true;
        }
    }

    /** What this receives best at the moment, which is what it tells comparators and displays. */
    @Nullable
    public SignalReport signal;

    /** Looks for signals about once a second. For blocks that receive. */
    protected void updateSignal() {
        if (level == null || level.isClientSide || (level.getGameTime() + worldPosition.asLong()) % 20 != 0) return;

        int before = SignalReport.redstone(signal);
        this.signal = receiver instanceof RadioReceiver radio && radio.isActive() ? SignalReport.strongest(radio) : null;
        if (SignalReport.redstone(signal) != before) level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
    }

    static int signalPower(Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof CatalyzingBlockEntity blockEntity ? SignalReport.redstone(blockEntity.signal) : 0;
    }

    public abstract BlockPos getAdaptorLocation();

    @Override
    public void loadTag(CompoundTag tag) {
        super.loadTag(tag);

        if (tag.contains("catalyst")) {
            this.catalyst = CatalystRegistry.get(ResourceLocation.tryParse(tag.getString("catalyst")));
        }
    }

    @Override
    public void saveTag(CompoundTag tag) {
        super.saveTag(tag);

        if (this.catalyst != null) {
            tag.putString("catalyst", this.catalyst.location.toString());
        }
    }
}
