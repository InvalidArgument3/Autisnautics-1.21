package com.mna.blocks.artifice;

import com.mna.api.blocks.WizardLabBlock;
import com.mna.api.sound.SFX;
import com.mna.blocks.BlockInit;
import com.mna.blocks.tileentities.wizard_lab.FumeBellowsTile;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class FumeBellowsBlock extends WizardLabBlock implements EntityBlock {
    private static final VoxelShape OFFSET_SHAPE = Block.box(4.0, 0.0, 4.0, 12.0, 9.0, 12.0);
    public static final BooleanProperty FUME_RIGHT = BooleanProperty.create("fume_right");
    public static final BooleanProperty FUME_LEFT = BooleanProperty.create("fume_left");

    public FumeBellowsBlock() {
        super(
            Properties.of().mapColor(MapColor.WOOD).instrument(NoteBlockInstrument.BASS).noOcclusion().strength(3.0F).isSuffocating(BlockInit.NEVER),
            new BlockPos(0, 1, 0)
        );
    }

    @Override
    protected MenuProvider getProvider(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult) {
        return null;
    }

    @Override
    public VoxelShape getOffsetShape(BlockPos delta, BlockState parentState, BlockPos parentPos, BlockGetter pLevel, CollisionContext pContext) {
        return OFFSET_SHAPE;
    }

    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    public BlockEntity newBlockEntity(BlockPos pPos, BlockState pState) {
        return new FumeBellowsTile(pPos, pState);
    }

    @Override
    protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(new Property[]{FUME_RIGHT, FUME_LEFT});
    }

    @Override
    protected boolean shouldPlayAmbient(BlockState state, Level world, BlockPos pos, RandomSource rnd) {
        return false;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SFX.Block.FUME_BELLOWS;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction blockFacingDirection = context.getHorizontalDirection().getOpposite();
        BlockGetter blockgetter = context.getLevel();
        BlockPos blockpos = context.getClickedPos();
        Direction leftDir = blockFacingDirection.getCounterClockWise();
        Direction rightDir = blockFacingDirection.getClockWise();
        BlockState leftNeighborState = blockgetter.getBlockState(blockpos.offset(leftDir.getStepX(), leftDir.getStepY(), leftDir.getStepZ()));
        BlockState rightNeighborState = blockgetter.getBlockState(blockpos.offset(rightDir.getStepX(), rightDir.getStepY(), rightDir.getStepZ()));
        BlockState baseState = super.getStateForPlacement(context);
        return (BlockState)((BlockState)baseState.setValue(FUME_LEFT, leftNeighborState.getBlock() instanceof EldrinFumeBlock))
            .setValue(FUME_RIGHT, rightNeighborState.getBlock() instanceof EldrinFumeBlock);
    }

    @Override
    public BlockState updateShape(BlockState myState, Direction direction, BlockState otherState, LevelAccessor accessor, BlockPos myPos, BlockPos otherPos) {
        myState = super.updateShape(myState, direction, otherState, accessor, myPos, otherPos);
        BooleanProperty prop = this.directionToLeftRightProperty(myState, direction);
        return prop != null ? (BlockState)myState.setValue(prop, otherState.getBlock() instanceof EldrinFumeBlock) : myState;
    }

    @Nullable
    private BooleanProperty directionToLeftRightProperty(BlockState myState, Direction direction) {
        Direction myDir = (Direction)myState.getValue(HorizontalDirectionalBlock.FACING);
        Direction myLeft = myDir.getCounterClockWise();
        Direction myRight = myDir.getClockWise();
        if (direction == myLeft) {
            return FUME_LEFT;
        } else {
            return direction == myRight ? FUME_RIGHT : null;
        }
    }
}
