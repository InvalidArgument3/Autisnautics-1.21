package com.mna.blocks.artifice;

import com.mna.blocks.BlockInit;
import com.mna.blocks.tileentities.wizard_lab.FumePrismTile;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class FumePrismBlock extends Block implements EntityBlock {
    public FumePrismBlock() {
        super(Properties.of().mapColor(MapColor.WOOD).instrument(NoteBlockInstrument.BASS).noOcclusion().strength(3.0F).isSuffocating(BlockInit.NEVER));
    }

    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    public BlockEntity newBlockEntity(BlockPos pPos, BlockState pState) {
        return new FumePrismTile(pPos, pState);
    }

    public VoxelShape getShape(BlockState pState, BlockGetter pLevel, BlockPos pPos, CollisionContext pContext) {
        return Shapes.or(
            Block.box(5.0, -1.0, 5.0, 11.0, 2.0, 11.0),
            new VoxelShape[]{
                Block.box(6.0, 2.0, 6.0, 10.0, 6.0, 10.0),
                Block.box(5.0, -6.0, 5.0, 6.0, 0.0, 6.0),
                Block.box(5.0, -6.0, 10.0, 6.0, 0.0, 11.0),
                Block.box(10.0, -6.0, 5.0, 11.0, 0.0, 6.0),
                Block.box(10.0, -6.0, 10.0, 11.0, 0.0, 11.0)
            }
        );
    }

    public boolean canSurvive(BlockState pState, LevelReader pLevel, BlockPos pPos) {
        BlockState below = pLevel.getBlockState(pPos.below(2));
        return below.getBlock() instanceof EldrinFumeBlock;
    }
}
