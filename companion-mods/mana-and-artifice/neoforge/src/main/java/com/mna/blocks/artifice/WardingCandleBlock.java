package com.mna.blocks.artifice;

import com.mna.api.affinity.Affinity;
import com.mna.api.blocks.ISpellInteractibleBlock;
import com.mna.api.blocks.WaterloggableBlock;
import com.mna.api.config.GeneralConfigValues;
import com.mna.api.particles.MAParticleType;
import com.mna.api.particles.ParticleInit;
import com.mna.api.spells.base.ISpellDefinition;
import com.mna.blocks.BlockInit;
import com.mna.capabilities.worlddata.WorldMagicProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.core.registries.BuiltInRegistries;
import com.mna.port.ItemHelper;
import com.mna.port.capabilities.Opt;

public class WardingCandleBlock extends WaterloggableBlock implements ISpellInteractibleBlock<WardingCandleBlock> {
    public static final BooleanProperty ACTIVE = BooleanProperty.create("active");
    protected static final VoxelShape SHAPE = Block.box(6.0, 0.0, 6.0, 10.0, 16.0, 10.0);

    public WardingCandleBlock() {
        super(Properties.of().mapColor(MapColor.SAND).noOcclusion().strength(1.0F).isSuffocating(BlockInit.NEVER), false);
        this.registerDefaultState((BlockState)this.defaultBlockState().setValue(ACTIVE, false));
    }

    public InteractionResult use(BlockState state, Level worldIn, BlockPos pos, Player player, InteractionHand handIn, BlockHitResult p_225533_6_) {
        if (!worldIn.isClientSide) {
            BlockState newstate = (BlockState)state.setValue(ACTIVE, !(Boolean)state.getValue(ACTIVE));
            if ((Boolean)newstate.getValue(ACTIVE)) {
                if (player.getItemInHand(handIn).getItem() != Items.FLINT_AND_STEEL) {
                    return InteractionResult.FAIL;
                }

                Opt.of(WorldMagicProvider.get(worldIn)).ifPresent(w -> w.addWardingCandleLocation(pos));
                worldIn.playSound(null, pos, SoundEvents.FLINTANDSTEEL_USE, SoundSource.BLOCKS, 1.0F, 1.0F);
            } else {
                Opt.of(WorldMagicProvider.get(worldIn)).ifPresent(w -> w.removeWardingCandleLocation(pos));
                worldIn.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 1.0F, 1.0F);
            }

            worldIn.setBlock(pos, newstate, 1);
            worldIn.sendBlockUpdated(pos, state, newstate, 2);
        }

        return InteractionResult.SUCCESS;
    }

    public void animateTick(BlockState stateIn, Level worldIn, BlockPos pos, RandomSource rand) {
        if ((Boolean)stateIn.getValue(ACTIVE)) {
            for (int i = 0; i < 2; i++) {
                worldIn.addParticle(
                    new MAParticleType(ParticleInit.FLAME.get()).setScale(0.02F).setMaxAge((int)(20.0 + Math.random() * 20.0)).setColor(30, 172, 255),
                    pos.getX() + 0.5F,
                    pos.getY() + 0.93 + Math.random() * 0.05,
                    pos.getZ() + 0.5F,
                    0.0,
                    0.005,
                    0.0
                );
            }
        }
    }

    @Override
    protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(new Property[]{ACTIVE});
    }

    public VoxelShape getShape(BlockState state, BlockGetter worldIn, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    public int getLightEmission(BlockState state, BlockGetter world, BlockPos pos) {
        return state.getValue(ACTIVE) ? 15 : 5;
    }

    public void onRemove(BlockState pState, Level pLevel, BlockPos pPos, BlockState pNewState, boolean pMovedByPiston) {
        if (!pLevel.isClientSide && (!pNewState.is(BlockInit.WARDING_CANDLE.get()) || !(Boolean)pNewState.getValue(ACTIVE))) {
            Opt.of(WorldMagicProvider.get(pLevel)).ifPresent(w -> w.removeWardingCandleLocation(pPos));
        }

        super.onRemove(pState, pLevel, pPos, pNewState, pMovedByPiston);
    }

    public void playerDestroy(Level worldIn, Player player, BlockPos pos, BlockState state, BlockEntity te, ItemStack stack) {
        if (!worldIn.isClientSide) {
            Opt.of(WorldMagicProvider.get(worldIn)).ifPresent(w -> w.removeWardingCandleLocation(pos));
        }

        super.playerDestroy(worldIn, player, pos, state, te, stack);
    }

    public void wasExploded(Level worldIn, BlockPos pos, Explosion explosionIn) {
        if (!worldIn.isClientSide) {
            Opt.of(WorldMagicProvider.get(worldIn)).ifPresent(w -> w.removeWardingCandleLocation(pos));
        }
    }

    @Override
    public BlockState playerWillDestroy(Level worldIn, BlockPos pos, BlockState state, Player player) {
        if (!worldIn.isClientSide) {
            Opt.of(WorldMagicProvider.get(worldIn)).ifPresent(w -> w.removeWardingCandleLocation(pos));
        }

        return super.playerWillDestroy(worldIn, pos, state, player);
    }

    @Override
    public boolean onHitBySpell(Level world, BlockPos pos, ISpellDefinition spell) {
        if (!world.isClientSide && spell.getAffinity().containsKey(Affinity.FIRE)) {
            BlockState existing = world.getBlockState(pos);
            if (existing.hasProperty(ACTIVE) && !(Boolean)existing.getValue(ACTIVE)) {
                BlockState newState = (BlockState)existing.setValue(ACTIVE, true);
                Opt.of(WorldMagicProvider.get(world)).ifPresent(w -> w.addWardingCandleLocation(pos));
                world.setBlock(pos, newState, 1);
                world.sendBlockUpdated(pos, existing, newState, 2);
                return true;
            }
        }

        return false;
    }

    public static boolean shouldEntityBeBlocked(EntityType<?> entityType) {
        ResourceLocation key = BuiltInRegistries.ENTITY_TYPE.getKey(entityType);
        String regName = key.toString();
        String modName = key.getNamespace() + ":*";
        if (GeneralConfigValues.WardingCandleBlacklist.contains("*.*")) {
            return true;
        } else if (GeneralConfigValues.WardingCandleBlacklist.contains(regName) || GeneralConfigValues.WardingCandleBlacklist.contains(modName)) {
            return true;
        } else {
            return !GeneralConfigValues.WardingCandleWhitelist.contains(regName) && !GeneralConfigValues.WardingCandleWhitelist.contains(modName)
                ? false
                : false;
        }
    }

    public boolean propagatesSkylightDown(BlockState p_49928_, BlockGetter p_49929_, BlockPos p_49930_) {
        return true;
    }
}
