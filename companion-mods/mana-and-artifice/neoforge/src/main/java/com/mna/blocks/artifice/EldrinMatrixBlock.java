package com.mna.blocks.artifice;

import com.mna.api.affinity.Affinity;
import com.mna.blocks.tileentities.EldrinMatrixTile;
import com.mna.blocks.tileentities.init.TileEntityInit;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class EldrinMatrixBlock extends Block implements EntityBlock {
    private Affinity generatingAffinity = Affinity.UNKNOWN;
    private static final VoxelShape SHAPE = Shapes.or(Block.box(7.5, 5.0, 7.5, 8.5, 12.0, 8.5), Block.box(4.5, 7.5, 4.5, 11.5, 8.5, 11.5));

    public EldrinMatrixBlock(Affinity affinity) {
        super(Properties.of().noCollission().noOcclusion().strength(2.0F));
        this.generatingAffinity = affinity;
    }

    public Affinity getGeneratingAffinity() {
        return this.generatingAffinity;
    }

    public BlockEntity newBlockEntity(BlockPos pPos, BlockState pState) {
        return new EldrinMatrixTile(pPos, pState);
    }

    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return type == TileEntityInit.ELDRIN_MATRIX.get() ? (lvl, pos, state1, be) -> EldrinMatrixTile.Tick(lvl, pos, state1, (EldrinMatrixTile)be) : null;
    }

    public void setPlacedBy(Level pLevel, BlockPos pPos, BlockState pState, LivingEntity pPlacer, ItemStack pStack) {
        if (pPlacer instanceof Player player && pLevel.getBlockEntity(pPos) instanceof EldrinMatrixTile capTile) {
            capTile.setPlacedBy(player);
        }
    }

    public VoxelShape getShape(BlockState pState, BlockGetter pLevel, BlockPos pPos, CollisionContext pContext) {
        return SHAPE;
    }

    public RenderShape getRenderShape(BlockState pState) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    public int getLightEmission(BlockState state, BlockGetter level, BlockPos pos) {
        return 15;
    }
}
