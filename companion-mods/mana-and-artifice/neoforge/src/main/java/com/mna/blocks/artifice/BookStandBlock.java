package com.mna.blocks.artifice;

import com.mna.api.ManaAndArtificeMod;
import com.mna.api.blocks.WizardLabBlock;
import com.mna.api.tools.BlockUtilities;
import com.mna.api.tools.MATags;
import com.mna.blocks.BlockInit;
import com.mna.blocks.tileentities.wizard_lab.BookStandTile;
import com.mna.gui.containers.providers.NamedGuideBook;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import com.mna.port.Menus;

public class BookStandBlock extends WizardLabBlock implements EntityBlock {
    public static final BooleanProperty BOOK = BooleanProperty.create("has_book");
    private static final VoxelShape OFFSET_SHAPE_NORTH = Shapes.or(
        Block.box(3.0, 0.0, 3.0, 13.0, 3.0, 13.0),
        new VoxelShape[]{
            Block.box(2.0, 0.0, 13.0, 14.0, 3.0, 15.0),
            Block.box(3.5, 3.0, 13.5, 4.5, 6.0, 14.5),
            Block.box(11.5, 3.0, 13.5, 12.5, 6.0, 14.5),
            Block.box(2.5, 4.0, 13.0, 13.5, 5.0, 14.0)
        }
    );
    private static final VoxelShape OFFSET_SHAPE_EAST = BlockUtilities.rotateVoxelShape(Direction.NORTH, Direction.EAST, OFFSET_SHAPE_NORTH);
    private static final VoxelShape OFFSET_SHAPE_SOUTH = BlockUtilities.rotateVoxelShape(Direction.NORTH, Direction.SOUTH, OFFSET_SHAPE_NORTH);
    private static final VoxelShape OFFSET_SHAPE_WEST = BlockUtilities.rotateVoxelShape(Direction.NORTH, Direction.WEST, OFFSET_SHAPE_NORTH);
    private static final VoxelShape OFFSET_WITH_BOOK_SHAPE_NORTH = Shapes.or(
        Block.box(3.0, 0.0, 3.0, 13.0, 1.0, 5.0),
        new VoxelShape[]{
            Block.box(3.0, 0.0, 5.0, 13.0, 3.0, 13.0),
            Block.box(2.0, 0.0, 13.0, 14.0, 3.0, 15.0),
            Block.box(3.5, 3.0, 13.5, 4.5, 6.0, 14.5),
            Block.box(11.5, 3.0, 13.5, 12.5, 6.0, 14.5),
            Block.box(2.5, 4.0, 13.0, 13.5, 5.0, 14.0),
            Block.box(0.0, 1.0, 4.5, 16.0, 4.5, 11.5)
        }
    );
    private static final VoxelShape OFFSET_WITH_BOOK_SHAPE_EAST = BlockUtilities.rotateVoxelShape(Direction.NORTH, Direction.EAST, OFFSET_WITH_BOOK_SHAPE_NORTH);
    private static final VoxelShape OFFSET_WITH_BOOK_SHAPE_SOUTH = BlockUtilities.rotateVoxelShape(
        Direction.NORTH, Direction.SOUTH, OFFSET_WITH_BOOK_SHAPE_NORTH
    );
    private static final VoxelShape OFFSET_WITH_BOOK_SHAPE_WEST = BlockUtilities.rotateVoxelShape(Direction.NORTH, Direction.WEST, OFFSET_WITH_BOOK_SHAPE_NORTH);

    public BookStandBlock() {
        super(
            Properties.of().mapColor(MapColor.WOOD).instrument(NoteBlockInstrument.BASS).noOcclusion().strength(3.0F).isSuffocating(BlockInit.NEVER),
            new BlockPos(0, 1, 0)
        );
        this.registerDefaultState(
            (BlockState)((BlockState)((BlockState)((BlockState)this.defaultBlockState().setValue(LEFT, false)).setValue(RIGHT, false))
                    .setValue(BlockStateProperties.WATERLOGGED, false))
                .setValue(BOOK, false)
        );
    }

    @Override
    protected MenuProvider getProvider(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult) {
        return null;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult) {
        if (!level.isClientSide()) {
            ItemStack handItem = player.getItemInHand(hand);
            BlockEntity be = level.getBlockEntity(pos);
            if (be != null && be instanceof BookStandTile book_stand) {
                ItemStack bookStack = book_stand.getItem(0);
                if (!(Boolean)state.getValue(BOOK) || bookStack.isEmpty()) {
                    if (MATags.isItemIn(handItem.getItem(), MATags.Items.LECTERN_ALLOWED_ITEMS)) {
                        ItemStack insertStack = handItem.copy();
                        insertStack.setCount(1);
                        book_stand.setItem(0, insertStack);
                        handItem.shrink(1);
                        level.setBlock(pos, (BlockState)state.setValue(BOOK, true), 3);
                    }
                } else if (player.isCrouching()) {
                    if (!player.addItem(bookStack)) {
                        player.spawnAtLocation(bookStack);
                    }

                    level.setBlock(pos, (BlockState)state.setValue(BOOK, false), 3);
                } else if (!ManaAndArtificeMod.checkMagicUnlock((ServerLevel)level, player)) {
                    Menus.openScreen((ServerPlayer)player, new NamedGuideBook());
                }
            }
        }

        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(new Property[]{BOOK});
    }

    public BlockEntity newBlockEntity(BlockPos pPos, BlockState pState) {
        return new BookStandTile(pPos, pState);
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
