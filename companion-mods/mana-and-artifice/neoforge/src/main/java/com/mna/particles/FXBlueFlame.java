package com.mna.particles;

import com.mna.api.particles.MAParticleType;
import com.mna.particles.base.MAParticleBase;
import com.mna.tools.math.Vector3;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import javax.annotation.Nonnull;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureManager;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

public class FXBlueFlame extends MAParticleBase {
    private static final ParticleRenderType NORMAL_RENDER = new ParticleRenderType() {
        public BufferBuilder begin(Tesselator tesselator, TextureManager textureManager) {
            return FXBlueFlame.beginRenderCommon(tesselator, textureManager);
        }

        @Override
        public String toString() {
            return "mna:blue_flame";
        }
    };

    public FXBlueFlame(ClientLevel world, double x, double y, double z, SpriteSet sprite) {
        super(world, x, y, z, 0.0, 0.0, 0.0);
        this.yd *= 0.2F;
        this.xd = 0.0;
        this.zd = 0.0;
        this.setColor(1.0F, 0.0F, 1.0F);
        this.quadSize *= 0.45F;
        this.lifetime = 20;
        this.hasPhysics = false;
        this.setSpriteFromAge(sprite);
    }

    private void setMoveVelocity(double x, double y, double z) {
        this.xd = x;
        this.yd = y;
        this.zd = z;
    }

    public float getQuadSize(float partialTicks) {
        return this.quadSize * (this.lifetime - this.age + 1) / this.lifetime;
    }

    public Vector3 getPosition() {
        return new Vector3(this.x, this.y, this.z);
    }

    @Override
    protected int getLightColor(float partialTick) {
        return 15728640;
    }

    @Nonnull
    @Override
    public ParticleRenderType getRenderType() {
        return NORMAL_RENDER;
    }

    protected static BufferBuilder beginRenderCommon(Tesselator tesselator, TextureManager textureManager) {
        RenderSystem.depthMask(false);
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(770, 1);
        RenderSystem.setShaderTexture(0, TextureAtlas.LOCATION_PARTICLES);
        AbstractTexture tex = textureManager.getTexture(TextureAtlas.LOCATION_PARTICLES);
        tex.setBlurMipmap(true, false);
        return tesselator.begin(Mode.QUADS, DefaultVertexFormat.PARTICLE);
    }

    protected static void endRenderCommon() {
        Minecraft.getInstance().getTextureManager().getTexture(TextureAtlas.LOCATION_PARTICLES).restoreLastBlurMipmap();
        RenderSystem.disableBlend();
        RenderSystem.depthMask(true);
    }

    @OnlyIn(Dist.CLIENT)
    public static class FXBlueFlameRandomFactory extends MAParticleBase.FXParticleFactoryBase {
        public FXBlueFlameRandomFactory(SpriteSet spriteSet) {
            super(spriteSet);
        }

        @Override
        public Particle createParticle(MAParticleType typeIn, ClientLevel worldIn, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed) {
            FXBlueFlame particle = new FXBlueFlame(worldIn, x, y, z, this.spriteSet);
            particle.setMoveVelocity(xSpeed, ySpeed, zSpeed);
            particle.setAlpha(0.85F);
            particle.setColor(1.0F, 1.0F, 1.0F);
            this.configureParticle(particle, typeIn);
            return particle;
        }
    }
}
