package com.mna.blocks.decoration;

import com.mna.api.blocks.interfaces.IDontCreateBlockItem;
import com.mna.api.particles.MAParticleType;
import com.mna.api.particles.ParticleInit;
import com.mna.blocks.BlockInit;
import com.mna.items.ItemInit;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class ClayMugBlock extends HorizontalDirectionalBlock implements IDontCreateBlockItem {
    public static final BooleanProperty HAS_LIQUID = BooleanProperty.create("has_liquid");
    private static final VoxelShape BASE = Block.box(4.5, 0.0, 4.5, 11.5, 5.0, 11.5);

    public ClayMugBlock() {
        super(Properties.of().mapColor(MapColor.TERRACOTTA_BROWN).noOcclusion().isSuffocating(BlockInit.NEVER));
    }

    @Override
    protected com.mojang.serialization.MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return simpleCodec(p -> new ClayMugBlock());
    }

    protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
        builder.add(new Property[]{FACING});
        builder.add(new Property[]{HAS_LIQUID});
    }

    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource rand) {
        if ((Boolean)state.getValue(HAS_LIQUID)) {
            Vec3 pPos = Vec3.atCenterOf(pos);
            level.addParticle(
                new MAParticleType(ParticleInit.DUST.get()).setGravity(0.0F).setColor(24, 24, 24).setMaxAge(40).setScale(0.05F),
                pPos.x - 0.1F + Math.random() * 0.2,
                pPos.y - 0.2F,
                pPos.z - 0.1F + Math.random() * 0.2,
                0.0,
                0.005,
                0.0
            );
        }
    }

    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return (BlockState)((BlockState)this.defaultBlockState().setValue(FACING, ctx.getHorizontalDirection()))
            .setValue(HAS_LIQUID, ctx.getItemInHand().getItem() == ItemInit.MANA_TEA.get());
    }

    public boolean propagatesSkylightDown(BlockState p_49928_, BlockGetter p_49929_, BlockPos p_49930_) {
        return true;
    }

    public VoxelShape getShape(BlockState p_60555_, BlockGetter p_60556_, BlockPos p_60557_, CollisionContext p_60558_) {
        return BASE;
    }

    public InteractionResult use(BlockState state, Level world, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult) {
        if (world.isClientSide) {
            return InteractionResult.CONSUME;
        }

        ItemStack stack = ItemStack.EMPTY;
        if ((Boolean)state.getValue(HAS_LIQUID)) {
            stack = new ItemStack(ItemInit.MANA_TEA.get());
        } else {
            stack = new ItemStack(ItemInit.CLAY_MUG.get());
        }

        if (player.addItem(stack)) {
            world.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
        }

        return InteractionResult.SUCCESS;
    }
}
