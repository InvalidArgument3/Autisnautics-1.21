package com.mna.blocks.artifice;

import com.mna.api.blocks.WizardLabBlock;
import com.mna.api.tools.BlockUtilities;
import com.mna.api.tools.RLoc;
import com.mna.blocks.BlockInit;
import com.mna.blocks.tileentities.init.TileEntityInit;
import com.mna.blocks.tileentities.wizard_lab.SpellSpecializationTile;
import com.mna.gui.containers.block.ContainerSpellSpecialization;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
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

public class SpellSpecializationBlock extends WizardLabBlock implements EntityBlock {
    private static final Component CONTAINER_TITLE = Component.translatable(RLoc.create("container.spell_specialization").toString());
    private static final VoxelShape OFFSET_SHAPE_NORTH = Shapes.or(
        Block.box(1.0, 0.0, 1.0, 3.0, 1.0, 3.0),
        new VoxelShape[]{
            Block.box(1.0, 2.0, 1.0, 3.0, 8.0, 3.0),
            Block.box(13.0, 0.0, 1.0, 15.0, 1.0, 3.0),
            Block.box(13.0, 2.0, 1.0, 15.0, 8.0, 3.0),
            Block.box(4.5, 0.0, 3.5, 11.5, 1.0, 10.5),
            Block.box(7.0, 0.0, 13.0, 9.0, 1.0, 15.0),
            Block.box(7.0, 2.5, 12.5, 9.0, 11.5, 14.5),
            Block.box(1.0, 0.0, 11.0, 5.0, 2.0, 15.0),
            Block.box(11.0, 0.0, 11.0, 15.0, 2.0, 15.0),
            Block.box(2.0, 2.0, 12.0, 4.0, 12.0, 14.0),
            Block.box(12.0, 2.0, 12.0, 14.0, 12.0, 14.0),
            Block.box(0.5, 5.0, 11.0, 5.5, 7.0, 14.5),
            Block.box(0.5, 9.0, 11.0, 5.5, 11.0, 14.5),
            Block.box(10.5, 5.0, 11.0, 15.5, 7.0, 14.5),
            Block.box(10.5, 9.0, 11.0, 15.5, 11.0, 14.5),
            Block.box(2.0, 12.0, 12.0, 6.0, 14.0, 14.0),
            Block.box(10.0, 12.0, 12.0, 14.0, 14.0, 14.0),
            Block.box(2.0, 13.0, 12.0, 14.0, 16.0, 14.0)
        }
    );
    private static final VoxelShape OFFSET_SHAPE_EAST = BlockUtilities.rotateVoxelShape(Direction.NORTH, Direction.EAST, OFFSET_SHAPE_NORTH);
    private static final VoxelShape OFFSET_SHAPE_SOUTH = BlockUtilities.rotateVoxelShape(Direction.NORTH, Direction.SOUTH, OFFSET_SHAPE_NORTH);
    private static final VoxelShape OFFSET_SHAPE_WEST = BlockUtilities.rotateVoxelShape(Direction.NORTH, Direction.WEST, OFFSET_SHAPE_NORTH);

    public SpellSpecializationBlock() {
        super(
            Properties.of().mapColor(MapColor.WOOD).instrument(NoteBlockInstrument.BASS).noOcclusion().isSuffocating(BlockInit.NEVER),
            new BlockPos(0, 1, 0)
        );
    }

    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SpellSpecializationTile(pos, state);
    }

    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return type == TileEntityInit.SPELL_SPECIALIZAITON.get()
            ? (lvl, pos, state1, be) -> SpellSpecializationTile.Tick(lvl, pos, state1, (SpellSpecializationTile)be)
            : null;
    }

    @Override
    protected MenuProvider getProvider(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult) {
        BlockEntity be = level.getBlockEntity(pos);
        return be != null && be instanceof SpellSpecializationTile
            ? new SimpleMenuProvider((id, playerInv, user) -> new ContainerSpellSpecialization(id, playerInv, (SpellSpecializationTile)be), CONTAINER_TITLE)
            : null;
    }

    @Override
    public VoxelShape getOffsetShape(BlockPos delta, BlockState parentState, BlockPos parentPos, BlockGetter pLevel, CollisionContext pContext) {
        switch ((Direction)parentState.getValue(HorizontalDirectionalBlock.FACING)) {
            case EAST:
                return OFFSET_SHAPE_EAST;
            case NORTH:
                return OFFSET_SHAPE_NORTH;
            case SOUTH:
                return OFFSET_SHAPE_SOUTH;
            case WEST:
                return OFFSET_SHAPE_WEST;
            default:
                return Shapes.block();
        }
    }
}
