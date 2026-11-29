package com.mna.blocks.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class MASandFlowerBlock extends MAFlowerBlock {
    protected static final VoxelShape SHAPE = Block.box(5.0, 0.0, 5.0, 11.0, 10.0, 11.0);

    public MASandFlowerBlock(Properties properties) {
        super(properties.noCollission());
    }

    @Override
    public RenderShape getRenderShape(BlockState blockState) {
        return RenderShape.MODEL;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter worldIn, BlockPos pos, CollisionContext context) {
        Vec3 vec3d = state.getOffset(worldIn, pos);
        return SHAPE.move(vec3d.x, vec3d.y, vec3d.z);
    }

    protected boolean mayPlaceOn(BlockState state, BlockGetter worldIn, BlockPos pos) {
        Block block = state.getBlock();
        return block == Blocks.SAND
            || block == Blocks.RED_SAND
            || block == Blocks.TERRACOTTA
            || block == Blocks.WHITE_TERRACOTTA
            || block == Blocks.ORANGE_TERRACOTTA
            || block == Blocks.MAGENTA_TERRACOTTA
            || block == Blocks.LIGHT_BLUE_TERRACOTTA
            || block == Blocks.YELLOW_TERRACOTTA
            || block == Blocks.LIME_TERRACOTTA
            || block == Blocks.PINK_TERRACOTTA
            || block == Blocks.GRAY_TERRACOTTA
            || block == Blocks.LIGHT_GRAY_TERRACOTTA
            || block == Blocks.CYAN_TERRACOTTA
            || block == Blocks.PURPLE_TERRACOTTA
            || block == Blocks.BLUE_TERRACOTTA
            || block == Blocks.BROWN_TERRACOTTA
            || block == Blocks.GREEN_TERRACOTTA
            || block == Blocks.RED_TERRACOTTA
            || block == Blocks.BLACK_TERRACOTTA
            || block == Blocks.DIRT
            || block == Blocks.COARSE_DIRT
            || block == Blocks.PODZOL;
    }

    public boolean canSurvive(BlockState state, LevelReader worldIn, BlockPos pos) {
        return this.mayPlaceOn(worldIn.getBlockState(pos.below()), worldIn, pos.below());
    }

    public BlockState updateShape(BlockState stateIn, Direction facing, BlockState facingState, LevelAccessor worldIn, BlockPos currentPos, BlockPos facingPos) {
        if (!stateIn.canSurvive(worldIn, currentPos)) {
            worldIn.scheduleTick(currentPos, this, 1);
        }

        return super.updateShape(stateIn, facing, facingState, worldIn, currentPos, facingPos);
    }

    public void tick(BlockState state, ServerLevel worldIn, BlockPos pos, RandomSource rand) {
        if (!state.canSurvive(worldIn, pos)) {
            worldIn.destroyBlock(pos, true);
        }
    }
}
