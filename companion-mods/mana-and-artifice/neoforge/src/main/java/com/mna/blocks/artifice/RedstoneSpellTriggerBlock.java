package com.mna.blocks.artifice;

import com.mna.api.blocks.ISpellInteractibleBlock;
import com.mna.api.spells.base.ISpellDefinition;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.material.MapColor;

public class RedstoneSpellTriggerBlock extends Block implements ISpellInteractibleBlock<RedstoneSpellTriggerBlock> {
    public static final IntegerProperty OUTPUT_POWER = IntegerProperty.create("output_power", 0, 15);

    public RedstoneSpellTriggerBlock() {
        super(Properties.of().mapColor(MapColor.METAL).strength(3.0F));
        this.registerDefaultState((BlockState)this.defaultBlockState().setValue(OUTPUT_POWER, 0));
    }

    protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
        builder.add(new Property[]{OUTPUT_POWER});
    }

    @Override
    public boolean onHitBySpell(Level world, BlockPos pos, ISpellDefinition spell) {
        world.setBlockAndUpdate(pos, (BlockState)this.defaultBlockState().setValue(OUTPUT_POWER, 15));
        world.updateNeighborsAt(pos, this);
        if (!world.isClientSide) {
            world.scheduleTick(new BlockPos(pos), this, 10);
        }

        return true;
    }

    public boolean isSignalSource(BlockState state) {
        return true;
    }

    public void tick(BlockState state, ServerLevel worldIn, BlockPos pos, RandomSource rand) {
        int power = (Integer)state.getValue(OUTPUT_POWER);
        if (power > 0) {
            worldIn.setBlockAndUpdate(pos, (BlockState)state.setValue(OUTPUT_POWER, power - 1));
            worldIn.updateNeighborsAt(pos, this);
            worldIn.scheduleTick(new BlockPos(pos), this, 10);
        }
    }

    public int getDirectSignal(BlockState blockState, BlockGetter blockAccess, BlockPos pos, Direction side) {
        return blockState.getSignal(blockAccess, pos, side);
    }

    public int getSignal(BlockState blockState, BlockGetter blockAccess, BlockPos pos, Direction side) {
        return (Integer)blockState.getValue(OUTPUT_POWER);
    }

    public boolean canConnectRedstone(BlockState state, BlockGetter world, BlockPos pos, Direction side) {
        return true;
    }
}
