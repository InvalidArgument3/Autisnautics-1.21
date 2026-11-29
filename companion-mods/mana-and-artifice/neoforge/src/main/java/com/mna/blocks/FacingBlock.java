package com.mna.blocks;

import com.mna.api.blocks.WaterloggableBlock;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;

public class FacingBlock extends WaterloggableBlock {
    public static final IntegerProperty SURFACE_TYPE = IntegerProperty.create("surface", 1, 3);
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;

    protected FacingBlock(Properties builder) {
        super(builder, false);
        this.registerDefaultState((BlockState)((BlockState)this.stateDefinition.any()).setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(new Property[]{SURFACE_TYPE, FACING});
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        int surfaceType;
        Direction face;
        if (context.getClickedFace() == Direction.UP) {
            surfaceType = 1;
            face = context.getHorizontalDirection().getOpposite();
        } else if (context.getClickedFace() == Direction.DOWN) {
            surfaceType = 2;
            face = context.getHorizontalDirection().getOpposite();
        } else {
            surfaceType = 3;
            face = context.getClickedFace();
        }

        return (BlockState)((BlockState)super.getStateForPlacement(context).setValue(FACING, face)).setValue(SURFACE_TYPE, surfaceType);
    }
}
