package com.mna.blocks.utility;

import com.mna.api.blocks.interfaces.IDontCreateBlockItem;
import com.mna.api.tools.MATags;
import com.mna.api.tools.RLoc;
import com.mojang.datafixers.util.Pair;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.Vec3;

public class CloudBlock extends Block implements IDontCreateBlockItem {
    public static final float WATER_CAULDRON_FILL_PROBABILITY_PER_RANDOM_TICK = 0.17578125F;

    public CloudBlock() {
        super(Properties.of().mapColor(MapColor.WATER).pushReaction(PushReaction.DESTROY).noCollission().noOcclusion().randomTicks());
    }

    public void animateTick(BlockState pState, Level pLevel, BlockPos pPos, RandomSource pRandom) {
        Vec3 drop = Vec3.atBottomCenterOf(pPos).add(-0.5 + Math.random(), 0.0, -0.5 + Math.random());
        pLevel.addParticle(ParticleTypes.DRIPPING_WATER, drop.x, drop.y, drop.z, 0.0, 0.0, 0.0);
    }

    public void randomTick(BlockState pState, ServerLevel pLevel, BlockPos pPos, RandomSource pRandom) {
        Pair<BlockState, BlockPos> below = this.getNonAirBlockBelow(pPos, pLevel);
        if (below != null) {
            BlockState belowState = (BlockState)below.getFirst();
            BlockPos belowPos = (BlockPos)below.getSecond();
            if (belowState.getBlock() == Blocks.CAULDRON) {
                if (pRandom.nextFloat() <= 0.17578125F) {
                    pLevel.setBlock(belowPos, (BlockState)Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 1), 3);
                }

                return;
            }

            if (belowState.getBlock() == Blocks.WATER_CAULDRON) {
                int existingFillLevel = (Integer)belowState.getValue(LayeredCauldronBlock.LEVEL);
                if (existingFillLevel < 3 && pRandom.nextFloat() <= 1.0F) {
                    pLevel.setBlock(belowPos, (BlockState)belowState.setValue(LayeredCauldronBlock.LEVEL, existingFillLevel + 1), 3);
                }

                return;
            }

            boolean no_age = MATags.isBlockIn(belowState.getBlock(), RLoc.create("construct_harvestables_no_age"));
            boolean valid = no_age || MATags.isBlockIn(belowState.getBlock(), RLoc.create("construct_harvestables"));
            if (valid) {
                if (belowState.isRandomlyTicking()) {
                    belowState.randomTick(pLevel, belowPos, pRandom);
                }

                pLevel.scheduleTick(belowPos, belowState.getBlock(), 1);
            }
        }
    }

    @Nullable
    private Pair<BlockState, BlockPos> getNonAirBlockBelow(BlockPos pPos, ServerLevel pLevel) {
        int count = 0;
        BlockPos pos = pPos.below();

        BlockState belowState;
        for (belowState = pLevel.getBlockState(pos); count++ < 5 && belowState.isAir(); belowState = pLevel.getBlockState(pos)) {
            pos = pos.below();
        }

        return belowState.isAir() ? null : new Pair(belowState, pos);
    }
}
