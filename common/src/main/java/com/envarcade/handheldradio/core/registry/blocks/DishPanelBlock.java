package com.envarcade.handheldradio.core.registry.blocks;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The surface of a dish array. Once part of a complete array it hides, and the {@link DishArrayBlock} in the middle
 * draws the whole dish.
 */
public class DishPanelBlock extends DirectionalBlock {
    public static final MapCodec<DishPanelBlock> CODEC = simpleCodec(DishPanelBlock::new);
    public static final BooleanProperty FORMED = BooleanProperty.create("formed");

    private static final VoxelShape[] SHAPES = shapes(4);

    public DishPanelBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.defaultBlockState().setValue(FACING, Direction.UP).setValue(FORMED, false));
    }

    @Override
    protected MapCodec<? extends DirectionalBlock> codec() {
        return CODEC;
    }

    /** @return for each direction, a slab of this many pixels thick against the opposite side of the block. */
    static VoxelShape[] shapes(double depth) {
        VoxelShape[] shapes = new VoxelShape[6];
        shapes[Direction.UP.ordinal()] = Block.box(0, 0, 0, 16, depth, 16);
        shapes[Direction.DOWN.ordinal()] = Block.box(0, 16 - depth, 0, 16, 16, 16);
        shapes[Direction.SOUTH.ordinal()] = Block.box(0, 0, 0, 16, 16, depth);
        shapes[Direction.NORTH.ordinal()] = Block.box(0, 0, 16 - depth, 16, 16, 16);
        shapes[Direction.EAST.ordinal()] = Block.box(0, 0, 0, depth, 16, 16);
        shapes[Direction.WEST.ordinal()] = Block.box(16 - depth, 0, 0, 16, 16, 16);
        return shapes;
    }

    /** Lines up with the array being extended when placed against its edge, and otherwise points out of the clicked face. */
    static Direction placementFacing(BlockPlaceContext context) {
        Direction face = context.getClickedFace();
        BlockState against = context.getLevel().getBlockState(context.getClickedPos().relative(face.getOpposite()));
        if (against.getBlock() instanceof DishPanelBlock || against.getBlock() instanceof DishArrayBlock) {
            Direction facing = against.getValue(FACING);
            if (facing.getAxis() != face.getAxis()) return facing;
        }
        return face;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, FORMED);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(FACING, placementFacing(context));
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
        return state.getValue(FORMED) ? RenderShape.INVISIBLE : RenderShape.MODEL;
    }

    /** Shows itself again if its array has gone missing. An array that is still there claims it back when it next checks. */
    @Override
    public BlockState updateShape(BlockState state, Direction direction, BlockState otherState, LevelAccessor level, BlockPos pos, BlockPos otherPos) {
        if (state.getValue(FORMED) && !level.isClientSide() && DishArrayBlockEntity.findArray(level, pos, state.getValue(FACING)) == null) {
            return state.setValue(FORMED, false);
        }
        return state;
    }
}
