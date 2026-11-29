package com.mna.blocks.artifice;

import com.mna.api.blocks.interfaces.IDontCreateBlockItem;
import com.mna.blocks.tileentities.FluidJugTile;
import com.mna.items.ItemInit;
import java.util.Arrays;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import com.mna.port.capabilities.Opt;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import com.mna.port.Nbt;
import com.mna.port.ItemHelper;

public class FluidJugBlock extends HorizontalDirectionalBlock implements EntityBlock, IDontCreateBlockItem, SimpleWaterloggedBlock {
    public static final ResourceLocation JUG = ResourceLocation.parse("jug");

    @Override
    protected com.mojang.serialization.MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return simpleCodec(p -> new FluidJugBlock(this.is_infinite, this.infinite_fluid_type));
    }
    private static final VoxelShape SHAPE = Block.box(5.0, 0.0, 5.0, 11.0, 16.0, 11.0);
    private final boolean is_infinite;
    private final ResourceLocation infinite_fluid_type;

    public FluidJugBlock(boolean is_infinite, ResourceLocation fluidType) {
        super(Properties.of().mapColor(MapColor.CLAY).noOcclusion().strength(2.0F));
        this.registerDefaultState((BlockState)this.defaultBlockState().setValue(BlockStateProperties.WATERLOGGED, false));
        this.is_infinite = is_infinite;
        this.infinite_fluid_type = fluidType;
    }

    public FluidJugBlock() {
        this(false, null);
    }

    public final boolean is_infinite() {
        return this.is_infinite;
    }

    @Nullable
    public final ResourceLocation getFluidType() {
        return this.infinite_fluid_type;
    }

    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FluidJugTile(pos, state);
    }

    protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(new Property[]{FACING});
        builder.add(new Property[]{BlockStateProperties.WATERLOGGED});
    }

    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        BlockState base = (BlockState)this.defaultBlockState().setValue(FACING, ctx.getHorizontalDirection());
        BlockPos blockpos = ctx.getClickedPos();
        BlockState blockstate = ctx.getLevel().getBlockState(blockpos);
        if (blockstate.is(this)) {
            return (BlockState)blockstate.setValue(BlockStateProperties.WATERLOGGED, false);
        }

        FluidState fluidstate = ctx.getLevel().getFluidState(blockpos);
        return (BlockState)base.setValue(BlockStateProperties.WATERLOGGED, fluidstate.getType() == Fluids.WATER);
    }

    public FluidState getFluidState(BlockState state) {
        return state.getValue(BlockStateProperties.WATERLOGGED) ? Fluids.WATER.getSource(false) : Fluids.EMPTY.defaultFluidState();
    }

    public boolean placeLiquid(LevelAccessor worldIn, BlockPos pos, BlockState state, FluidState fluidStateIn) {
        return SimpleWaterloggedBlock.super.placeLiquid(worldIn, pos, state, fluidStateIn);
    }

    public boolean canPlaceLiquid(@javax.annotation.Nullable net.minecraft.world.entity.player.Player player, BlockGetter worldIn, BlockPos pos, BlockState state, Fluid fluidIn) {
        return SimpleWaterloggedBlock.super.canPlaceLiquid(player, worldIn, pos, state, fluidIn);
    }

    public BlockState updateShape(BlockState stateIn, Direction facing, BlockState facingState, LevelAccessor worldIn, BlockPos currentPos, BlockPos facingPos) {
        if ((Boolean)stateIn.getValue(BlockStateProperties.WATERLOGGED)) {
            worldIn.scheduleTick(currentPos, Fluids.WATER, Fluids.WATER.getTickDelay(worldIn));
        }

        return stateIn;
    }

    public boolean isPathfindable(BlockState state, BlockGetter worldIn, BlockPos pos, PathComputationType type) {
        switch (type) {
            case LAND:
                return false;
            case WATER:
                return worldIn.getFluidState(pos).is(FluidTags.WATER);
            case AIR:
                return false;
            default:
                return false;
        }
    }

    public InteractionResult use(BlockState state, Level world, BlockPos position, Player player, InteractionHand hand, BlockHitResult hitResult) {
        ItemStack heldItem = player.getItemInHand(hand);
        if (heldItem.isEmpty()) {
            return InteractionResult.FAIL;
        }

        java.util.Optional<IFluidHandler> handler = FluidUtil.getFluidHandler(world, position, Direction.DOWN);
        if (handler.isPresent()) {
            if (heldItem.getItem() == Items.GLASS_BOTTLE) {
                FluidStack blockFluidStack = handler.get().getFluidInTank(0);
                int amt = blockFluidStack.getAmount();
                if (amt >= 100) {
                    BlockEntity be = world.getBlockEntity(position);
                    if (be != null && be instanceof FluidJugTile fluidTile) {
                        fluidTile.drain(100, FluidAction.EXECUTE);
                        player.setItemInHand(hand, ItemUtils.createFilledResult(heldItem, player, PotionContents.createItemStack(Items.POTION, Potions.WATER)));
                        player.swing(hand);
                        return InteractionResult.sidedSuccess(world.isClientSide);
                    }
                }
            } else if (FluidUtil.interactWithFluidHandler(player, hand, handler.get())) {
                return InteractionResult.sidedSuccess(world.isClientSide);
            }
        }

        return InteractionResult.FAIL;
    }

    public VoxelShape getShape(BlockState p_60555_, BlockGetter p_60556_, BlockPos p_60557_, CollisionContext p_60558_) {
        return SHAPE;
    }

    public boolean propagatesSkylightDown(BlockState p_49928_, BlockGetter p_49929_, BlockPos p_49930_) {
        return true;
    }

    public void setPlacedBy(Level world, BlockPos pos, BlockState state, LivingEntity living, ItemStack stack) {
        if (!this.is_infinite && Nbt.hasTag(stack)) {
            FluidStack flStack = ItemInit.FLUID_JUG.get().getFluidTagData(stack);
            if (!flStack.isEmpty()) {
                BlockEntity be = world.getBlockEntity(pos);
                if (be != null && be instanceof FluidJugTile fluidTile) {
                    fluidTile.fill(flStack, FluidAction.EXECUTE);
                }
            }
        }
    }

    public List<ItemStack> getDrops(BlockState state, net.minecraft.world.level.storage.loot.LootParams.Builder builder) {
        if (!this.is_infinite) {
            BlockEntity blockentity = (BlockEntity)builder.getOptionalParameter(LootContextParams.BLOCK_ENTITY);
            if (blockentity instanceof FluidJugTile jug) {
                FluidStack jugFluid = jug.getFluidInTank(0);
                if (!jugFluid.isEmpty()) {
                    ItemStack jugStack = new ItemStack(ItemInit.FLUID_JUG.get());
                    FluidUtil.getFluidHandler(jugStack).ifPresent(f -> f.fill(jugFluid, FluidAction.EXECUTE));
                    return Arrays.asList(jugStack);
                }
            }
        }

        return super.getDrops(state, builder);
    }
}
