package com.mna.blocks.utility;

import com.mna.api.blocks.WaterloggableBlock;
import com.mna.api.blocks.interfaces.IDontCreateBlockItem;
import com.mna.api.particles.MAParticleType;
import com.mna.api.particles.ParticleInit;
import com.mna.blocks.BlockInit;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.ticks.TickPriority;
import org.jetbrains.annotations.Nullable;

public class InvisibleLight extends WaterloggableBlock implements IDontCreateBlockItem {
    public InvisibleLight() {
        super(
            Properties.of().strength(0.0F).noOcclusion().lightLevel(state -> 15).replaceable().noCollission().noLootTable().air().isSuffocating(BlockInit.NEVER),
            false
        );
        this.registerDefaultState((BlockState)this.defaultBlockState().setValue(BlockStateProperties.DELAY, 4));
    }

    @Override
    protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(new Property[]{BlockStateProperties.DELAY});
    }

    public boolean canBeReplaced(BlockState state, BlockPlaceContext useContext) {
        return true;
    }

    public VoxelShape getShape(BlockState pState, BlockGetter pLevel, BlockPos pPos, CollisionContext pContext) {
        return Shapes.empty();
    }

    @Nullable
    public PathType getBlockPathType(BlockState state, BlockGetter level, BlockPos pos, @Nullable Mob mob) {
        return PathType.OPEN;
    }

    public void animateTick(BlockState pState, Level pLevel, BlockPos pPos, RandomSource pRandom) {
        if (pRandom.nextInt(10) < 2) {
            for (int i = 0; i < 5; i++) {
                pLevel.addParticle(
                    new MAParticleType(ParticleInit.ARCANE.get()),
                    pPos.getX() + 0.25F + Math.random() * 0.5,
                    pPos.getY() + 0.25F + Math.random() * 0.5,
                    pPos.getZ() + 0.25F + Math.random() * 0.5,
                    -0.005F + Math.random() * 0.01F,
                    -0.005F + Math.random() * 0.01F,
                    -0.005F + Math.random() * 0.01F
                );
            }
        }
    }

    public void tick(BlockState state, ServerLevel worldIn, BlockPos pos, RandomSource rand) {
        int delay = (Integer)state.getValue(BlockStateProperties.DELAY);
        if (delay > 1) {
            worldIn.setBlockAndUpdate(pos, (BlockState)state.setValue(BlockStateProperties.DELAY, delay - 1));
            worldIn.scheduleTick(new BlockPos(pos), this, 2400, TickPriority.EXTREMELY_LOW);
        } else {
            worldIn.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
        }
    }
}
