package com.mna.api.blocks;

import com.mna.api.blocks.interfaces.IOffsetPlace;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.core.registries.BuiltInRegistries;

public abstract class WaterloggableBlockWithOffset extends WaterloggableBlock implements IOffsetPlace {
    private final BlockPos[] offsets;

    public WaterloggableBlockWithOffset(Properties properties, boolean startWaterlogged, BlockPos... offsets) {
        super(properties, startWaterlogged);
        this.offsets = offsets;
    }

    public void onPlace(BlockState oldState, Level world, BlockPos pos, BlockState newState, boolean p_220082_5_) {
        for (BlockPos offset : this.getOffsets(oldState)) {
            BlockPos offsetPos = pos.offset(offset);
            if (world.isEmptyBlock(offsetPos)) {
                FillerBlock.setAtOffsetFrom(world, pos, offset);
            }
        }
    }

    public void onRemove(BlockState state, Level world, BlockPos pos, BlockState newState, boolean isMoving) {
        Block filler = BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("mna", "filler_block"));
        if (state.getBlock() != newState.getBlock()) {
            for (BlockPos offset : this.getOffsets(state)) {
                BlockPos offsetPos = pos.offset(offset);
                BlockState offsetState = world.getBlockState(offsetPos);
                if (offsetState.getBlock() == filler) {
                    world.removeBlock(offsetPos, false);
                }
            }
        }

        super.onRemove(state, world, pos, newState, isMoving);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos pos = context.getClickedPos();

        for (BlockPos offset : this.getOffsets(context.getLevel().getBlockState(pos))) {
            BlockPos offsetPos = pos.offset(offset);
            if (!context.getLevel().isEmptyBlock(offsetPos)) {
                FluidState flState = context.getLevel().getFluidState(offsetPos);
                if (flState != null && !flState.isEmpty() && (flState.getType() == Fluids.WATER || flState.getType() == Fluids.FLOWING_WATER)) {
                    return (BlockState)this.defaultBlockState().setValue(BlockStateProperties.WATERLOGGED, true);
                }
            }
        }

        return this.defaultBlockState();
    }

    @Nullable
    public PushReaction getPistonPushReaction(BlockState state) {
        return PushReaction.BLOCK;
    }

    protected void spawnDestroyParticles(Level world, Player player, BlockPos pos, BlockState state) {
        Block filler = BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("mna", "filler_block"));

        for (BlockPos offset : this.getOffsets(state)) {
            BlockPos offsetPos = pos.offset(offset);
            BlockState offsetState = world.getBlockState(offsetPos);
            if (offsetState.getBlock() == filler) {
                world.levelEvent(player, 2001, offsetPos, getId(state));
            }
        }

        world.levelEvent(player, 2001, pos, getId(state));
    }

    protected BlockPos[] getOffsets(BlockState state) {
        return this.offsets;
    }

    @Override
    public BlockPlaceContext adjustPlacement(BlockPlaceContext attempted) {
        return attempted;
    }

    public VoxelShape getOffsetShape(BlockPos delta, BlockState parentState, BlockPos parentPos, BlockGetter pLevel, CollisionContext pContext) {
        return Shapes.block();
    }
}
