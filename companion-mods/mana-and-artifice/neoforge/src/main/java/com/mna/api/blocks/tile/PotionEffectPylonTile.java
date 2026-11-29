package com.mna.api.blocks.tile;

import com.mna.api.ManaAndArtificeMod;
import com.mna.api.blocks.PotionPylonBlock;
import com.mna.api.blocks.tile.pylon.PylonTileBase;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor.ARGB32;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.registries.BuiltInRegistries;
import com.mna.port.Effects;

public class PotionEffectPylonTile extends PylonTileBase {
    private ResourceLocation cachedIcon;

    public PotionEffectPylonTile(BlockEntityType<?> pType, BlockPos pPos, BlockState pBlockState) {
        super(pType, pPos, pBlockState);
    }

    public PotionEffectPylonTile(BlockPos pPos, BlockState pBlockState) {
        super(ManaAndArtificeMod.getTileHelper().getPotionPylonTileType(), pPos, pBlockState);
    }

    protected PotionPylonBlock getBlock() {
        return (PotionPylonBlock)this.getBlockState().getBlock();
    }

    protected net.minecraft.core.Holder<MobEffect> getMobEffect() {
        return this.getBlock().getEffect();
    }

    @Override
    public ResourceLocation getIcon() {
        if (this.cachedIcon == null) {
            ResourceLocation effectKey = BuiltInRegistries.MOB_EFFECT.getKey(this.getMobEffect().value());
            if (effectKey != null) {
                this.cachedIcon = ResourceLocation.fromNamespaceAndPath(effectKey.getNamespace(), "textures/mob_effect/" + effectKey.getPath() + ".png");
            } else {
                this.cachedIcon = ResourceLocation.parse("mna:empty");
            }
        }

        return this.cachedIcon;
    }

    @Override
    public int[] getColor() {
        int clrPacked = this.getMobEffect().value().getColor();
        return clrPacked != 0 ? new int[]{ARGB32.red(clrPacked), ARGB32.green(clrPacked), ARGB32.blue(clrPacked)} : super.getColor();
    }

    protected int getAmplifier() {
        return this.getBlock().getAmplifier();
    }

    protected int getDuration() {
        return this.getBlock().getDuration();
    }

    protected int getReapplicationThreshold() {
        return this.getBlock().getReapplicationThreshold();
    }

    protected boolean applyAsAmbient() {
        return true;
    }

    protected boolean effectVisible() {
        return true;
    }

    public static void Tick(Level level, BlockPos pos, BlockState state, PotionEffectPylonTile tile) {
        if (tile.getMobEffect() != null) {
            if (tile.tick() && tile.powerUpTicks == 60 && level.getGameTime() % 20L == 0L) {
                tile.forAllPlayers(
                    false,
                    p -> {
                        MobEffectInstance existing = p.getEffect(tile.getMobEffect());
                        if (existing == null || existing.endsWithin(tile.getReapplicationThreshold())) {
                            p.addEffect(
                                new MobEffectInstance(
                                    tile.getMobEffect(), tile.getDuration(), tile.getAmplifier(), tile.applyAsAmbient(), false, tile.effectVisible()
                                )
                            );
                        }
                    }
                );
            }
        }
    }
}
