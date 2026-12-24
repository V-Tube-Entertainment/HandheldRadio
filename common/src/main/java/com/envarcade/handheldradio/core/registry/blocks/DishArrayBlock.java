package com.envarcade.handheldradio.core.registry.blocks;

import com.envarcade.handheldradio.central.*;
import com.envarcade.handheldradio.core.central.FrequencyChannel;
import com.envarcade.handheldradio.core.registry.SimpleRadioBlockEntities;
import com.envarcade.handheldradio.core.registry.SimpleRadioFrequencing;
import com.envarcade.handheldradio.radio.RadioArrayReceiver;
import com.envarcade.handheldradio.radio.RadioArrayTransmitter;
import com.envarcade.handheldradio.radio.RadioRouter;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;

/**
 * The middle of a dish array. Surrounded by a full square of {@link DishPanelBlock}s it becomes one large dish that
 * both receives and transmits along the direction it points.
 */
public class DishArrayBlock extends BaseEntityBlock implements Routing, Receiving, Transmitting {
    public static final MapCodec<DishArrayBlock> CODEC = simpleCodec(DishArrayBlock::new);
    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    public static final BooleanProperty FORMED = DishPanelBlock.FORMED;

    private static final VoxelShape[] SHAPES = DishPanelBlock.shapes(6);

    public DishArrayBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.defaultBlockState().setValue(FACING, Direction.UP).setValue(FORMED, false));
    }

    @Override
    public MapCodec<DishArrayBlock> codec() {
        return CODEC;
    }

    /** Hands a router over to the block at this location, if it was last carried by a contraption. */
    private static <R extends RadioRouter> R settle(R router, WorldlyPosition location) {
        if (router.carrier != null) {
            router.carrier = null;
            router.setPosition(location);
            router.setRotation(null);
            if (router instanceof RadioArrayTransmitter transmitter) transmitter.tilt = null;
        }
        return router;
    }

    @Override
    public RadioArrayReceiver getOrCreateReceiver(WorldlyPosition location, Frequency frequency, UUID id, BlockState state) {
        if (frequency.getReceiver(id) instanceof RadioArrayReceiver existing) return settle(existing, location);

        RadioArrayReceiver receiver = new RadioArrayReceiver(frequency, location, id);
        receiver.frequencingType(SimpleRadioFrequencing.DISH_ARRAY);
        receiver.setFacing(state.getValue(FACING));
        receiver.allowDistribution();

        if (frequency instanceof FrequencyChannel channel) channel.addReceiver(receiver);
        return receiver;
    }

    @Override
    public RadioArrayTransmitter getOrCreateTransmitter(WorldlyPosition location, Frequency frequency, UUID id, BlockState state) {
        if (frequency.getTransmitter(id) instanceof RadioArrayTransmitter existing) return settle(existing, location);

        RadioArrayTransmitter transmitter = new RadioArrayTransmitter(frequency, location, id);
        transmitter.frequencingType(SimpleRadioFrequencing.DISH_ARRAY);
        transmitter.setFacing(state.getValue(FACING));

        if (frequency instanceof FrequencyChannel channel) channel.addTransmitter(transmitter);
        return transmitter;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, FORMED);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(FACING, DishPanelBlock.placementFacing(context));
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter getter, BlockPos pos, CollisionContext context) {
        return SHAPES[state.getValue(FACING).ordinal()];
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    public int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return CatalyzingBlockEntity.signalPower(level, pos);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        super.onRemove(state, level, pos, newState, moved);
        if (!level.isClientSide && !state.is(newState.getBlock())) DishArrayBlockEntity.releasePanels(level, pos, state.getValue(FACING));
    }

    @Override
    public List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
        ItemStack stack = new ItemStack(this);
        BlockEntity blockEntity = builder.getOptionalParameter(LootContextParams.BLOCK_ENTITY);
        if (blockEntity instanceof AuditoryBlockEntity auditoryBlockEntity)
            auditoryBlockEntity.saveToItem(stack, builder.getLevel().registryAccess());

        return List.of(stack);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity entity, ItemStack stack) {
        if (level.getBlockEntity(pos) instanceof AuditoryBlockEntity blockEntity) blockEntity.loadFromItem(stack);

        super.setPlacedBy(level, pos, state, entity, stack);
    }

    @Override
    public ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult result) {
        if (!(level.getBlockEntity(pos) instanceof DishArrayBlockEntity array)) return super.useItemOn(stack, state, level, pos, player, hand, result);

        // An empty hand takes the catalyst out, unless there is none or the player is sneaking to ask how it is doing.
        boolean asking = stack.isEmpty() && (array.catalyst == null || player.isSecondaryUseActive());
        ItemInteractionResult swapped = asking ? null : array.trySwapCatalyst(state, level, pos, player, hand, result);
        if (!asking && swapped == null) return super.useItemOn(stack, state, level, pos, player, hand, result);

        if (!level.isClientSide) player.displayClientMessage(array.getStatus(), true);
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new DishArrayBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, SimpleRadioBlockEntities.DISH_ARRAY, DishArrayBlockEntity::tick);
    }
}
