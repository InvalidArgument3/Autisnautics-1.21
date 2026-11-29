package com.mna.blocks.ritual;

import com.mna.api.blocks.WaterloggableBlock;
import com.mna.api.blocks.interfaces.IDontCreateBlockItem;
import com.mna.api.blocks.interfaces.ITranslucentBlock;
import com.mna.api.rituals.IRitualReagent;
import com.mna.api.tools.MATags;
import com.mna.blocks.BlockInit;
import com.mna.blocks.tileentities.ChalkRuneTile;
import com.mna.entities.EntityInit;
import com.mna.entities.rituals.Ritual;
import com.mna.items.ItemInit;
import com.mna.items.filters.ItemFilterGroup;
import com.mna.tools.DidYouKnowHelper;
import com.mna.tools.InventoryUtilities;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class ChalkRuneBlock extends WaterloggableBlock implements ITranslucentBlock, IDontCreateBlockItem, EntityBlock {
    protected static final VoxelShape SHAPE = Block.box(0.0, 0.0, 0.0, 16.0, 0.05, 16.0);
    public static final BooleanProperty ACTIVATED = BooleanProperty.create("activated");
    public static final BooleanProperty METAL = BooleanProperty.create("metal");
    public static final IntegerProperty RUNEINDEX = IntegerProperty.create("rune", 0, 15);
    private int heldItemActivateCount = 0;
    private long lastActivateTime = 0L;

    public ChalkRuneBlock() {
        super(
            Properties.of().mapColor(MapColor.WOOL).strength(0.1F).noCollission().noOcclusion().sound(SoundType.WOOL).isSuffocating(BlockInit.NEVER),
            false
        );
        this.registerDefaultState(
            (BlockState)((BlockState)((BlockState)this.defaultBlockState().setValue(ACTIVATED, false)).setValue(METAL, false))
                .setValue(RUNEINDEX, (int)Math.random() * 15)
        );
    }

    public RenderShape getRenderShape(BlockState blockState) {
        return RenderShape.MODEL;
    }

    @Nullable
    public PathType getBlockPathType(BlockState state, BlockGetter level, BlockPos pos, @Nullable Mob mob) {
        return PathType.OPEN;
    }

    public boolean canBeReplaced(BlockState pState, BlockPlaceContext pUseContext) {
        return pState.getValue(METAL)
                && pUseContext.getItemInHand().getItem() instanceof BlockItem blockItem
                && MATags.isBlockIn(blockItem.getBlock(), MATags.Blocks.SPECTRAL_BLOCKS)
            ? true
            : super.canBeReplaced(pState, pUseContext);
    }

    @Override
    protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(new Property[]{ACTIVATED, RUNEINDEX, METAL});
    }

    public VoxelShape getShape(BlockState state, BlockGetter worldIn, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ChalkRuneTile(pos, state);
    }

    public InteractionResult use(BlockState state, Level worldIn, BlockPos pos, Player player, InteractionHand handIn, BlockHitResult p_225533_6_) {
        ItemStack activeStack = player.getItemInHand(handIn);
        if (ItemFilterGroup.GROUND_RUNE_NON_PLACEABLE.anyMatchesFilter(activeStack)) {
            return InteractionResult.PASS;
        }

        if ((Boolean)state.getValue(ACTIVATED)) {
            List<Ritual> rituals = worldIn.getEntities(EntityInit.RITUAL_ENTITY.get(), new AABB(pos).inflate(16.0), e -> true);
            if (rituals.size() > 0 && rituals.stream().anyMatch(r -> r.getState() != Ritual.RitualState.GUIDING_REAGENT_PLACEMENT)) {
                return InteractionResult.PASS;
            }
        }

        if (worldIn.isClientSide) {
            if (!activeStack.isEmpty() && (Boolean)state.getValue(ACTIVATED)) {
                if (worldIn.getGameTime() - this.lastActivateTime < 200L) {
                    this.heldItemActivateCount++;
                    if (this.heldItemActivateCount >= 4) {
                        DidYouKnowHelper.CheckAndShowDidYouKnow(player, "helptip.mna.ritual_empty_hand");
                    }
                } else {
                    this.heldItemActivateCount = 0;
                }

                this.lastActivateTime = worldIn.getGameTime();
            }

            return InteractionResult.SUCCESS;
        } else {
            BlockEntity tileEntity = worldIn.getBlockEntity(pos);
            if (tileEntity != null && tileEntity instanceof ChalkRuneTile tecr) {
                if (!tecr.isEmpty()) {
                    ItemStack stack = tecr.removeItemNoUpdate(0);
                    if (!player.addItem(stack)) {
                        player.drop(stack, true);
                    }

                    worldIn.sendBlockUpdated(pos, state, state, 2);
                    worldIn.updateNeighbourForOutputSignal(pos, state.getBlock());
                } else {
                    if (activeStack.isEmpty()) {
                        IRitualReagent reagent = this.getReagentFromNearbyRitual(worldIn, pos);
                        if (reagent != null) {
                            if (!player.isCreative()) {
                                activeStack = InventoryUtilities.removeSingleItemFromInventory(reagent.getResourceLocation(), player.getInventory());
                            } else {
                                List<Item> possibilities = MATags.smartLookupItem(reagent.getResourceLocation());
                                if (possibilities != null && possibilities.size() > 0) {
                                    activeStack = new ItemStack(possibilities.get((int)(Math.random() * possibilities.size())));
                                }
                            }
                        }
                    }

                    if (!activeStack.isEmpty() && tecr.isEmpty()) {
                        ItemStack single = activeStack.copy();
                        single.setCount(1);
                        tecr.setItem(0, single);
                        worldIn.sendBlockUpdated(pos, state, state, 2);
                        worldIn.updateNeighbourForOutputSignal(pos, state.getBlock());
                        if (!player.isCreative()) {
                            activeStack.shrink(1);
                        }
                    }
                }
            }

            return InteractionResult.SUCCESS;
        }
    }

    @Nullable
    private IRitualReagent getReagentFromNearbyRitual(Level world, BlockPos pos) {
        AABB bb = new AABB(pos).inflate(5.0);
        List<Ritual> rituals = world.getEntitiesOfClass(Ritual.class, bb);
        return rituals != null && rituals.size() == 1 ? rituals.get(0).getReagentForPosition(pos) : null;
    }

    public PushReaction getPistonPushReaction(BlockState state) {
        return PushReaction.IGNORE;
    }

    public void onRemove(BlockState state, Level worldIn, BlockPos pos, BlockState newState, boolean isMoving) {
        if (state.getBlock() != newState.getBlock()) {
            this.notifyNearbyRitualsOfRuneDestruction(state, worldIn, pos);
            this.dropInventory(worldIn, pos);
        }

        super.onRemove(state, worldIn, pos, newState, isMoving);
    }

    private void dropInventory(Level world, BlockPos pos) {
        if (!world.isClientSide) {
            BlockEntity tileEntity = world.getBlockEntity(pos);
            if (tileEntity != null && tileEntity instanceof ChalkRuneTile && !((ChalkRuneTile)tileEntity).isGhostItem()) {
                Containers.dropContents(world, pos, (Container)tileEntity);
            }
        }
    }

    public int getLightEmission(BlockState state, BlockGetter world, BlockPos pos) {
        return state.getValue(ACTIVATED) ? 6 : 0;
    }

    public void neighborChanged(BlockState state, Level worldIn, BlockPos pos, Block blockIn, BlockPos fromPos, boolean isMoving) {
        if (!worldIn.isClientSide && fromPos.equals(pos.below()) && !worldIn.getBlockState(fromPos).isSolidRender(worldIn, fromPos)) {
            worldIn.destroyBlock(pos, true);
        }
    }

    public boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    public int getAnalogOutputSignal(BlockState blockState, Level worldIn, BlockPos pos) {
        BlockEntity te = worldIn.getBlockEntity(pos);
        return te != null && te instanceof ChalkRuneTile && !((ChalkRuneTile)te).getDisplayedItem().isEmpty() ? 15 : 0;
    }

    public void notifyNearbyRitualsOfRuneDestruction(BlockState blockState, Level world, BlockPos pos) {
        if (!world.isClientSide) {
            for (Ritual ritual : world.getEntities(EntityInit.RITUAL_ENTITY.get(), new AABB(pos).inflate(16.0), e -> true)) {
                ritual.checkForExplosion(false);
            }
        }
    }

    @Override
    public boolean canPlaceLiquid(@javax.annotation.Nullable net.minecraft.world.entity.player.Player player, BlockGetter worldIn, BlockPos pos, BlockState state, Fluid fluidIn) {
        return state.hasProperty(METAL) && state.getValue(METAL) ? super.canPlaceLiquid(player, worldIn, pos, state, fluidIn) : true;
    }

    @Override
    public boolean placeLiquid(LevelAccessor worldIn, BlockPos pos, BlockState state, FluidState fluidStateIn) {
        if (state.hasProperty(METAL) && !(Boolean)state.getValue(METAL)) {
            worldIn.setBlock(pos, fluidStateIn.createLegacyBlock(), 3);
            return false;
        } else {
            return super.placeLiquid(worldIn, pos, state, fluidStateIn);
        }
    }

    public ItemStack getCloneItemStack(BlockState state, HitResult target, BlockGetter level, BlockPos pos, Player player) {
        return state.getValue(ACTIVATED) ? new ItemStack(ItemInit.RUNE_RITUAL_METAL.get()) : new ItemStack(ItemInit.WIZARD_CHALK.get());
    }
}
