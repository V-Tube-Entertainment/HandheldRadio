package com.envarcade.handheldradio.core.registry.blocks;

import com.envarcade.handheldradio.central.*;
import com.envarcade.handheldradio.core.central.FrequencyChannel;
import com.envarcade.handheldradio.core.registry.SimpleRadioBlockEntities;
import com.envarcade.handheldradio.core.registry.SimpleRadioFrequencing;
import com.envarcade.handheldradio.radio.RadioDish;
import com.envarcade.handheldradio.routers.Receiver;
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
 * A steerable dish: a receiver with an enormous reach along the axis it points, and almost none off it.
 *
 * <p>Unlike the other blocks this uses a full six-way {@link DirectionProperty} rather than a horizontal one,
 * because pointing it straight up is the interesting case — that is how you talk to another celestial body.
 */
public class DishBlock extends BaseEntityBlock implements Routing, Receiving {
    public static final MapCodec<DishBlock> CODEC = simpleCodec(DishBlock::new);

    @Override
    public MapCodec<DishBlock> codec() {
        return CODEC;
    }

    public static final DirectionProperty FACING = BlockStateProperties.FACING;

    private static final VoxelShape SHAPE_UP = Block.box(1.0, 0.0, 1.0, 15.0, 11.0, 15.0);
    private static final VoxelShape SHAPE_DOWN = Block.box(1.0, 5.0, 1.0, 15.0, 16.0, 15.0);
    private static final VoxelShape SHAPE_NORTH = Block.box(1.0, 1.0, 5.0, 15.0, 15.0, 16.0);
    private static final VoxelShape SHAPE_SOUTH = Block.box(1.0, 1.0, 0.0, 15.0, 15.0, 11.0);
    private static final VoxelShape SHAPE_WEST = Block.box(5.0, 1.0, 1.0, 16.0, 15.0, 15.0);
    private static final VoxelShape SHAPE_EAST = Block.box(0.0, 1.0, 1.0, 11.0, 15.0, 15.0);

    public DishBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.defaultBlockState().setValue(FACING, Direction.UP));
    }

    @Override
    public Receiver getOrCreateReceiver(WorldlyPosition location, Frequency frequency, UUID id, BlockState state) {
        // Deliberately not startReceiving(): that builds a plain RadioReceiver, which takes no notice of which
        // way it is pointed. A dish needs its own router type.
        Receiver existing = frequency.getReceiver(id);
        if (existing instanceof RadioDish dish) {
            dish.setFacing(state.getValue(FACING));
            return dish;
        }
        if (existing != null) return existing;

        RadioDish dish = new RadioDish(frequency, location, id);
        dish.frequencingType(SimpleRadioFrequencing.DISH);
        dish.setFacing(state.getValue(FACING));

        // Allow distribution through wires, matching the standalone receiver.
        dish.allowDistribution();

        if (frequency instanceof FrequencyChannel channel) channel.addReceiver(dish);
        return dish;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> stateBuilder) {
        super.createBlockStateDefinition(stateBuilder.add(FACING));
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        // Point out of the face that was clicked, so placing one on the ground aims it at the sky.
        return this.defaultBlockState().setValue(FACING, context.getClickedFace());
    }

    public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    public BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter getter, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(FACING)) {
            case DOWN -> SHAPE_DOWN;
            case NORTH -> SHAPE_NORTH;
            case SOUTH -> SHAPE_SOUTH;
            case WEST -> SHAPE_WEST;
            case EAST -> SHAPE_EAST;
            default -> SHAPE_UP;
        };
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

    public List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
        ItemStack stack = new ItemStack(this);
        BlockEntity blockEntity = builder.getOptionalParameter(LootContextParams.BLOCK_ENTITY);
        if (blockEntity instanceof AuditoryBlockEntity auditoryBlockEntity)
            auditoryBlockEntity.saveToItem(stack, builder.getLevel().registryAccess());

        return List.of(stack);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos blockPos, BlockState blockState, @Nullable LivingEntity entity, ItemStack stack) {
        BlockEntity blockEntity = level.getBlockEntity(blockPos);
        if (blockEntity instanceof AuditoryBlockEntity auditoryBlockEntity) {
            auditoryBlockEntity.loadFromItem(stack);
        }

        super.setPlacedBy(level, blockPos, blockState, entity, stack);
    }

    @Override
    public ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult result) {
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (blockEntity == null) return super.useItemOn(stack, state, level, pos, player, hand, result);

        if (blockEntity instanceof CatalyzingBlockEntity catalyzingBlock) {
            ItemInteractionResult interactionResult = catalyzingBlock.trySwapCatalyst(state, level, pos, player, hand, result);
            if (interactionResult != null) return interactionResult;
        }

        return super.useItemOn(stack, state, level, pos, player, hand, result);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new DishBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, SimpleRadioBlockEntities.DISH, DishBlockEntity::tick);
    }
}
