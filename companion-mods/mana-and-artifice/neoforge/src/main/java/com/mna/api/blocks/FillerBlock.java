package com.mna.api.blocks;

import com.mna.api.ManaAndArtificeMod;
import com.mna.api.blocks.interfaces.IDontCreateBlockItem;
import com.mna.api.blocks.tile.IOffsetTile;
import com.mna.blocks.BlockInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;
import net.minecraft.core.registries.BuiltInRegistries;

public class FillerBlock extends WaterloggableBlock implements IDontCreateBlockItem, EntityBlock {
    public FillerBlock() {
        super(Properties.of().pushReaction(PushReaction.BLOCK).noOcclusion().strength(1.5F).isSuffocating(BlockInit.NEVER), false);
    }

    public void onBlockExploded(BlockState state, Level world, BlockPos pos, Explosion explosion) {
        BlockPos offsetPos = this.getOffsetPos(world, pos);
        if (!world.isEmptyBlock(offsetPos) && !offsetPos.equals(pos)) {
            world.removeBlock(offsetPos, true);
        }

        super.onBlockExploded(state, world, pos, explosion);
    }

    public void onRemove(BlockState state, Level world, BlockPos pos, BlockState newState, boolean isMoving) {
        BlockPos offsetPos = this.getOffsetPos(world, pos);
        if (!world.isEmptyBlock(offsetPos) && !offsetPos.equals(pos) && !newState.getBlock().equals(Blocks.BARRIER)) {
            world.destroyBlock(offsetPos, true);
        }

        super.onRemove(state, world, pos, newState, isMoving);
    }

    public PushReaction getPistonPushReaction(BlockState p_149656_1_) {
        return PushReaction.BLOCK;
    }

    @Nullable
    public PathType getBlockPathType(BlockState state, BlockGetter level, BlockPos pos, @Nullable Mob mob) {
        return PathType.BLOCKED;
    }

    public InteractionResult use(BlockState state, Level world, BlockPos pos, Player player, InteractionHand hand, BlockHitResult rayTrace) {
        BlockPos offsetPos = this.getOffsetPos(world, pos);
        if (!world.isEmptyBlock(offsetPos) && !offsetPos.equals(pos)) {
            BlockHitResult brtr = new BlockHitResult(rayTrace.getLocation(), rayTrace.getDirection(), offsetPos, rayTrace.isInside());
            return world.getBlockState(offsetPos).useWithoutItem(world, player, brtr);
        } else {
            return InteractionResult.CONSUME;
        }
    }

    public void onNeighborChange(BlockState state, LevelReader level, BlockPos pos, BlockPos neighbor) {
        BlockPos offsetPos = this.getOffsetPos(level, pos);
        if (!level.isEmptyBlock(offsetPos) && !offsetPos.equals(pos)) {
            level.getBlockState(offsetPos).onNeighborChange(level, offsetPos, neighbor);
        }

        super.onNeighborChange(state, level, offsetPos, neighbor);
    }

    public void neighborChanged(BlockState pState, Level pLevel, BlockPos pPos, Block pNeighborBlock, BlockPos pNeighborPos, boolean pMovedByPiston) {
        BlockPos offsetPos = this.getOffsetPos(pLevel, pPos);
        if (!pLevel.isEmptyBlock(offsetPos) && !offsetPos.equals(pPos)) {
            pLevel.getBlockState(offsetPos).handleNeighborChanged(pLevel, offsetPos, pNeighborBlock, pNeighborPos, pMovedByPiston);
        }

        super.neighborChanged(pState, pLevel, pPos, pNeighborBlock, pNeighborPos, pMovedByPiston);
    }

    public boolean skipRendering(BlockState p_200122_1_, BlockState p_200122_2_, Direction p_200122_3_) {
        return true;
    }

    private BlockPos getOffsetPos(BlockGetter world, BlockPos origin) {
        IOffsetTile tile = (IOffsetTile)world.getBlockEntity(origin);
        if (tile == null) {
            return origin;
        }

        BlockPos offset = tile.getOffset();
        return origin.offset(offset);
    }

    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return ManaAndArtificeMod.getTileHelper().createOffsetTile(pos, state);
    }

    public static void setAtOffsetFrom(LevelAccessor world, BlockPos pos, BlockPos offset) {
        Block filler = BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("mna", "filler_block"));
        BlockPos offsetPos = pos.offset(offset);
        world.setBlock(offsetPos, filler.defaultBlockState(), 3);
        ((IOffsetTile)world.getBlockEntity(offsetPos)).setOffset(new BlockPos(offset.getX() * -1, offset.getY() * -1, offset.getZ() * -1));
    }

    public boolean propagatesSkylightDown(BlockState p_200123_1_, BlockGetter p_200123_2_, BlockPos p_200123_3_) {
        return true;
    }

    public RenderShape getRenderShape(BlockState p_149645_1_) {
        return RenderShape.INVISIBLE;
    }

    protected void spawnDestroyParticles(Level world, Player player, BlockPos pos, BlockState state) {
        BlockPos offsetPos = this.getOffsetPos(world, pos);
        BlockState offsetState = world.getBlockState(offsetPos);
        world.levelEvent(player, 2001, pos, getId(offsetState));
    }

    public VoxelShape getShape(BlockState pState, BlockGetter pLevel, BlockPos pPos, CollisionContext pContext) {
        BlockPos offsetPos = this.getOffsetPos(pLevel, pPos);
        if (!offsetPos.equals(pPos)) {
            BlockState offsetState = pLevel.getBlockState(offsetPos);
            if (offsetState.getBlock() instanceof BlockWithOffset bwo) {
                return bwo.getOffsetShape(pPos.subtract(offsetPos), offsetState, offsetPos, pLevel, pContext);
            }

            if (offsetState.getBlock() instanceof WaterloggableBlockWithOffset bwo) {
                return bwo.getOffsetShape(pPos.subtract(offsetPos), offsetState, offsetPos, pLevel, pContext);
            }
        }

        return Shapes.block();
    }
}
