package com.mna.blocks.artifice;

import com.mna.api.tools.BlockUtilities;
import com.mna.blocks.TableShape;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class TableBlock extends Block {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final EnumProperty<TableShape> SHAPE = EnumProperty.create("shape", TableShape.class);
    private static final VoxelShape TABLE_LEG_NE = Block.box(10.0, 0.0, 2.0, 14.0, 13.0, 6.0);
    private static final VoxelShape TABLE_LEG_NW = Block.box(2.0, 0.0, 2.0, 6.0, 13.0, 6.0);
    private static final VoxelShape TABLE_LEG_SE = Block.box(10.0, 0.0, 10.0, 14.0, 13.0, 14.0);
    private static final VoxelShape TABLE_LEG_SW = Block.box(2.0, 0.0, 10.0, 6.0, 13.0, 14.0);
    private static final VoxelShape LEG_BRACE_N = Block.box(6.0, 6.0, 3.0, 10.0, 8.0, 4.0);
    private static final VoxelShape LEG_BRACE_E = Block.box(12.0, 6.0, 6.0, 13.0, 8.0, 10.0);
    private static final VoxelShape LEG_BRACE_W = Block.box(3.0, 6.0, 6.0, 4.0, 8.0, 10.0);
    private static final VoxelShape LEG_BRACE_S = Block.box(6.0, 6.0, 12.0, 10.0, 8.0, 13.0);
    public static final VoxelShape STANDALONE = Shapes.or(
        Block.box(1.0, 13.0, 1.0, 15.0, 16.0, 15.0),
        new VoxelShape[]{TABLE_LEG_NE, TABLE_LEG_NW, TABLE_LEG_SE, TABLE_LEG_SW, LEG_BRACE_N, LEG_BRACE_E, LEG_BRACE_W, LEG_BRACE_S}
    );
    private static final VoxelShape END_N = Shapes.or(
        Block.box(1.0, 13.0, 0.0, 15.0, 16.0, 15.0),
        new VoxelShape[]{
            Block.box(12.0, 6.0, 0.0, 13.0, 8.0, 10.0), Block.box(3.0, 6.0, 0.0, 4.0, 8.0, 10.0), TABLE_LEG_SE, TABLE_LEG_SW, LEG_BRACE_S
        }
    );
    public static final VoxelShape STRAIGHT_N = Shapes.or(
        Block.box(1.0, 13.0, 0.0, 15.0, 16.0, 16.0),
        new VoxelShape[]{Block.box(12.0, 6.0, 0.0, 13.0, 8.0, 16.0), Block.box(3.0, 6.0, 0.0, 4.0, 8.0, 16.0)}
    );
    public static final VoxelShape CORNER_N = Shapes.or(
        Block.box(1.0, 13.0, 0.0, 16.0, 16.0, 15.0),
        new VoxelShape[]{Block.box(3.0, 6.0, 0.0, 4.0, 8.0, 10.0), Block.box(6.0, 6.0, 12.0, 16.0, 8.0, 13.0), TABLE_LEG_SW}
    );
    public static final VoxelShape CORNER_INTERIOR_N = Shapes.or(Block.box(0.0, 13.0, 0.0, 16.0, 16.0, 16.0), TABLE_LEG_NE);
    public static final VoxelShape CORNER_INTERSECTION_N = Shapes.or(
        Block.box(1.0, 13.0, 0.0, 16.0, 16.0, 15.0),
        new VoxelShape[]{TABLE_LEG_SW, Block.box(6.0, 6.0, 12.0, 16.0, 8.0, 13.0), Block.box(3.0, 6.0, 0.0, 4.0, 8.0, 10.0)}
    );
    public static final VoxelShape T_N = Shapes.or(
        Block.box(1.0, 13.0, 0.0, 16.0, 16.0, 16.0), new VoxelShape[]{Block.box(3.0, 6.0, 0.0, 4.0, 8.0, 16.0), TABLE_LEG_SE, TABLE_LEG_NE}
    );
    public static final VoxelShape T_INTERSECTION_N = Shapes.or(
        Block.box(0.0, 13.0, 0.0, 16.0, 16.0, 16.0), new VoxelShape[]{TABLE_LEG_NW, TABLE_LEG_NE}
    );
    public static final VoxelShape EDGE_N = Shapes.or(Block.box(1.0, 13.0, 0.0, 16.0, 16.0, 16.0), Block.box(3.0, 6.0, 0.0, 4.0, 8.0, 16.0));
    public static final VoxelShape EDGE_INTERIOR_RIGHT_N = Shapes.or(EDGE_N, TABLE_LEG_NE);
    public static final VoxelShape EDGE_INTERIOR_LEFT_N = Shapes.or(EDGE_N, TABLE_LEG_SE);
    public static final VoxelShape CENTER = Block.box(0.0, 13.0, 0.0, 16.0, 16.0, 16.0);
    public static final VoxelShape CROSS = Shapes.or(STANDALONE, Block.box(0.0, 13.0, 0.0, 16.0, 16.0, 16.0));
    public static final VoxelShape CROSS_SINGLE_INTERCARDINAL_N = Shapes.or(
        Block.box(0.0, 13.0, 0.0, 16.0, 16.0, 16.0), new VoxelShape[]{TABLE_LEG_NW, TABLE_LEG_SW, TABLE_LEG_SE}
    );
    public static final VoxelShape CROSS_DIAGONAL_INTERCARDINAL_N = Shapes.or(
        Block.box(0.0, 13.0, 0.0, 16.0, 16.0, 16.0), new VoxelShape[]{TABLE_LEG_NE, TABLE_LEG_SW}
    );
    private static final HashMap<TableShape, List<VoxelShape>> VoxelLookup = new HashMap<>();

    public TableBlock(Properties pProperties) {
        super(pProperties);
        this.registerDefaultState((BlockState)((BlockState)this.defaultBlockState().setValue(FACING, Direction.NORTH)).setValue(SHAPE, TableShape.STANDALONE));
    }

    protected void createBlockStateDefinition(Builder<Block, BlockState> pBuilder) {
        super.createBlockStateDefinition(pBuilder);
        pBuilder.add(new Property[]{FACING, SHAPE});
    }

    public BlockState getStateForPlacement(BlockPlaceContext pContext) {
        BlockGetter blockGetter = pContext.getLevel();
        BlockPos myPos = pContext.getClickedPos();
        return this.calculateStateFromSurroundings(this.defaultBlockState(), blockGetter, myPos);
    }

    private BlockState calculateStateFromSurroundings(BlockState input, BlockGetter blockGetter, BlockPos myPos) {
        Direction calculatedFacing = Direction.NORTH;
        TableShape calculatedShape = TableShape.STANDALONE;
        boolean connectEast = this.canConnectTo(blockGetter, myPos, Direction.EAST);
        boolean connectWest = this.canConnectTo(blockGetter, myPos, Direction.WEST);
        boolean connectNorth = this.canConnectTo(blockGetter, myPos, Direction.NORTH);
        boolean connectSouth = this.canConnectTo(blockGetter, myPos, Direction.SOUTH);
        boolean ic_NW = this.checkIntercardinal(blockGetter, myPos, Direction.NORTH, Direction.WEST);
        boolean ic_NE = this.checkIntercardinal(blockGetter, myPos, Direction.NORTH, Direction.EAST);
        boolean ic_SE = this.checkIntercardinal(blockGetter, myPos, Direction.SOUTH, Direction.EAST);
        boolean ic_SW = this.checkIntercardinal(blockGetter, myPos, Direction.SOUTH, Direction.WEST);
        int num_connections = (connectEast ? 1 : 0) + (connectWest ? 1 : 0) + (connectNorth ? 1 : 0) + (connectSouth ? 1 : 0);
        int num_intercardinals = (ic_NW ? 1 : 0) + (ic_NE ? 1 : 0) + (ic_SW ? 1 : 0) + (ic_SE ? 1 : 0);
        switch (num_connections) {
            case 1:
                calculatedShape = TableShape.END;
                if (connectEast) {
                    calculatedFacing = Direction.EAST;
                } else if (connectWest) {
                    calculatedFacing = Direction.WEST;
                } else if (connectNorth) {
                    calculatedFacing = Direction.NORTH;
                } else if (connectSouth) {
                    calculatedFacing = Direction.SOUTH;
                }
                break;
            case 2:
                if (connectEast && connectEast == connectWest) {
                    calculatedShape = TableShape.STRAIGHT;
                    calculatedFacing = Direction.EAST;
                } else if (connectNorth && connectNorth == connectSouth) {
                    calculatedShape = TableShape.STRAIGHT;
                    calculatedFacing = Direction.NORTH;
                } else if (connectNorth && connectEast) {
                    calculatedFacing = Direction.NORTH;
                    calculatedShape = ic_NE ? TableShape.CORNER_INTERSECTION : TableShape.CORNER;
                } else if (connectSouth && connectEast) {
                    calculatedFacing = Direction.EAST;
                    calculatedShape = ic_SE ? TableShape.CORNER_INTERSECTION : TableShape.CORNER;
                } else if (connectSouth && connectWest) {
                    calculatedFacing = Direction.SOUTH;
                    calculatedShape = ic_SW ? TableShape.CORNER_INTERSECTION : TableShape.CORNER;
                } else {
                    calculatedFacing = Direction.WEST;
                    calculatedShape = ic_NW ? TableShape.CORNER_INTERSECTION : TableShape.CORNER;
                }
                break;
            case 3:
                if (connectNorth && connectEast && connectSouth) {
                    if (ic_NE && ic_SE) {
                        calculatedShape = TableShape.EDGE;
                    } else if (ic_NE) {
                        calculatedShape = TableShape.EDGE_INTERIOR_LEFT;
                    } else if (ic_SE) {
                        calculatedShape = TableShape.EDGE_INTERIOR_RIGHT;
                    } else {
                        calculatedShape = TableShape.T;
                    }

                    calculatedFacing = Direction.NORTH;
                } else if (connectWest && connectSouth && connectEast) {
                    if (ic_SE && ic_SW) {
                        calculatedShape = TableShape.EDGE;
                    } else if (ic_SE) {
                        calculatedShape = TableShape.EDGE_INTERIOR_LEFT;
                    } else if (ic_SW) {
                        calculatedShape = TableShape.EDGE_INTERIOR_RIGHT;
                    } else {
                        calculatedShape = TableShape.T;
                    }

                    calculatedFacing = Direction.EAST;
                } else if (connectNorth && connectWest && connectSouth) {
                    if (ic_NW && ic_SW) {
                        calculatedShape = TableShape.EDGE;
                    } else if (ic_SW) {
                        calculatedShape = TableShape.EDGE_INTERIOR_LEFT;
                    } else if (ic_NW) {
                        calculatedShape = TableShape.EDGE_INTERIOR_RIGHT;
                    } else {
                        calculatedShape = TableShape.T;
                    }

                    calculatedFacing = Direction.SOUTH;
                } else {
                    if (ic_NW && ic_NE) {
                        calculatedShape = TableShape.EDGE;
                    } else if (ic_NW) {
                        calculatedShape = TableShape.EDGE_INTERIOR_LEFT;
                    } else if (ic_NE) {
                        calculatedShape = TableShape.EDGE_INTERIOR_RIGHT;
                    } else {
                        calculatedShape = TableShape.T;
                    }

                    calculatedFacing = Direction.WEST;
                }
                break;
            case 4:
                switch (num_intercardinals) {
                    case 1:
                        calculatedShape = TableShape.CROSS_SINGLE_INTERCARDINAL;
                        if (ic_NE) {
                            calculatedFacing = Direction.NORTH;
                        } else if (ic_SE) {
                            calculatedFacing = Direction.EAST;
                        } else if (ic_SW) {
                            calculatedFacing = Direction.SOUTH;
                        } else if (ic_NW) {
                            calculatedFacing = Direction.WEST;
                        }
                        break;
                    case 2:
                        calculatedShape = TableShape.T_INTERSECTION;
                        if (ic_NE && ic_NW) {
                            calculatedFacing = Direction.SOUTH;
                        } else if (ic_SE && ic_SW) {
                            calculatedFacing = Direction.NORTH;
                        } else if (ic_NE && ic_SE) {
                            calculatedFacing = Direction.WEST;
                        } else if (ic_NW && ic_SW) {
                            calculatedFacing = Direction.EAST;
                        }

                        if (ic_NE && ic_SW) {
                            calculatedShape = TableShape.CROSS_DIAGONAL_INTERCARDINAL;
                            calculatedFacing = Direction.EAST;
                        } else if (ic_NW && ic_SE) {
                            calculatedShape = TableShape.CROSS_DIAGONAL_INTERCARDINAL;
                        }
                        break;
                    case 3:
                        calculatedShape = TableShape.CORNER_INTERIOR;
                        if (!ic_NE) {
                            calculatedFacing = Direction.NORTH;
                        } else if (!ic_SE) {
                            calculatedFacing = Direction.EAST;
                        } else if (!ic_SW) {
                            calculatedFacing = Direction.SOUTH;
                        } else if (!ic_NW) {
                            calculatedFacing = Direction.WEST;
                        }
                        break;
                    case 4:
                        calculatedShape = TableShape.CENTER;
                        break;
                    default:
                        calculatedShape = TableShape.CROSS;
                }
        }

        return (BlockState)((BlockState)input.setValue(FACING, calculatedFacing)).setValue(SHAPE, calculatedShape);
    }

    private boolean canConnectTo(BlockGetter blockGetter, BlockPos myPos, Direction dir) {
        BlockState neighborState = blockGetter.getBlockState(myPos.offset(dir.getStepX(), dir.getStepY(), dir.getStepZ()));
        return this.canConnectTo(neighborState, dir);
    }

    private boolean checkIntercardinal(BlockGetter blockGetter, BlockPos myPos, Direction one, Direction two) {
        BlockPos intercardinalCheck = myPos.offset(one.getNormal()).offset(two.getNormal());
        BlockState intercardinalState = blockGetter.getBlockState(intercardinalCheck);
        return intercardinalState.getBlock() instanceof TableBlock;
    }

    private boolean canConnectTo(BlockState neighborState, Direction dir) {
        return neighborState.getBlock() instanceof TableBlock;
    }

    public BlockState updateShape(BlockState pState, Direction pDirection, BlockState pNeighborState, LevelAccessor pLevel, BlockPos pPos, BlockPos pNeighborPos) {
        return this.calculateStateFromSurroundings(pState, pLevel, pPos);
    }

    public VoxelShape getShape(BlockState pState, BlockGetter pLevel, BlockPos pPos, CollisionContext pContext) {
        TableShape tableShape = (TableShape)pState.getValue(SHAPE);
        Direction dir = (Direction)pState.getValue(FACING);
        if (dir != Direction.DOWN && dir != Direction.UP) {
            List<VoxelShape> valuesForShape = VoxelLookup.getOrDefault(tableShape, Arrays.asList(Shapes.block()));
            return valuesForShape.get(dir.get2DDataValue() % valuesForShape.size());
        } else {
            return Shapes.block();
        }
    }

    private static List<VoxelShape> createHorizontalPermutations(VoxelShape northShape) {
        return Arrays.asList(
            BlockUtilities.rotateVoxelShape(Direction.NORTH, Direction.SOUTH, northShape),
            BlockUtilities.rotateVoxelShape(Direction.NORTH, Direction.WEST, northShape),
            northShape,
            BlockUtilities.rotateVoxelShape(Direction.NORTH, Direction.EAST, northShape)
        );
    }

    static {
        VoxelLookup.put(TableShape.STANDALONE, Arrays.asList(STANDALONE));
        VoxelLookup.put(TableShape.END, createHorizontalPermutations(END_N));
        VoxelLookup.put(TableShape.STRAIGHT, createHorizontalPermutations(STRAIGHT_N));
        VoxelLookup.put(TableShape.CORNER, createHorizontalPermutations(CORNER_N));
        VoxelLookup.put(TableShape.CORNER_INTERIOR, createHorizontalPermutations(CORNER_INTERIOR_N));
        VoxelLookup.put(TableShape.CORNER_INTERSECTION, createHorizontalPermutations(CORNER_INTERSECTION_N));
        VoxelLookup.put(TableShape.T, createHorizontalPermutations(T_N));
        VoxelLookup.put(TableShape.T_INTERSECTION, createHorizontalPermutations(T_INTERSECTION_N));
        VoxelLookup.put(TableShape.EDGE, createHorizontalPermutations(EDGE_N));
        VoxelLookup.put(TableShape.EDGE_INTERIOR_LEFT, createHorizontalPermutations(EDGE_INTERIOR_LEFT_N));
        VoxelLookup.put(TableShape.EDGE_INTERIOR_RIGHT, createHorizontalPermutations(EDGE_INTERIOR_RIGHT_N));
        VoxelLookup.put(TableShape.CENTER, Arrays.asList(CENTER));
        VoxelLookup.put(TableShape.CROSS, Arrays.asList(CROSS));
        VoxelLookup.put(TableShape.CROSS_SINGLE_INTERCARDINAL, createHorizontalPermutations(CROSS_SINGLE_INTERCARDINAL_N));
        VoxelLookup.put(TableShape.CROSS_DIAGONAL_INTERCARDINAL, createHorizontalPermutations(CROSS_DIAGONAL_INTERCARDINAL_N));
    }
}
