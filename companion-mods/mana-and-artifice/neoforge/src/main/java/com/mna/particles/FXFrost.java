package com.mna.particles;

import com.mna.api.particles.MAParticleType;
import com.mna.particles.base.MAParticleBase;
import com.mna.tools.math.Vector3;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.SpriteSet;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

public class FXFrost extends MAParticleBase {
    public FXFrost(ClientLevel world, double x, double y, double z, SpriteSet sprite) {
        super(world, x, y, z, 0.0, 0.0, 0.0);
        this.yd *= 0.2F;
        this.xd = 0.0;
        this.zd = 0.0;
        Vector3 firstColor = new Vector3(0.40784314F, 0.6431373F, 0.972549F);
        Vector3 secondColor = new Vector3(0.54901963F, 0.5882353F, 0.627451F);
        Vector3 color = Vector3.lerp(firstColor, secondColor, (float)Math.random());
        this.setColor(color.x, color.y, color.z);
        this.roll = (float)(-45.0 + Math.random() * 90.0 / (Math.PI / 180.0));
        this.oRoll = this.roll;
        this.quadSize *= 0.15F;
        this.lifetime = 30;
        this.hasPhysics = false;
        super.sprite = sprite.get((int)(Math.random() * 30.0), this.lifetime);
    }

    public float getQuadSize(float partialTicks) {
        return this.quadSize * (1.0F + (float)this.age / this.lifetime * 3.0F);
    }

    @Override
    public void tick() {
        this.oRoll = this.roll;
        this.roll = (float)(this.roll + Math.random() * Math.PI / 180.0);
        super.tick();
    }

    public Vector3 getPosition() {
        return new Vector3(this.x, this.y, this.z);
    }

    @Override
    protected int getLightColor(float partialTick) {
        return 15728640;
    }

    @OnlyIn(Dist.CLIENT)
    public static class FXFrostFactory extends MAParticleBase.FXParticleFactoryBase {
        public FXFrostFactory(SpriteSet spriteSet) {
            super(spriteSet);
        }

        @Override
        public Particle createParticle(MAParticleType typeIn, ClientLevel worldIn, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed) {
            FXFrost particle = new FXFrost(worldIn, x, y, z, this.spriteSet);
            particle.setMoveVelocity(xSpeed, ySpeed, zSpeed, true);
            particle.setAlpha(0.85F);
            this.configureParticle(particle, typeIn);
            return particle;
        }
    }

    @OnlyIn(Dist.CLIENT)
    public static class FXFrostLerpFactory extends MAParticleBase.FXParticleFactoryBase {
        public FXFrostLerpFactory(SpriteSet spriteSet) {
            super(spriteSet);
        }

        @Override
        public Particle createParticle(MAParticleType typeIn, ClientLevel worldIn, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed) {
            FXFrost particle = new FXFrost(worldIn, x, y, z, this.spriteSet);
            particle.setMoveLerp(x, y, z, xSpeed, ySpeed, zSpeed);
            particle.setAlpha(0.85F);
            this.configureParticle(particle, typeIn);
            return particle;
        }
    }

    @OnlyIn(Dist.CLIENT)
    public static class FXMistFactory extends MAParticleBase.FXParticleFactoryBase {
        public FXMistFactory(SpriteSet spriteSet) {
            super(spriteSet);
        }

        @Override
        public Particle createParticle(MAParticleType typeIn, ClientLevel worldIn, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed) {
            FXFrost particle = new FXFrost(worldIn, x, y, z, this.spriteSet);
            particle.setMoveVelocity(xSpeed, ySpeed, zSpeed, true);
            particle.setAlpha(0.85F);
            particle.quadSize = 0.25F;
            particle.lifetime = 20;
            particle.setColor(0.49019608F, 0.6784314F, 0.5411765F);
            this.configureParticle(particle, typeIn);
            return particle;
        }
    }
}
