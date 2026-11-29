package com.mna.blocks.tileentities.renderers;

import com.mna.api.config.ClientConfigValues;
import com.mna.api.particles.MAParticleType;
import com.mna.api.particles.ParticleInit;
import com.mna.blocks.tileentities.MagelightTile;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context;
import net.minecraft.core.BlockPos;
import net.minecraft.util.FastColor.ARGB32;
import net.minecraft.world.level.Level;

public class MageLightRenderer implements BlockEntityRenderer<MagelightTile> {
    public MageLightRenderer(Context context) {
    }

    public void render(
        MagelightTile tileEntityIn, float partialTicks, PoseStack matrixStackIn, MultiBufferSource bufferIn, int combinedLightIn, int combinedOverlayIn
    ) {
        if (!Minecraft.getInstance().isPaused()) {
            this.spawnGlowParticles(tileEntityIn);
        }
    }

    private void spawnGlowParticles(MagelightTile tileEntityIn) {
        Level level = tileEntityIn.getLevel();
        BlockPos worldPosition = tileEntityIn.getBlockPos();
        Random rnd = new Random();
        float offsetScale = 0.25F;
        float offset = rnd.nextFloat();
        offset *= offsetScale;
        float flitChance = ClientConfigValues.FancyMagelights ? 0.25F : 0.05F;
        float centerChance = ClientConfigValues.FancyMagelights ? 0.15F : 0.05F;
        int color = tileEntityIn.getColor();
        int[] colors = null;
        if (color != -1) {
            colors = new int[]{ARGB32.red(color), ARGB32.green(color), ARGB32.blue(color)};
        }

        if (Math.random() < flitChance) {
            MAParticleType particle = new MAParticleType(ParticleInit.ARCANE_MAGELIGHT.get());
            if (color != -1) {
                particle.setColor(colors[0], colors[1], colors[2]);
            }

            level.addParticle(
                particle,
                worldPosition.getX() + 0.5 + (-offset + rnd.nextDouble() * offset * 2.0),
                worldPosition.getY() + 0.5 + (-offset + rnd.nextDouble() * offset * 2.0),
                worldPosition.getZ() + 0.5 + (-offset + rnd.nextDouble() * offset * 2.0),
                0.0,
                0.05F,
                0.0
            );
        }

        if (Math.random() < centerChance) {
            MAParticleType particle = new MAParticleType(ParticleInit.ARCANE_MAGELIGHT.get());
            if (color != -1) {
                particle.setColor(colors[0], colors[1], colors[2]);
            }

            level.addParticle(particle, worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5, 0.0, 0.0, 0.0);
        }
    }
}
