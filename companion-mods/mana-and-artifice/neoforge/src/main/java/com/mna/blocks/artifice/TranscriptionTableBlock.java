package com.mna.blocks.artifice;

import com.mna.api.blocks.WizardLabBlock;
import com.mna.api.tools.BlockUtilities;
import com.mna.api.tools.RLoc;
import com.mna.blocks.BlockInit;
import com.mna.blocks.tileentities.init.TileEntityInit;
import com.mna.blocks.tileentities.wizard_lab.TranscriptionTableTile;
import com.mna.gui.containers.block.ContainerTranscriptionTable;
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

public class TranscriptionTableBlock extends WizardLabBlock implements EntityBlock {
    private static final Component CONTAINER_TITLE = Component.translatable(RLoc.create("container.transcription_table").toString());
    private static final VoxelShape BOOK = Block.box(1.5, 4.0, 10.0, 14.5, 11.0, 14.0);
    private static final VoxelShape OFFSET_SHAPE_NORTH = Shapes.or(
        Block.box(1.0, 0.0, 1.0, 3.0, 1.0, 3.0),
        new VoxelShape[]{
            Block.box(13.0, 0.0, 1.0, 15.0, 1.0, 3.0),
            Block.box(3.0, 0.0, 11.0, 5.0, 1.0, 13.0),
            Block.box(11.0, 0.0, 11.0, 13.0, 1.0, 13.0),
            Block.box(3.5, 1.0, 11.5, 4.5, 3.0, 12.5),
            Block.box(11.5, 1.0, 11.5, 12.5, 3.0, 12.5),
            Block.box(7.0, 0.0, 14.0, 9.0, 1.0, 16.0),
            Block.box(7.5, 1.0, 14.5, 8.5, 6.0, 15.5),
            Block.box(6.0, 5.0, 14.25, 10.0, 7.1, 15.75),
            Block.box(2.0, 3.25, 10.0, 14.0, 4.25, 12.5),
            Block.box(2.0, 2.4, 11.5, 14.0, 3.25, 14.0)
        }
    );
    private static final VoxelShape OFFSET_SHAPE_EAST = BlockUtilities.rotateVoxelShape(Direction.NORTH, Direction.EAST, OFFSET_SHAPE_NORTH);
    private static final VoxelShape OFFSET_SHAPE_SOUTH = BlockUtilities.rotateVoxelShape(Direction.NORTH, Direction.SOUTH, OFFSET_SHAPE_NORTH);
    private static final VoxelShape OFFSET_SHAPE_WEST = BlockUtilities.rotateVoxelShape(Direction.NORTH, Direction.WEST, OFFSET_SHAPE_NORTH);
    private static final VoxelShape OFFSET_SHAPE_NORTH_BOOK = Shapes.or(OFFSET_SHAPE_NORTH, BOOK);
    private static final VoxelShape OFFSET_SHAPE_EAST_BOOK = BlockUtilities.rotateVoxelShape(Direction.NORTH, Direction.EAST, OFFSET_SHAPE_NORTH_BOOK);
    private static final VoxelShape OFFSET_SHAPE_SOUTH_BOOK = BlockUtilities.rotateVoxelShape(Direction.NORTH, Direction.SOUTH, OFFSET_SHAPE_NORTH_BOOK);
    private static final VoxelShape OFFSET_SHAPE_WEST_BOOK = BlockUtilities.rotateVoxelShape(Direction.NORTH, Direction.WEST, OFFSET_SHAPE_NORTH_BOOK);

    public TranscriptionTableBlock() {
        super(
            Properties.of().mapColor(MapColor.WOOD).instrument(NoteBlockInstrument.BASS).noOcclusion().strength(3.0F).isSuffocating(BlockInit.NEVER),
            new BlockPos(0, 1, 0)
        );
    }

    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TranscriptionTableTile(pos, state);
    }

    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return type == TileEntityInit.TRANSCRIPTION_TABLE.get()
            ? (lvl, pos, state1, be) -> TranscriptionTableTile.Tick(lvl, pos, state1, (TranscriptionTableTile)be)
            : null;
    }

    @Override
    protected MenuProvider getProvider(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult) {
        BlockEntity be = level.getBlockEntity(pos);
        return be != null && be instanceof TranscriptionTableTile
            ? new SimpleMenuProvider((id, playerInv, user) -> new ContainerTranscriptionTable(id, playerInv, (TranscriptionTableTile)be), CONTAINER_TITLE)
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
