package com.mna.particles;

import com.mna.api.particles.MAParticleType;
import com.mna.particles.base.MAParticleBase;
import com.mna.tools.math.Vector3;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.SpriteSet;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

public class FXDust extends MAParticleBase {
    private static final Vector3 firstColor = new Vector3(0.43529412F, 0.26666668F, 0.15686275F);
    private static final Vector3 secondColor = new Vector3(0.32156864F, 0.1882353F, 0.007843138F);

    public FXDust(ClientLevel world, double x, double y, double z, SpriteSet sprite) {
        super(world, x, y, z, 0.0, 0.0, 0.0);
        this.yd = 0.0;
        this.xd = 0.0;
        this.zd = 0.0;
        Vector3 color = Vector3.lerp(firstColor, secondColor, (float)Math.random());
        this.setColor(color.x, color.y, color.z);
        this.roll = (float)(-45.0 + Math.random() * 90.0 / (Math.PI / 180.0));
        this.oRoll = this.roll;
        this.gravity = 0.003F;
        this.setAlpha(0.0F);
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
        return 10485760;
    }

    @OnlyIn(Dist.CLIENT)
    public static class FXDustFactory extends MAParticleBase.FXParticleFactoryBase {
        public FXDustFactory(SpriteSet spriteSet) {
            super(spriteSet);
        }

        @Override
        public Particle createParticle(MAParticleType typeIn, ClientLevel worldIn, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed) {
            FXDust particle = new FXDust(worldIn, x, y, z, this.spriteSet);
            particle.setMoveVelocity(xSpeed, ySpeed, zSpeed, true);
            this.configureParticle(particle, typeIn);
            return particle;
        }
    }

    @OnlyIn(Dist.CLIENT)
    public static class FXDustLerpFactory extends MAParticleBase.FXParticleFactoryBase {
        public FXDustLerpFactory(SpriteSet spriteSet) {
            super(spriteSet);
        }

        @Override
        public Particle createParticle(MAParticleType typeIn, ClientLevel worldIn, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed) {
            FXDust particle = new FXDust(worldIn, x, y, z, this.spriteSet);
            particle.setMoveLerp(x, y, z, xSpeed, ySpeed, zSpeed);
            this.configureParticle(particle, typeIn);
            return particle;
        }
    }
}
