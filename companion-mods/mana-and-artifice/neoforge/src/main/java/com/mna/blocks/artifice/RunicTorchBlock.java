package com.mna.blocks.artifice;

import com.mna.api.blocks.BlockWithOffset;
import com.mna.api.particles.MAParticleType;
import com.mna.api.particles.ParticleInit;
import com.mna.blocks.tileentities.RunicLightTile;
import com.mna.tools.math.MathUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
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

public class RunicTorchBlock extends BlockWithOffset implements EntityBlock {
    private static final VoxelShape OFFSET_SHAPE = Shapes.or(Block.box(4.5, 3.0, 4.5, 11.5, 6.0, 11.5), Block.box(6.5, 0.0, 6.5, 9.5, 3.0, 9.5));
    private static final VoxelShape MAIN_SHAPE = Shapes.or(Block.box(4.5, 0.0, 4.5, 11.5, 3.0, 11.5), Block.box(6.5, 3.0, 6.5, 9.5, 16.0, 9.5));

    public RunicTorchBlock(Properties properties) {
        super(properties, new BlockPos(0, 1, 0));
        this.registerDefaultState(
            (BlockState)((BlockState)this.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH))
                .setValue(BlockStateProperties.LIT, true)
        );
    }

    protected void createBlockStateDefinition(Builder<Block, BlockState> pBuilder) {
        super.createBlockStateDefinition(pBuilder);
        pBuilder.add(new Property[]{HorizontalDirectionalBlock.FACING});
        pBuilder.add(new Property[]{BlockStateProperties.LIT});
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction direction = context.getHorizontalDirection().getOpposite();
        BlockState base = super.getStateForPlacement(context);
        return base != null
            ? (BlockState)((BlockState)super.getStateForPlacement(context).setValue(HorizontalDirectionalBlock.FACING, direction))
                .setValue(BlockStateProperties.LIT, context.getLevel().hasNeighborSignal(context.getClickedPos()))
            : null;
    }

    public void animateTick(BlockState stateIn, Level worldIn, BlockPos pos, RandomSource rand) {
        if (!(Boolean)stateIn.getValue(BlockStateProperties.LIT)) {
            for (int i = 0; i < 5; i++) {
                worldIn.addParticle(
                    new MAParticleType(ParticleInit.FLAME.get()).setMaxAge((int)(20.0 + Math.random() * 20.0)),
                    pos.getX() + MathUtils.RandomBetween(0.4F, 0.6F),
                    pos.getY() + 1.3F,
                    pos.getZ() + MathUtils.RandomBetween(0.4F, 0.6F),
                    0.0,
                    MathUtils.RandomBetween(0.0F, 0.02F),
                    0.0
                );
            }

            worldIn.addParticle(
                new MAParticleType(ParticleInit.COZY_SMOKE.get()),
                pos.getX() + MathUtils.RandomBetween(0.4F, 0.6F),
                pos.getY() + 1.3F,
                pos.getZ() + MathUtils.RandomBetween(0.4F, 0.6F),
                0.0,
                MathUtils.RandomBetween(0.02F, 0.03F),
                0.0
            );
            if (rand.nextInt(10) == 0) {
                worldIn.playLocalSound(
                    pos.getX() + 0.5,
                    pos.getY() + 0.5,
                    pos.getZ() + 0.5,
                    SoundEvents.CAMPFIRE_CRACKLE,
                    SoundSource.BLOCKS,
                    0.5F + rand.nextFloat(),
                    rand.nextFloat() * 0.7F + 0.6F,
                    false
                );
            }
        }
    }

    public BlockEntity newBlockEntity(BlockPos pPos, BlockState pState) {
        return new RunicLightTile(pPos, pState).setRuneword("flame").setTorch();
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
    public VoxelShape getOffsetShape(BlockPos delta, BlockState parentState, BlockPos parentPos, BlockGetter pLevel, CollisionContext pContext) {
        return OFFSET_SHAPE;
    }

    public VoxelShape getShape(BlockState pState, BlockGetter pLevel, BlockPos pPos, CollisionContext pContext) {
        return MAIN_SHAPE;
    }
}
