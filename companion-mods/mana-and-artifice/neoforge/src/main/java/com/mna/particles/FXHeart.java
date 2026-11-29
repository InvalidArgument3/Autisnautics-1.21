package com.mna.particles;

import com.mna.api.particles.MAParticleType;
import com.mna.particles.base.MAParticleBase;
import com.mna.tools.math.Vector3;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.SpriteSet;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

public class FXHeart extends MAParticleBase {
    public FXHeart(ClientLevel world, double x, double y, double z, SpriteSet sprite) {
        super(world, x, y, z, 0.0, 0.0, 0.0);
        this.yd *= 0.2F;
        this.xd = 0.0;
        this.zd = 0.0;
        this.quadSize *= 0.35F;
        this.lifetime = 30;
        this.hasPhysics = false;
        super.sprite = sprite.get((int)(Math.random() * 30.0), this.lifetime);
    }

    public float getQuadSize(float partialTicks) {
        return this.quadSize * (1.0F + (float)this.age / this.lifetime * 3.0F);
    }

    public Vector3 getPosition() {
        return new Vector3(this.x, this.y, this.z);
    }

    @OnlyIn(Dist.CLIENT)
    public static class FXHeartFactory extends MAParticleBase.FXParticleFactoryBase {
        public FXHeartFactory(SpriteSet spriteSet) {
            super(spriteSet);
        }

        @Override
        public Particle createParticle(MAParticleType typeIn, ClientLevel worldIn, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed) {
            FXHeart particle = new FXHeart(worldIn, x, y, z, this.spriteSet);
            particle.setMoveVelocity(xSpeed, ySpeed, zSpeed, true);
            this.configureParticle(particle, typeIn);
            return particle;
        }
    }
}
