package com.mna.blocks.artifice;

import com.mna.ManaAndArtifice;
import com.mna.api.blocks.WaterloggableBlockWithOffset;
import com.mna.api.particles.MAParticleType;
import com.mna.api.particles.ParticleInit;
import com.mna.blocks.tileentities.RunicLightTile;
import com.mna.tools.math.MathUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class RunicLightBlock extends WaterloggableBlockWithOffset implements EntityBlock {
    private static final VoxelShape SHAPE_MAIN = Shapes.or(Block.box(4.5, 0.0, 4.5, 11.5, 3.0, 11.5), Block.box(6.5, 3.0, 6.5, 9.5, 16.0, 9.5));
    private static final VoxelShape SHAPE_OFFSET = Shapes.or(
        Block.box(4.5, 3.0, 4.5, 11.5, 6.0, 11.5),
        new VoxelShape[]{
            Block.box(6.5, 0.0, 6.5, 9.5, 3.0, 9.5),
            Block.box(5.5, 6.0, 5.5, 10.5, 12.0, 10.5),
            Block.box(4.5, 12.0, 4.5, 11.5, 14.0, 11.5),
            Block.box(5.5, 14.0, 5.5, 10.5, 15.0, 10.5),
            Block.box(7.5, 15.0, 7.5, 8.5, 16.0, 8.5)
        }
    );

    public RunicLightBlock(Properties properties) {
        super(properties, false, new BlockPos(0, 1, 0));
        this.registerDefaultState(
            (BlockState)((BlockState)this.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH))
                .setValue(BlockStateProperties.LIT, true)
        );
    }

    @Override
    protected void createBlockStateDefinition(Builder<Block, BlockState> pBuilder) {
        super.createBlockStateDefinition(pBuilder);
        pBuilder.add(new Property[]{HorizontalDirectionalBlock.FACING});
        pBuilder.add(new Property[]{BlockStateProperties.LIT});
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction direction = context.getHorizontalDirection().getOpposite();
        return (BlockState)((BlockState)super.getStateForPlacement(context).setValue(HorizontalDirectionalBlock.FACING, direction))
            .setValue(BlockStateProperties.LIT, context.getLevel().hasNeighborSignal(context.getClickedPos()));
    }

    public void animateTick(BlockState stateIn, Level worldIn, BlockPos pos, RandomSource rand) {
        if (!(Boolean)stateIn.getValue(BlockStateProperties.LIT)) {
            float pPartialTick = ManaAndArtifice.instance.proxy.getPartialTick();
            double sinA = Math.sin(((float)worldIn.getGameTime() + pPartialTick) / 10.0F);
            double cosZ = Math.cos(((float)worldIn.getGameTime() + pPartialTick) / 10.0F);
            double sinB = Math.sin(((float)worldIn.getGameTime() + pPartialTick) / 20.0F);
            double offsetY = 0.075 * sinA;
            double offsetX = 0.035 * sinB;
            double offsetZ = 0.035 * cosZ;
            worldIn.addParticle(
                new MAParticleType(ParticleInit.BLUE_SPARKLE_STATIONARY.get()).setMaxAge(100),
                pos.getX() + 0.5 + offsetX,
                pos.getY() + 1.575 + offsetY,
                pos.getZ() + 0.5 + offsetZ,
                MathUtils.RandomBetween(-0.02F, 0.02F),
                MathUtils.RandomBetween(0.0F, 0.02F),
                MathUtils.RandomBetween(-0.02F, 0.02F)
            );
        }
    }

    public BlockEntity newBlockEntity(BlockPos pPos, BlockState pState) {
        return new RunicLightTile(pPos, pState).setRuneword("light");
    }

    public void neighborChanged(BlockState pState, Level pLevel, BlockPos pPos, Block pBlock, BlockPos pFromPos, boolean pIsMoving) {
        if (!pLevel.isClientSide) {
            boolean flag = (Boolean)pState.getValue(BlockStateProperties.LIT);
            if (flag != pLevel.hasNeighborSignal(pPos)) {
                if (flag) {
                    pLevel.scheduleTick(pPos, this, 4);
                } else {
                    pLevel.setBlock(pPos, (BlockState)pState.cycle(BlockStateProperties.LIT), 2);
                }
            }
        }
    }

    public void tick(BlockState pState, ServerLevel pLevel, BlockPos pPos, RandomSource pRandom) {
        if ((Boolean)pState.getValue(BlockStateProperties.LIT) && !pLevel.hasNeighborSignal(pPos)) {
            pLevel.setBlock(pPos, (BlockState)pState.cycle(BlockStateProperties.LIT), 2);
        }
    }

    @Override
    public VoxelShape getOffsetShape(BlockPos delta, BlockState state, BlockPos parentPos, BlockGetter pLevel, CollisionContext pContext) {
        return SHAPE_OFFSET;
    }

    public VoxelShape getShape(BlockState pState, BlockGetter pLevel, BlockPos pPos, CollisionContext pContext) {
        return SHAPE_MAIN;
    }
}
