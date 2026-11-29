package com.mna.blocks.artifice;

import com.mna.api.blocks.WaterloggableBlockWithOffset;
import com.mna.api.entities.construct.ConstructSlot;
import com.mna.api.entities.construct.ItemConstructPart;
import com.mna.api.tools.BlockUtilities;
import com.mna.blocks.BlockInit;
import com.mna.blocks.tileentities.ConstructWorkbenchTile;
import com.mna.blocks.tileentities.init.TileEntityInit;
import com.mna.items.ItemInit;
import com.mna.items.constructs.BellOfBidding;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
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
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.util.FakePlayer;

public class ConstructWorkbenchBlock extends WaterloggableBlockWithOffset implements EntityBlock {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final BooleanProperty HAS_PART = BooleanProperty.create("has_construct_part");
    private final BlockPos[] offsetsWE = new BlockPos[]{
        new BlockPos(0, 0, -1),
        new BlockPos(0, 0, 1),
        new BlockPos(0, 1, 0),
        new BlockPos(0, 1, -1),
        new BlockPos(0, 1, 1),
        new BlockPos(0, 2, 0),
        new BlockPos(0, 2, -1),
        new BlockPos(0, 2, 1)
    };
    private final BlockPos[] offsetsNS = new BlockPos[]{
        new BlockPos(-1, 0, 0),
        new BlockPos(1, 0, 0),
        new BlockPos(0, 1, 0),
        new BlockPos(-1, 1, 0),
        new BlockPos(1, 1, 0),
        new BlockPos(0, 2, 0),
        new BlockPos(-1, 2, 0),
        new BlockPos(1, 2, 0)
    };
    private static final VoxelShape TOP_RIGHT_CORNER = Shapes.or(
        Block.box(0.0, 0.0, 5.0, 7.0, 9.0, 11.0),
        new VoxelShape[]{Block.box(7.0, 4.0, 5.0, 12.0, 16.0, 11.0), Block.box(7.0, 9.0, 5.0, 16.0, 16.0, 11.0)}
    );
    private static final VoxelShape TOP_LEFT_CORNER = Shapes.or(
        Block.box(0.0, 8.0, 5.0, 7.0, 16.0, 11.0),
        new VoxelShape[]{Block.box(4.0, 4.0, 5.0, 9.0, 16.0, 11.0), Block.box(7.0, 0.0, 5.0, 16.0, 9.0, 11.0)}
    );
    private static final VoxelShape MIDDLE_LEFT = Shapes.or(
        Block.box(8.0, 0.0, 3.0, 14.0, 2.0, 13.0), Block.box(8.0, 0.0, 5.0, 14.0, 16.0, 11.0)
    );
    private static final VoxelShape MIDDLE_RIGHT = Shapes.or(
        Block.box(2.0, 0.0, 3.0, 8.0, 2.0, 13.0), Block.box(2.0, 0.0, 5.0, 8.0, 16.0, 11.0)
    );
    private static final VoxelShape BOTTOM_LEFT = Block.box(7.0, 0.0, 0.0, 15.0, 16.0, 16.0);
    private static final VoxelShape BOTTOM_RIGHT = Block.box(1.0, 0.0, 0.0, 9.0, 16.0, 16.0);
    private static final VoxelShape TOP_CENTER = Block.box(0.0, 9.5, 5.0, 16.0, 16.0, 11.0);
    private static final VoxelShape CENTER_THIN_NORTH = Block.box(0.0, 0.0, 5.0, 16.0, 16.0, 11.0);
    private static final VoxelShape[] CENTERS = new VoxelShape[]{
        BlockUtilities.rotateVoxelShape(Direction.NORTH, Direction.SOUTH, CENTER_THIN_NORTH),
        BlockUtilities.rotateVoxelShape(Direction.NORTH, Direction.WEST, CENTER_THIN_NORTH),
        CENTER_THIN_NORTH,
        BlockUtilities.rotateVoxelShape(Direction.NORTH, Direction.EAST, CENTER_THIN_NORTH)
    };
    private static final VoxelShape[] TOP_RIGHT_CORNERS = new VoxelShape[]{
        BlockUtilities.rotateVoxelShape(Direction.NORTH, Direction.SOUTH, TOP_RIGHT_CORNER),
        BlockUtilities.rotateVoxelShape(Direction.NORTH, Direction.WEST, TOP_RIGHT_CORNER),
        TOP_RIGHT_CORNER,
        BlockUtilities.rotateVoxelShape(Direction.NORTH, Direction.EAST, TOP_RIGHT_CORNER)
    };
    private static final VoxelShape[] TOP_LEFT_CORNERS = new VoxelShape[]{
        BlockUtilities.rotateVoxelShape(Direction.NORTH, Direction.SOUTH, TOP_LEFT_CORNER),
        BlockUtilities.rotateVoxelShape(Direction.NORTH, Direction.WEST, TOP_LEFT_CORNER),
        TOP_LEFT_CORNER,
        BlockUtilities.rotateVoxelShape(Direction.NORTH, Direction.EAST, TOP_LEFT_CORNER)
    };
    private static final VoxelShape[] MIDDLE_LEFTS = new VoxelShape[]{
        BlockUtilities.rotateVoxelShape(Direction.NORTH, Direction.SOUTH, MIDDLE_LEFT),
        BlockUtilities.rotateVoxelShape(Direction.NORTH, Direction.WEST, MIDDLE_LEFT),
        MIDDLE_LEFT,
        BlockUtilities.rotateVoxelShape(Direction.NORTH, Direction.EAST, MIDDLE_LEFT)
    };
    private static final VoxelShape[] MIDDLE_RIGHTS = new VoxelShape[]{
        BlockUtilities.rotateVoxelShape(Direction.NORTH, Direction.SOUTH, MIDDLE_RIGHT),
        BlockUtilities.rotateVoxelShape(Direction.NORTH, Direction.WEST, MIDDLE_RIGHT),
        MIDDLE_RIGHT,
        BlockUtilities.rotateVoxelShape(Direction.NORTH, Direction.EAST, MIDDLE_RIGHT)
    };
    private static final VoxelShape[] BOTTOM_LEFTS = new VoxelShape[]{
        BlockUtilities.rotateVoxelShape(Direction.NORTH, Direction.SOUTH, BOTTOM_LEFT),
        BlockUtilities.rotateVoxelShape(Direction.NORTH, Direction.WEST, BOTTOM_LEFT),
        BOTTOM_LEFT,
        BlockUtilities.rotateVoxelShape(Direction.NORTH, Direction.EAST, BOTTOM_LEFT)
    };
    private static final VoxelShape[] BOTTOM_RIGHTS = new VoxelShape[]{
        BlockUtilities.rotateVoxelShape(Direction.NORTH, Direction.SOUTH, BOTTOM_RIGHT),
        BlockUtilities.rotateVoxelShape(Direction.NORTH, Direction.WEST, BOTTOM_RIGHT),
        BOTTOM_RIGHT,
        BlockUtilities.rotateVoxelShape(Direction.NORTH, Direction.EAST, BOTTOM_RIGHT)
    };
    private static final VoxelShape[] TOP_CENTERS = new VoxelShape[]{
        BlockUtilities.rotateVoxelShape(Direction.NORTH, Direction.SOUTH, TOP_CENTER),
        BlockUtilities.rotateVoxelShape(Direction.NORTH, Direction.WEST, TOP_CENTER),
        TOP_CENTER,
        BlockUtilities.rotateVoxelShape(Direction.NORTH, Direction.EAST, TOP_CENTER)
    };
    private static final VoxelShape[] MIDDLE_LEFTS_FULL = new VoxelShape[]{
        BlockUtilities.rotateVoxelShape(Direction.NORTH, Direction.SOUTH, Shapes.or(CENTER_THIN_NORTH, MIDDLE_LEFT)),
        BlockUtilities.rotateVoxelShape(Direction.NORTH, Direction.WEST, Shapes.or(CENTER_THIN_NORTH, MIDDLE_LEFT)),
        Shapes.or(CENTER_THIN_NORTH, MIDDLE_LEFT),
        BlockUtilities.rotateVoxelShape(Direction.NORTH, Direction.EAST, Shapes.or(CENTER_THIN_NORTH, MIDDLE_LEFT))
    };
    private static final VoxelShape[] MIDDLE_RIGHTS_FULL = new VoxelShape[]{
        BlockUtilities.rotateVoxelShape(Direction.NORTH, Direction.SOUTH, Shapes.or(CENTER_THIN_NORTH, MIDDLE_RIGHT)),
        BlockUtilities.rotateVoxelShape(Direction.NORTH, Direction.WEST, Shapes.or(CENTER_THIN_NORTH, MIDDLE_RIGHT)),
        Shapes.or(CENTER_THIN_NORTH, MIDDLE_RIGHT),
        BlockUtilities.rotateVoxelShape(Direction.NORTH, Direction.EAST, Shapes.or(CENTER_THIN_NORTH, MIDDLE_RIGHT))
    };
    private static final VoxelShape[] BOTTOM_LEFTS_FULL = new VoxelShape[]{
        BlockUtilities.rotateVoxelShape(Direction.NORTH, Direction.SOUTH, Shapes.or(CENTER_THIN_NORTH, BOTTOM_LEFT)),
        BlockUtilities.rotateVoxelShape(Direction.NORTH, Direction.WEST, Shapes.or(CENTER_THIN_NORTH, BOTTOM_LEFT)),
        Shapes.or(CENTER_THIN_NORTH, BOTTOM_LEFT),
        BlockUtilities.rotateVoxelShape(Direction.NORTH, Direction.EAST, Shapes.or(CENTER_THIN_NORTH, BOTTOM_LEFT))
    };
    private static final VoxelShape[] BOTTOM_RIGHTS_FULL = new VoxelShape[]{
        BlockUtilities.rotateVoxelShape(Direction.NORTH, Direction.SOUTH, Shapes.or(CENTER_THIN_NORTH, BOTTOM_RIGHT)),
        BlockUtilities.rotateVoxelShape(Direction.NORTH, Direction.WEST, Shapes.or(CENTER_THIN_NORTH, BOTTOM_RIGHT)),
        Shapes.or(CENTER_THIN_NORTH, BOTTOM_RIGHT),
        BlockUtilities.rotateVoxelShape(Direction.NORTH, Direction.EAST, Shapes.or(CENTER_THIN_NORTH, BOTTOM_RIGHT))
    };
    private static final VoxelShape[] TOP_CENTERS_FULL = new VoxelShape[]{
        BlockUtilities.rotateVoxelShape(Direction.NORTH, Direction.SOUTH, Shapes.or(CENTER_THIN_NORTH, TOP_CENTER)),
        BlockUtilities.rotateVoxelShape(Direction.NORTH, Direction.WEST, Shapes.or(CENTER_THIN_NORTH, TOP_CENTER)),
        Shapes.or(CENTER_THIN_NORTH, TOP_CENTER),
        BlockUtilities.rotateVoxelShape(Direction.NORTH, Direction.EAST, Shapes.or(CENTER_THIN_NORTH, TOP_CENTER))
    };

    public ConstructWorkbenchBlock() {
        super(
            Properties.of()
                .mapColor(MapColor.STONE)
                .instrument(NoteBlockInstrument.BASEDRUM)
                .noOcclusion()
                .isSuffocating(BlockInit.NEVER)
                .strength(3.0F)
                .lightLevel(b -> 15),
            false
        );
        this.registerDefaultState((BlockState)((BlockState)this.defaultBlockState().setValue(FACING, Direction.NORTH)).setValue(HAS_PART, false));
    }

    @Override
    protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(new Property[]{FACING});
        builder.add(new Property[]{HAS_PART});
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = (BlockState)this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
        BlockPos pos = context.getClickedPos();

        for (BlockPos offset : this.getOffsets(state)) {
            BlockPos offsetPos = pos.offset(offset);
            if (!context.getLevel().isEmptyBlock(offsetPos)) {
                FluidState flState = context.getLevel().getFluidState(offsetPos);
                if (flState == null || flState.isEmpty() || flState.getType() != Fluids.WATER && flState.getType() != Fluids.FLOWING_WATER) {
                    return null;
                }
            }
        }

        return state;
    }

    public RenderShape getRenderShape(BlockState blockState) {
        return RenderShape.MODEL;
    }

    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ConstructWorkbenchTile(pos, state);
    }

    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return type == TileEntityInit.CONSTRUCT_WORKBENCH.get()
            ? (lvl, pos, state1, be) -> ConstructWorkbenchTile.Tick(lvl, pos, state1, (ConstructWorkbenchTile)be)
            : null;
    }

    public InteractionResult use(BlockState state, Level worldIn, BlockPos pos, Player player, InteractionHand handIn, BlockHitResult hit) {
        if (worldIn.isClientSide) {
            return InteractionResult.sidedSuccess(worldIn.isClientSide);
        }

        if (player instanceof FakePlayer) {
            return InteractionResult.FAIL;
        }

        ItemStack activeStack = player.getItemInHand(handIn);
        ConstructWorkbenchTile te = (ConstructWorkbenchTile)worldIn.getBlockEntity(pos);
        if (te == null) {
            return InteractionResult.FAIL;
        }

        if (activeStack.isEmpty()) {
            if (te.startCrafting(player)) {
                return InteractionResult.SUCCESS;
            }
        } else if (activeStack.getItem() == ItemInit.ANIMUS_DUST.get() && te.summonConstructImmediately(player)) {
            if (!player.isCreative()) {
                activeStack.shrink(1);
            }

            return InteractionResult.SUCCESS;
        }

        if (!(activeStack.getItem() instanceof ItemConstructPart)) {
            ItemStack pop = te.popPart();
            if (!pop.isEmpty() && !player.addItem(pop)) {
                player.spawnAtLocation(pop);
            }

            return InteractionResult.SUCCESS;
        } else {
            ItemStack result = te.placePart(activeStack);
            if (result.equals(activeStack)) {
                return InteractionResult.PASS;
            }

            if (!player.isCreative()) {
                activeStack.shrink(1);
            }

            if (!result.isEmpty() && !player.addItem(result)) {
                player.spawnAtLocation(result);
            }

            return InteractionResult.SUCCESS;
        }
    }

    @Override
    public void onRemove(BlockState state, Level worldIn, BlockPos pos, BlockState newState, boolean isMoving) {
        if (state.getBlock() != newState.getBlock()) {
            this.dropInventory(worldIn, pos, null);
        }

        super.onRemove(state, worldIn, pos, newState, isMoving);
    }

    private void dropInventory(Level world, BlockPos pos, @Nullable BlockEntity te) {
        if (!world.isClientSide) {
            ConstructWorkbenchTile wb = (ConstructWorkbenchTile)(te != null ? te : world.getBlockEntity(pos));
            if (wb != null) {
                for (ConstructSlot slot : ConstructSlot.values()) {
                    wb.getConstruct().getPart(slot).ifPresent(p -> {
                        ItemEntity ie = new ItemEntity(world, pos.getX(), pos.getY(), pos.getZ(), new ItemStack(p));
                        ie.setDefaultPickUpDelay();
                        world.addFreshEntity(ie);
                    });
                }
            }
        }
    }

    @Override
    protected BlockPos[] getOffsets(BlockState state) {
        Direction dir = (Direction)state.getValue(FACING);
        return dir != Direction.EAST && dir != Direction.WEST ? this.offsetsNS : this.offsetsWE;
    }

    public VoxelShape getShape(BlockState pState, BlockGetter pLevel, BlockPos pPos, CollisionContext pContext) {
        boolean full = (Boolean)pState.getValue(HAS_PART);
        Direction dir = (Direction)pState.getValue(FACING);
        if (pContext instanceof EntityCollisionContext ecc
            && ecc.getEntity() instanceof Player player
            && (
                player.getMainHandItem().getItem() instanceof ItemConstructPart
                    || player.getOffhandItem().getItem() instanceof ItemConstructPart
                    || player.getMainHandItem().getItem() instanceof BellOfBidding
                    || player.getOffhandItem().getItem() instanceof BellOfBidding
            )) {
            full = true;
        }

        return full ? CENTERS[dir.get2DDataValue() % CENTERS.length] : Shapes.empty();
    }

    @Override
    public VoxelShape getOffsetShape(BlockPos delta, BlockState state, BlockPos parentPos, BlockGetter pLevel, CollisionContext pContext) {
        boolean full = (Boolean)state.getValue(HAS_PART);
        Direction dir = (Direction)state.getValue(FACING);
        VoxelShape[] lookup = full ? CENTERS : new VoxelShape[]{Shapes.empty()};
        if (pContext instanceof EntityCollisionContext ecc
            && ecc.getEntity() instanceof Player player
            && (
                player.getMainHandItem().getItem() instanceof ItemConstructPart
                    || player.getOffhandItem().getItem() instanceof ItemConstructPart
                    || player.getMainHandItem().getItem() instanceof BellOfBidding
                    || player.getOffhandItem().getItem() instanceof BellOfBidding
            )) {
            full = true;
        }

        int deltaH = delta.getX() + delta.getZ();
        if (dir == Direction.SOUTH || dir == Direction.WEST) {
            deltaH *= -1;
        }

        label69:
        switch (deltaH) {
            case -1:
                switch (delta.getY()) {
                    case 0:
                        lookup = full ? BOTTOM_RIGHTS_FULL : BOTTOM_RIGHTS;
                        break label69;
                    case 1:
                        lookup = full ? MIDDLE_RIGHTS_FULL : MIDDLE_RIGHTS;
                        break label69;
                    case 2:
                        lookup = TOP_RIGHT_CORNERS;
                    default:
                        break label69;
                }
            case 0:
                switch (delta.getY()) {
                    case 1:
                        if (full) {
                            lookup = CENTERS;
                        }
                        break label69;
                    case 2:
                        lookup = full ? TOP_CENTERS_FULL : TOP_CENTERS;
                    default:
                        break label69;
                }
            case 1:
                switch (delta.getY()) {
                    case 0:
                        lookup = full ? BOTTOM_LEFTS_FULL : BOTTOM_LEFTS;
                        break;
                    case 1:
                        lookup = full ? MIDDLE_LEFTS_FULL : MIDDLE_LEFTS;
                        break;
                    case 2:
                        lookup = TOP_LEFT_CORNERS;
                }
        }

        int idx = dir.get2DDataValue();
        if (idx >= lookup.length) {
            idx = 0;
        }

        return lookup[idx];
    }

    public void entityInside(BlockState pState, Level pLevel, BlockPos pPos, Entity pEntity) {
        if (pLevel.isClientSide() && pEntity.getDeltaMovement().length() > 0.1 && pLevel.getBlockEntity(pPos) instanceof ConstructWorkbenchTile tile) {
            tile.swing();
        }
    }
}
