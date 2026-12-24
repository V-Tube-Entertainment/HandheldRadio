package com.envarcade.handheldradio.core.registry.blocks;

import com.envarcade.handheldradio.radio.CommonRadioPlugin;
import com.envarcade.handheldradio.SimpleRadioLibrary;
import com.envarcade.handheldradio.central.*;
import com.envarcade.handheldradio.core.registry.SimpleRadioBlockEntities;
import com.envarcade.handheldradio.core.registry.SimpleRadioSounds;
import com.envarcade.handheldradio.platform.Services;
import com.envarcade.handheldradio.routers.Listener;
import com.envarcade.handheldradio.routers.Speaker;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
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
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;

/** Talks to the others aboard the same vehicle. Used by hand to switch its microphone on and off. */
public class IntercomBlock extends BaseEntityBlock implements Routing, Listening, Speaking {
    public static final MapCodec<IntercomBlock> CODEC = simpleCodec(IntercomBlock::new);
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    /** Whether it is passing on what it hears. */
    public static final BooleanProperty TALKING = BooleanProperty.create("talking");

    private static final VoxelShape NORTH = Block.box(3, 2, 13, 13, 14, 16), SOUTH = Block.box(3, 2, 0, 13, 14, 3);
    private static final VoxelShape WEST = Block.box(13, 2, 3, 16, 14, 13), EAST = Block.box(0, 2, 3, 3, 14, 13);

    public IntercomBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH).setValue(TALKING, false));
    }

    @Override
    public MapCodec<IntercomBlock> codec() {
        return CODEC;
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
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
        ItemStack stack = new ItemStack(this);
        if (builder.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof AuditoryBlockEntity radio) radio.saveToItem(stack, builder.getLevel().registryAccess());
        return List.of(stack);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity entity, ItemStack stack) {
        if (level.getBlockEntity(pos) instanceof AuditoryBlockEntity radio) radio.loadFromItem(stack);
        super.setPlacedBy(level, pos, state, entity, stack);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new IntercomBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, SimpleRadioBlockEntities.INTERCOM, IntercomBlockEntity::tick);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder.add(FACING, TALKING));
    }

    /** On the wall that was clicked, or else on whichever is behind it. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction side = context.getClickedFace();
        return defaultBlockState().setValue(FACING, side.getAxis().isHorizontal() ? side : context.getHorizontalDirection().getOpposite());
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter getter, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(FACING)) {
            case SOUTH -> SOUTH;
            case WEST -> WEST;
            case EAST -> EAST;
            default -> NORTH;
        };
    }

    @Override
    public Listener getOrCreateListener(WorldlyPosition location, UUID id, BlockState state) {
        Listener listener = startListening(location, id);
        listener.setRange(SimpleRadioLibrary.SERVER_CONFIG.intercom.listeningRange);
        return listener;
    }

    @Override
    public Speaker getOrCreateSpeaker(WorldlyPosition location, UUID id, BlockState state) {
        Speaker speaker = startSpeaking(location, id);
        speaker.setRange(SimpleRadioLibrary.SERVER_CONFIG.intercom.speakingRange);
        speaker.setCategory(CommonRadioPlugin.SPEAKERS_CATEGORY);
        return speaker;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult result) {
        if (!level.isClientSide) {
            BlockState switched = state.cycle(TALKING);
            level.setBlock(pos, switched, Block.UPDATE_ALL);
            level.playSound(null, pos, SimpleRadioSounds.PRESS_MICROPHONE, SoundSource.BLOCKS, 0.4f, switched.getValue(TALKING) ? 1.1f : 0.9f);
            if (switched.getValue(TALKING) && Services.COMPAT.vehicleAt(level, pos) == null) {
                player.displayClientMessage(Component.translatable("message.handheldradio.intercom.ashore"), true);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
