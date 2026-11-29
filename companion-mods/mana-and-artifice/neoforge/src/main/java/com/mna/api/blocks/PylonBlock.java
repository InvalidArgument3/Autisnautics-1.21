package com.mna.api.blocks;

import com.mna.api.ManaAndArtificeMod;
import com.mna.api.affinity.Affinity;
import com.mna.api.blocks.tile.pylon.PylonTileBase;
import java.util.HashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.FastColor.ARGB32;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.core.registries.BuiltInRegistries;
import com.mna.port.Menus;

public abstract class PylonBlock extends WaterloggableBlockWithOffset implements EntityBlock {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    protected HashMap<Affinity, Float> powerRequirements;
    protected float radius = 32.0F;
    protected String runeword;
    private static final VoxelShape MAIN_WE = Block.box(4.0, 0.0, 0.0, 12.0, 16.0, 16.0);
    private static final VoxelShape MAIN_NS = Block.box(0.0, 0.0, 4.0, 16.0, 16.0, 12.0);
    private static final VoxelShape OFFSET_1_WE = Block.box(5.0, 0.0, 0.0, 11.0, 16.0, 16.0);
    private static final VoxelShape OFFSET_1_NS = Block.box(0.0, 0.0, 5.0, 16.0, 16.0, 11.0);
    private static final VoxelShape OFFSET_2_WE = Block.box(5.0, 0.0, 2.0, 11.0, 16.0, 14.0);
    private static final VoxelShape OFFSET_2_NS = Block.box(2.0, 0.0, 5.0, 14.0, 16.0, 11.0);

    public PylonBlock(Properties properties, String runeword, BlockPos... offsets) {
        super(properties, false, offsets);
        this.powerRequirements = new HashMap<>();
        this.runeword = runeword;
    }

    public InteractionResult use(BlockState pState, Level pLevel, BlockPos pPos, Player pPlayer, InteractionHand pHand, BlockHitResult pHit) {
        BlockEntity block = pLevel.getBlockEntity(pPos);
        if (block != null && block instanceof PylonTileBase pylonTile) {
            ItemStack stack = pPlayer.getItemInHand(pHand);
            if (!stack.isEmpty()) {
                Item debugOrb = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("mna", "debug_wand"));
                if (stack.getItem() instanceof DyeItem dye) {
                    if (!pLevel.isClientSide()) {
                        int clr = dye.getDyeColor().getTextColor();
                        pylonTile.setColor(new int[]{ARGB32.red(clr), ARGB32.green(clr), ARGB32.blue(clr)});
                    }
                } else if (stack.getItem() == debugOrb && !pLevel.isClientSide()) {
                    pylonTile.setMapMakerMode();
                    pPlayer.sendSystemMessage(
                        Component.literal("Pylon map maker mode enabled.  Eldrin power requirements removed, and ownership information deleted.")
                    );
                }
            }

            if (!pLevel.isClientSide && !ManaAndArtificeMod.checkMagicUnlock((ServerLevel)pLevel, pPlayer)) {
                Menus.openScreen((ServerPlayer)pPlayer, pylonTile, pPos);
            }
        }

        return InteractionResult.sidedSuccess(pLevel.isClientSide);
    }

    public void setPlacedBy(Level world, BlockPos pos, BlockState state, LivingEntity living, ItemStack stack) {
        if (living instanceof Player player) {
            PylonTileBase tile = (PylonTileBase)world.getBlockEntity(pos);
            tile.setOwner(player);
        }
    }

    @Override
    protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(new Property[]{FACING});
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return (BlockState)super.getStateForPlacement(context).setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    public PylonBlock addPowerRequirement(Affinity aff, float amount) {
        this.powerRequirements.put(aff, Math.max(amount, 0.0F));
        return this;
    }

    public PylonBlock setRadius(float radius) {
        this.radius = radius;
        return this;
    }

    public float getRadius() {
        return this.radius;
    }

    public HashMap<Affinity, Float> getPowerConsumption() {
        return this.powerRequirements;
    }

    public VoxelShape getShape(BlockState pState, BlockGetter pLevel, BlockPos pPos, CollisionContext pContext) {
        Direction facing = (Direction)pState.getValue(FACING);
        boolean sideways = facing == Direction.EAST || facing == Direction.WEST;
        return sideways ? MAIN_WE : MAIN_NS;
    }

    @Override
    public VoxelShape getOffsetShape(BlockPos delta, BlockState state, BlockPos parentPos, BlockGetter pLevel, CollisionContext pContext) {
        Direction facing = (Direction)state.getValue(FACING);
        boolean sideways = facing == Direction.EAST || facing == Direction.WEST;
        switch (delta.getY()) {
            case 1:
                return sideways ? OFFSET_1_WE : OFFSET_1_NS;
            case 2:
                return sideways ? OFFSET_2_WE : OFFSET_2_NS;
            default:
                return Shapes.block();
        }
    }
}
