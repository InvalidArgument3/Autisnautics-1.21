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
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.core.registries.BuiltInRegistries;

public abstract class BlockWithOffset extends Block implements IOffsetPlace {
    private BlockPos[] offsets;

    public BlockWithOffset(Properties properties, BlockPos... offsets) {
        super(properties);
        this.offsets = offsets;
    }

    public void onPlace(BlockState oldState, Level world, BlockPos pos, BlockState newState, boolean p_220082_5_) {
        for (BlockPos offset : this.offsets) {
            BlockPos offsetPos = pos.offset(offset);
            if (world.isEmptyBlock(offsetPos)) {
                FillerBlock.setAtOffsetFrom(world, pos, offset);
            }
        }
    }

    public void onRemove(BlockState state, Level world, BlockPos pos, BlockState newState, boolean doDrops) {
        if (state.getBlock() != newState.getBlock()) {
            Block filler = BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("mna", "filler_block"));

            for (BlockPos offset : this.offsets) {
                BlockPos offsetPos = pos.offset(offset);
                BlockState offsetState = world.getBlockState(offsetPos);
                if (offsetState.getBlock() == filler) {
                    world.destroyBlock(offsetPos, false);
                }
            }
        }

        super.onRemove(state, world, pos, newState, doDrops);
    }

    @Nullable
    public PushReaction getPistonPushReaction(BlockState state) {
        return PushReaction.BLOCK;
    }

    @Nullable
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos pos = context.getClickedPos();

        for (BlockPos offset : this.offsets) {
            BlockPos offsetPos = pos.offset(offset);
            if (!context.getLevel().isEmptyBlock(offsetPos)) {
                return null;
            }
        }

        return this.defaultBlockState();
    }

    protected void spawnDestroyParticles(Level world, Player player, BlockPos pos, BlockState state) {
        Block filler = BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("mna", "filler_block"));

        for (BlockPos offset : this.offsets) {
            BlockPos offsetPos = pos.offset(offset);
            BlockState offsetState = world.getBlockState(offsetPos);
            if (offsetState.getBlock() == filler) {
                world.levelEvent(player, 2001, offsetPos, getId(state));
            }
        }

        world.levelEvent(player, 2001, pos, getId(state));
    }

    @Override
    public BlockPlaceContext adjustPlacement(BlockPlaceContext attempted) {
        return attempted;
    }

    public VoxelShape getOffsetShape(BlockPos delta, BlockState parentState, BlockPos parentPos, BlockGetter pLevel, CollisionContext pContext) {
        return Shapes.block();
    }
}
