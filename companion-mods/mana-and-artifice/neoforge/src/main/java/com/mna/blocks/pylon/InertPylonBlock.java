package com.mna.blocks.pylon;

import com.mna.api.blocks.WaterloggableBlockWithOffset;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class InertPylonBlock extends WaterloggableBlockWithOffset {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    private static final VoxelShape MAIN_WE = Block.box(4.0, 0.0, 0.0, 12.0, 16.0, 16.0);
    private static final VoxelShape MAIN_NS = Block.box(0.0, 0.0, 4.0, 16.0, 16.0, 12.0);
    private static final VoxelShape OFFSET_1_WE = Block.box(5.0, 0.0, 0.0, 11.0, 16.0, 16.0);
    private static final VoxelShape OFFSET_1_NS = Block.box(0.0, 0.0, 5.0, 16.0, 16.0, 11.0);
    private static final VoxelShape OFFSET_2_WE = Block.box(5.0, 0.0, 2.0, 11.0, 16.0, 14.0);
    private static final VoxelShape OFFSET_2_NS = Block.box(2.0, 0.0, 5.0, 14.0, 16.0, 11.0);

    public InertPylonBlock(Properties pProperties) {
        super(pProperties, false, new BlockPos(0, 1, 0), new BlockPos(0, 2, 0));
    }

    @Override
    protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(new Property[]{FACING});
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return (BlockState)super.getStateForPlacement(context).setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    public VoxelShape getShape(BlockState pState, BlockGetter pLevel, BlockPos pPos, CollisionContext pContext) {
        Direction facing = (Direction)pState.getValue(FACING);
        boolean sideways = facing == Direction.EAST || facing == Direction.WEST;
        return sideways ? MAIN_WE : MAIN_NS;
    }

    @Override
    public VoxelShape getOffsetShape(BlockPos delta, BlockState state, BlockPos parentPos, BlockGetter pLevel, CollisionContext pContext) {
        Direction facing = (Direction)state.getValue(FACING);
        boolean sideways = facing == Direction.EAST || facing == Direction.WEST;
        switch (delta.getY()) {
            case 1:
                return sideways ? OFFSET_1_WE : OFFSET_1_NS;
            case 2:
                return sideways ? OFFSET_2_WE : OFFSET_2_NS;
            default:
                return Shapes.block();
        }
    }
}
