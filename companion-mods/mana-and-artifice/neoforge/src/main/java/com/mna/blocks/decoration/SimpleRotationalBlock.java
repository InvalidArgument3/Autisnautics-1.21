package com.mna.blocks.decoration;

import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;

public class SimpleRotationalBlock extends Block {
    public static final IntegerProperty SURFACE_TYPE = IntegerProperty.create("surface", 1, 3);
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;

    public SimpleRotationalBlock(Properties p_i48377_1_) {
        super(p_i48377_1_);
    }

    protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(new Property[]{SURFACE_TYPE, FACING});
    }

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

    public BlockState mirror(BlockState pState, Mirror pMirror) {
        return pState.rotate(pMirror.getRotation((Direction)pState.getValue(FACING)));
    }

    public BlockState rotate(BlockState pState, Rotation pRotation) {
        return (BlockState)pState.setValue(FACING, pRotation.rotate((Direction)pState.getValue(FACING)));
    }
}
