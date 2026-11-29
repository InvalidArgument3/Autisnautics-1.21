package com.mna.blocks.sorcery;

import com.mna.api.blocks.interfaces.ITranslucentBlock;
import com.mna.api.sound.SFX;
import com.mna.blocks.tileentities.SpectralTile;
import com.mna.blocks.tileentities.init.TileEntityInit;
import com.mna.gui.containers.block.ContainerSpectralStonecutter;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.StonecutterBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class SpectralStonecutterBlock extends StonecutterBlock implements ITranslucentBlock, EntityBlock, SimpleWaterloggedBlock {
    public static final Component CONTAINER_TITLE = Component.translatable("container.stonecutter");
    private static final VoxelShape SHAPE_WE = Shapes.or(
        Block.box(5.5, 6.0, 5.5, 10.5, 10.0, 10.5),
        new VoxelShape[]{Block.box(3.5, 10.0, 3.5, 12.5, 14.0, 12.5), Block.box(1.5, 14.0, 5.5, 14.5, 16.0, 10.5)}
    );
    private static final VoxelShape SHAPE_NS = Shapes.or(
        Block.box(5.5, 6.0, 5.5, 10.5, 10.0, 10.5),
        new VoxelShape[]{Block.box(3.5, 10.0, 3.5, 12.5, 14.0, 12.5), Block.box(5.5, 14.0, 1.5, 10.5, 16.0, 14.5)}
    );

    public SpectralStonecutterBlock(Properties p_i48450_1_) {
        super(p_i48450_1_);
        this.registerDefaultState(
            (BlockState)((BlockState)this.defaultBlockState().setValue(SpectralCraftingTableBlock.PERMANENT, false)).setValue(BlockStateProperties.WATERLOGGED, false)
        );
    }

    public BlockState getStateForPlacement(BlockPlaceContext pContext) {
        BlockState base = super.getStateForPlacement(pContext);
        if (base == null) {
            return base;
        }

        BlockPos blockpos = pContext.getClickedPos();
        BlockState blockstate = pContext.getLevel().getBlockState(blockpos);
        if (blockstate.is(this)) {
            base = (BlockState)base.setValue(BlockStateProperties.WATERLOGGED, false);
        } else {
            FluidState fluidstate = pContext.getLevel().getFluidState(blockpos);
            base = (BlockState)base.setValue(BlockStateProperties.WATERLOGGED, fluidstate.getType() == Fluids.WATER);
        }

        return base;
    }

    @Nullable
    public MenuProvider getMenuProvider(BlockState p_220052_1_, Level p_220052_2_, BlockPos p_220052_3_) {
        return new SimpleMenuProvider(
            (p_220272_2_, p_220272_3_, p_220272_4_) -> new ContainerSpectralStonecutter(
                p_220272_2_, p_220272_3_, ContainerLevelAccess.create(p_220052_2_, p_220052_3_)
            ),
            CONTAINER_TITLE
        );
    }

    protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(new Property[]{SpectralCraftingTableBlock.PERMANENT});
        builder.add(new Property[]{BlockStateProperties.WATERLOGGED});
    }

    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SpectralTile(pos, state);
    }

    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if ((Boolean)state.getValue(SpectralCraftingTableBlock.PERMANENT)) {
            return null;
        } else {
            return type == TileEntityInit.SPECTRAL_TILE.get() && !level.isClientSide()
                ? (lvl, pos, state1, be) -> SpectralTile.ServerTick(lvl, pos, state1, (SpectralTile)be)
                : null;
        }
    }

    public RenderShape getRenderShape(BlockState p_60550_) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    public FluidState getFluidState(BlockState state) {
        return state.getValue(BlockStateProperties.WATERLOGGED) ? Fluids.WATER.getSource(false) : Fluids.EMPTY.defaultFluidState();
    }

    public boolean placeLiquid(LevelAccessor worldIn, BlockPos pos, BlockState state, FluidState fluidStateIn) {
        return SimpleWaterloggedBlock.super.placeLiquid(worldIn, pos, state, fluidStateIn);
    }

    public boolean canPlaceLiquid(@javax.annotation.Nullable net.minecraft.world.entity.player.Player player, BlockGetter worldIn, BlockPos pos, BlockState state, Fluid fluidIn) {
        return SimpleWaterloggedBlock.super.canPlaceLiquid(player, worldIn, pos, state, fluidIn);
    }

    public BlockState updateShape(BlockState stateIn, Direction facing, BlockState facingState, LevelAccessor worldIn, BlockPos currentPos, BlockPos facingPos) {
        if ((Boolean)stateIn.getValue(BlockStateProperties.WATERLOGGED)) {
            worldIn.scheduleTick(currentPos, Fluids.WATER, Fluids.WATER.getTickDelay(worldIn));
        }

        return stateIn;
    }

    public boolean isPathfindable(BlockState state, BlockGetter worldIn, BlockPos pos, PathComputationType type) {
        switch (type) {
            case LAND:
                return false;
            case WATER:
                return worldIn.getFluidState(pos).is(FluidTags.WATER);
            case AIR:
                return false;
            default:
                return false;
        }
    }

    public void stepOn(Level pLevel, BlockPos pPos, BlockState pState, Entity pEntity) {
        if (pEntity instanceof LivingEntity && pEntity.hurt(pEntity.damageSources().generic(), 4.0F)) {
            pLevel.playSound(null, pPos, SFX.Event.Block.SAW_CUT, SoundSource.BLOCKS, 1.0F, (float)(0.9 + Math.random() * 0.2));
        }
    }

    public VoxelShape getShape(BlockState pState, BlockGetter pLevel, BlockPos pPos, CollisionContext pContext) {
        Direction facing = (Direction)pState.getValue(HorizontalDirectionalBlock.FACING);
        switch (facing) {
            case NORTH:
            case SOUTH:
                return SHAPE_NS;
            case EAST:
            case WEST:
                return SHAPE_WE;
            default:
                return Shapes.block();
        }
    }
}
