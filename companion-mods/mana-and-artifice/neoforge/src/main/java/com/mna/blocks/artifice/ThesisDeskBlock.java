package com.mna.blocks.artifice;

import com.mna.api.blocks.WizardLabBlock;
import com.mna.api.blocks.interfaces.ICutoutBlock;
import com.mna.api.tools.BlockUtilities;
import com.mna.api.tools.RLoc;
import com.mna.blocks.BlockInit;
import com.mna.blocks.tileentities.init.TileEntityInit;
import com.mna.blocks.tileentities.wizard_lab.ThesisDeskTile;
import com.mna.gui.containers.block.ContainerThesisDesk;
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
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class ThesisDeskBlock extends WizardLabBlock implements ICutoutBlock, EntityBlock {
    private static final Component CONTAINER_TITLE = Component.translatable(RLoc.create("container.thesis_desk").toString());
    public static final BooleanProperty BOOK = BooleanProperty.create("has_book");
    private static final VoxelShape BOOK_SHAPE = Block.box(1.5, 3.0, 9.5, 14.5, 10.5, 12.0);
    private static final VoxelShape OFFSET_SHAPE_NORTH = Shapes.or(
        Block.box(1.0, 0.0, 1.0, 3.0, 1.0, 3.0),
        new VoxelShape[]{
            Block.box(13.5, 0.0, 1.5, 14.5, 1.0, 2.5),
            Block.box(3.0, 0.0, 3.0, 13.0, 2.0, 8.0),
            Block.box(3.0, 0.0, 8.0, 13.0, 3.0, 13.0),
            Block.box(2.0, 0.0, 13.0, 14.0, 3.0, 15.0),
            Block.box(3.5, 3.0, 13.5, 4.5, 9.0, 14.5),
            Block.box(5.5, 3.0, 13.5, 6.5, 11.0, 14.5),
            Block.box(7.5, 3.0, 13.5, 8.5, 12.0, 14.5),
            Block.box(9.5, 3.0, 13.5, 10.5, 11.0, 14.5),
            Block.box(11.5, 3.0, 13.5, 12.5, 9.0, 14.5),
            Block.box(3.5, 6.0, 13.0, 12.5, 7.0, 14.0)
        }
    );
    private static final VoxelShape OFFSET_SHAPE_EAST = BlockUtilities.rotateVoxelShape(Direction.NORTH, Direction.EAST, OFFSET_SHAPE_NORTH);
    private static final VoxelShape OFFSET_SHAPE_SOUTH = BlockUtilities.rotateVoxelShape(Direction.NORTH, Direction.SOUTH, OFFSET_SHAPE_NORTH);
    private static final VoxelShape OFFSET_SHAPE_WEST = BlockUtilities.rotateVoxelShape(Direction.NORTH, Direction.WEST, OFFSET_SHAPE_NORTH);
    private static final VoxelShape OFFSET_WITH_BOOK_SHAPE_NORTH = Shapes.or(OFFSET_SHAPE_NORTH, BOOK_SHAPE);
    private static final VoxelShape OFFSET_WITH_BOOK_SHAPE_EAST = BlockUtilities.rotateVoxelShape(Direction.NORTH, Direction.EAST, OFFSET_WITH_BOOK_SHAPE_NORTH);
    private static final VoxelShape OFFSET_WITH_BOOK_SHAPE_SOUTH = BlockUtilities.rotateVoxelShape(
        Direction.NORTH, Direction.SOUTH, OFFSET_WITH_BOOK_SHAPE_NORTH
    );
    private static final VoxelShape OFFSET_WITH_BOOK_SHAPE_WEST = BlockUtilities.rotateVoxelShape(Direction.NORTH, Direction.WEST, OFFSET_WITH_BOOK_SHAPE_NORTH);

    public ThesisDeskBlock() {
        super(
            Properties.of().mapColor(MapColor.WOOD).instrument(NoteBlockInstrument.BASS).noOcclusion().isSuffocating(BlockInit.NEVER),
            new BlockPos(0, 1, 0)
        );
        this.registerDefaultState((BlockState)this.defaultBlockState().setValue(BOOK, false));
    }

    @Override
    protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(new Property[]{BOOK});
    }

    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ThesisDeskTile(pos, state);
    }

    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return type == TileEntityInit.THESIS_DESK.get() ? (lvl, pos, state1, be) -> ThesisDeskTile.Tick(lvl, pos, state1, (ThesisDeskTile)be) : null;
    }

    public RenderShape getRenderShape(BlockState p_60550_) {
        return RenderShape.MODEL;
    }

    @Override
    protected MenuProvider getProvider(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult) {
        BlockEntity be = level.getBlockEntity(pos);
        return be != null && be instanceof ThesisDeskTile
            ? new SimpleMenuProvider((id, playerInv, user) -> new ContainerThesisDesk(id, playerInv, (ThesisDeskTile)be), CONTAINER_TITLE)
            : null;
    }

    @Override
    public VoxelShape getOffsetShape(BlockPos delta, BlockState parentState, BlockPos parentPos, BlockGetter pLevel, CollisionContext pContext) {
        switch ((Direction)parentState.getValue(HorizontalDirectionalBlock.FACING)) {
            case EAST:
                return parentState.getValue(BOOK) ? OFFSET_WITH_BOOK_SHAPE_EAST : OFFSET_SHAPE_EAST;
            case NORTH:
                return parentState.getValue(BOOK) ? OFFSET_WITH_BOOK_SHAPE_NORTH : OFFSET_SHAPE_NORTH;
            case SOUTH:
                return parentState.getValue(BOOK) ? OFFSET_WITH_BOOK_SHAPE_SOUTH : OFFSET_SHAPE_SOUTH;
            case WEST:
                return parentState.getValue(BOOK) ? OFFSET_WITH_BOOK_SHAPE_WEST : OFFSET_SHAPE_WEST;
            default:
                return Shapes.block();
        }
    }
}
