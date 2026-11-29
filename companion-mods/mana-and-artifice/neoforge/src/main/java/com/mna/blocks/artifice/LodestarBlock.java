package com.mna.blocks.artifice;

import com.mna.api.blocks.WaterloggableBlock;
import com.mna.blocks.BlockInit;
import com.mna.blocks.tileentities.LodestarTile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import com.mna.port.Menus;

public class LodestarBlock extends WaterloggableBlock implements EntityBlock {
    public static final IntegerProperty SURFACE_TYPE = IntegerProperty.create("surface", 1, 3);
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final BooleanProperty LOW_TIER = BooleanProperty.create("low_tier");
    private static final VoxelShape SHAPE_WE = Shapes.or(Block.box(4.0, 0.0, 3.0, 12.0, 6.5, 13.0), Block.box(2.0, 6.5, 1.0, 14.0, 14.0, 15.0));
    private static final VoxelShape SHAPE_NS = Shapes.or(Block.box(3.0, 0.0, 4.0, 13.0, 6.5, 12.0), Block.box(1.0, 6.5, 2.0, 15.0, 14.0, 14.0));
    private final boolean low_tier;

    public LodestarBlock(boolean low_tier) {
        super(Properties.of().noOcclusion().strength(5.0F, 1000.0F).isSuffocating(BlockInit.NEVER), false);
        this.low_tier = low_tier;
    }

    @Override
    protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(new Property[]{SURFACE_TYPE, FACING, LOW_TIER});
    }

    public VoxelShape getShape(BlockState state, BlockGetter worldIn, BlockPos pos, CollisionContext context) {
        if ((Boolean)state.getValue(LOW_TIER)) {
            Direction facing = (Direction)state.getValue(FACING);
            return facing != Direction.EAST && facing != Direction.WEST ? SHAPE_NS : SHAPE_WE;
        } else {
            return Block.box(2.0, 0.0, 2.0, 14.0, 18.0, 14.0);
        }
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        if (this.low_tier) {
            return (BlockState)((BlockState)((BlockState)super.getStateForPlacement(context).setValue(FACING, context.getHorizontalDirection().getOpposite())).setValue(SURFACE_TYPE, 3))
                .setValue(LOW_TIER, this.low_tier);
        }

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

        return (BlockState)((BlockState)((BlockState)super.getStateForPlacement(context).setValue(FACING, face)).setValue(SURFACE_TYPE, surfaceType))
            .setValue(LOW_TIER, this.low_tier);
    }

    public InteractionResult use(BlockState state, Level worldIn, BlockPos pos, Player player, InteractionHand handIn, BlockHitResult hit) {
        if (!worldIn.isClientSide) {
            LodestarTile lodestar = (LodestarTile)worldIn.getBlockEntity(pos);
            if (lodestar != null) {
                Menus.openScreen((ServerPlayer)player, lodestar, lodestar);
            }
        }

        return InteractionResult.sidedSuccess(worldIn.isClientSide);
    }

    public int getLightEmission(BlockState state, BlockGetter world, BlockPos pos) {
        return state.getValue(LOW_TIER) ? 0 : 10;
    }

    public RenderShape getRenderShape(BlockState state) {
        return this.low_tier ? RenderShape.MODEL : RenderShape.ENTITYBLOCK_ANIMATED;
    }

    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new LodestarTile(pos, state);
    }
}
