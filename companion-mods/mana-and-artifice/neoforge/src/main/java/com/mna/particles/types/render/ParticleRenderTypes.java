package com.mna.particles.types.render;

import com.mna.api.config.ClientConfigValues;
import com.mojang.blaze3d.platform.GlStateManager.DestFactor;
import com.mojang.blaze3d.platform.GlStateManager.SourceFactor;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureManager;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public class ParticleRenderTypes {
    public static final ParticleRenderType ADDITIVE = new ParticleRenderType() {
        public BufferBuilder begin(Tesselator tesselator, TextureManager textureManager) {
            Minecraft mc = Minecraft.getInstance();
            RenderSystem.depthMask(false);
            mc.gameRenderer.lightTexture().turnOnLightLayer();
            RenderSystem.enableBlend();
            RenderSystem.enableCull();
            RenderSystem.enableDepthTest();
            RenderSystem.blendFunc(SourceFactor.SRC_ALPHA.value, DestFactor.ONE.value);
            RenderSystem.setShaderTexture(0, TextureAtlas.LOCATION_PARTICLES);
            AbstractTexture tex = textureManager.getTexture(TextureAtlas.LOCATION_PARTICLES);
            tex.setBlurMipmap(ClientConfigValues.ParticleBlur, false);
            return tesselator.begin(Mode.QUADS, DefaultVertexFormat.PARTICLE);
        }

        @Override
        public String toString() {
            return "MNA_ADDITIVE";
        }
    };
    public static final ParticleRenderType INVERTED = new ParticleRenderType() {
        public BufferBuilder begin(Tesselator tesselator, TextureManager textureManager) {
            RenderSystem.depthMask(false);
            RenderSystem.enableBlend();
            RenderSystem.blendFuncSeparate(SourceFactor.SRC_ALPHA.value, DestFactor.ONE_MINUS_SRC_ALPHA.value, 1, 0);
            RenderSystem.setShaderTexture(0, TextureAtlas.LOCATION_PARTICLES);
            AbstractTexture tex = textureManager.getTexture(TextureAtlas.LOCATION_PARTICLES);
            tex.setBlurMipmap(ClientConfigValues.ParticleBlur, false);
            return tesselator.begin(Mode.QUADS, DefaultVertexFormat.PARTICLE);
        }

        @Override
        public String toString() {
            return "MNA_INVERTED";
        }
    };
}
