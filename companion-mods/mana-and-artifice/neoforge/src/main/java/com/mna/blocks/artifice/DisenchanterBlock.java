package com.mna.blocks.artifice;

import com.mna.api.blocks.WizardLabBlock;
import com.mna.api.blocks.interfaces.ICutoutBlock;
import com.mna.api.tools.RLoc;
import com.mna.blocks.BlockInit;
import com.mna.blocks.tileentities.init.TileEntityInit;
import com.mna.blocks.tileentities.wizard_lab.DisenchanterTile;
import com.mna.gui.containers.block.ContainerDisenchanter;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class DisenchanterBlock extends WizardLabBlock implements ICutoutBlock, EntityBlock {
    private static final Component CONTAINER_TITLE = Component.translatable(RLoc.create("container.disenchanter").toString());
    private static final VoxelShape OFFSET_SHAPE = Shapes.or(
        Block.box(1.0, 0.0, 1.0, 4.0, 10.0, 4.0),
        new VoxelShape[]{
            Block.box(1.0, 0.0, 12.0, 4.0, 10.0, 15.0),
            Block.box(12.0, 0.0, 12.0, 15.0, 10.0, 15.0),
            Block.box(12.0, 0.0, 1.0, 15.0, 10.0, 4.0),
            Block.box(3.0, 0.0, 3.0, 13.0, 1.0, 13.0),
            Block.box(3.0, 6.0, 3.0, 13.0, 7.0, 13.0),
            Block.box(5.0, 14.0, 5.0, 11.0, 15.0, 11.0),
            Block.box(1.0, 10.0, 1.0, 5.0, 12.0, 5.0),
            Block.box(3.0, 12.0, 3.0, 6.0, 14.0, 6.0),
            Block.box(1.0, 10.0, 11.0, 5.0, 12.0, 15.0),
            Block.box(3.0, 12.0, 10.0, 6.0, 14.0, 13.0),
            Block.box(11.0, 10.0, 1.0, 15.0, 12.0, 5.0),
            Block.box(10.0, 12.0, 3.0, 13.0, 14.0, 6.0),
            Block.box(11.0, 10.0, 11.0, 15.0, 12.0, 15.0),
            Block.box(10.0, 12.0, 10.0, 13.0, 14.0, 13.0),
            Block.box(6.5, 11.0, 6.5, 9.5, 16.0, 9.5)
        }
    );

    public DisenchanterBlock() {
        super(
            Properties.of().mapColor(MapColor.WOOD).instrument(NoteBlockInstrument.BASS).strength(3.0F).noOcclusion().isSuffocating(BlockInit.NEVER),
            new BlockPos(0, 1, 0)
        );
    }

    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new DisenchanterTile(pos, state);
    }

    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return type == TileEntityInit.DISENCHANTER.get() ? (lvl, pos, state1, be) -> DisenchanterTile.Tick(lvl, pos, state1, (DisenchanterTile)be) : null;
    }

    @Override
    protected MenuProvider getProvider(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult) {
        BlockEntity be = level.getBlockEntity(pos);
        return be != null && be instanceof DisenchanterTile
            ? new SimpleMenuProvider((id, playerInv, user) -> new ContainerDisenchanter(id, playerInv, (DisenchanterTile)be), CONTAINER_TITLE)
            : null;
    }

    @Override
    public VoxelShape getOffsetShape(BlockPos delta, BlockState parentState, BlockPos parentPos, BlockGetter pLevel, CollisionContext pContext) {
        return OFFSET_SHAPE;
    }
}
