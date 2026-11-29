package com.mna.particles;

import com.mna.api.particles.MAParticleType;
import com.mna.particles.base.MAParticleBase;
import com.mna.tools.math.Vector3;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.SpriteSet;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

public class FXSoul extends MAParticleBase {
    public FXSoul(ClientLevel world, double x, double y, double z, SpriteSet sprite) {
        super(world, x, y, z, 0.0, 0.0, 0.0);
        this.yd *= 0.2F;
        this.xd = 0.0;
        this.zd = 0.0;
        Vector3 color = new Vector3(0.29803923F, 0.24705882F, 0.7490196F);
        this.setColor(color.x, color.y, color.z);
        this.quadSize = (float)(this.quadSize * (0.15F + Math.random() * 0.15F));
        this.alpha = 0.0F;
        this.maxAlpha = 1.0F;
        this.lifetime = (int)(20.0 / (Math.random() * 0.8 + 0.2));
        this.hasPhysics = true;
        this.setSpriteFromAge(sprite);
    }

    @Override
    protected int getLightColor(float partialTick) {
        return 15728880;
    }

    @OnlyIn(Dist.CLIENT)
    public static class FXSoulFactory extends MAParticleBase.FXParticleFactoryBase {
        public FXSoulFactory(SpriteSet spriteSet) {
            super(spriteSet);
        }

        @Override
        public Particle createParticle(MAParticleType typeIn, ClientLevel worldIn, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed) {
            FXSoul particle = new FXSoul(worldIn, x, y, z, this.spriteSet);
            particle.setMoveVelocity(xSpeed, ySpeed, zSpeed, true);
            particle.gravity = 0.003F;
            this.configureParticle(particle, typeIn);
            return particle;
        }
    }
}
