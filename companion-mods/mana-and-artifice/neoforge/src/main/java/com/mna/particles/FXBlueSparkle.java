package com.mna.particles;

import com.mna.api.particles.MAParticleType;
import com.mna.particles.base.MAParticleBase;
import com.mna.tools.math.Vector3;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.SpriteSet;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

public class FXBlueSparkle extends MAParticleBase {
    public FXBlueSparkle(ClientLevel world, double x, double y, double z, SpriteSet sprite) {
        super(world, x, y, z, 0.0, 0.0, 0.0);
        this.yd *= 0.2F;
        this.xd = 0.0;
        this.zd = 0.0;
        Vector3 color = Vector3.lerp(new Vector3(0.02745098F, 0.16862746F, 0.60784316F), new Vector3(0.4F, 0.61960787F, 0.9137255F), (float)Math.random());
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
    public static class FXBlueSparkleGravityFactory extends MAParticleBase.FXParticleFactoryBase {
        public FXBlueSparkleGravityFactory(SpriteSet spriteSet) {
            super(spriteSet);
        }

        @Override
        public Particle createParticle(MAParticleType typeIn, ClientLevel worldIn, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed) {
            FXBlueSparkle particle = new FXBlueSparkle(worldIn, x, y, z, this.spriteSet);
            particle.setMoveVelocity(xSpeed, ySpeed, zSpeed, true);
            particle.gravity = 0.003F;
            this.configureParticle(particle, typeIn);
            return particle;
        }
    }

    @OnlyIn(Dist.CLIENT)
    public static class FXBlueSparkleOrbitFactory extends MAParticleBase.FXParticleFactoryBase {
        public FXBlueSparkleOrbitFactory(SpriteSet spriteSet) {
            super(spriteSet);
        }

        @Override
        public Particle createParticle(MAParticleType typeIn, ClientLevel worldIn, double x, double y, double z, double forward, double up, double radius) {
            FXBlueSparkle particle = new FXBlueSparkle(worldIn, x, y, z, this.spriteSet);
            particle.setMoveOrbit(x, y, z, forward, up, radius);
            this.configureParticle(particle, typeIn);
            return particle;
        }
    }

    @OnlyIn(Dist.CLIENT)
    public static class FXBlueSparkleSphereOrbitFactory extends MAParticleBase.FXParticleFactoryBase {
        public FXBlueSparkleSphereOrbitFactory(SpriteSet spriteSet) {
            super(spriteSet);
        }

        @Override
        public Particle createParticle(MAParticleType typeIn, ClientLevel worldIn, double x, double y, double z, double forward, double tilt, double radius) {
            FXBlueSparkle particle = new FXBlueSparkle(worldIn, x, y, z, this.spriteSet);
            particle.setMoveSphereOrbit(x, y, z, forward, tilt, radius);
            this.configureParticle(particle, typeIn);
            return particle;
        }
    }

    @OnlyIn(Dist.CLIENT)
    public static class FXBlueSparkleStationaryFactory extends MAParticleBase.FXParticleFactoryBase {
        public FXBlueSparkleStationaryFactory(SpriteSet spriteSet) {
            super(spriteSet);
        }

        @Override
        public Particle createParticle(MAParticleType typeIn, ClientLevel worldIn, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed) {
            FXBlueSparkle particle = new FXBlueSparkle(worldIn, x, y, z, this.spriteSet);
            particle.setMoveStationary();
            this.configureParticle(particle, typeIn);
            return particle;
        }
    }

    @OnlyIn(Dist.CLIENT)
    public static class FXBlueSparkleVelocityFactory extends MAParticleBase.FXParticleFactoryBase {
        public FXBlueSparkleVelocityFactory(SpriteSet spriteSet) {
            super(spriteSet);
        }

        @Override
        public Particle createParticle(MAParticleType typeIn, ClientLevel worldIn, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed) {
            FXBlueSparkle particle = new FXBlueSparkle(worldIn, x, y, z, this.spriteSet);
            particle.setMoveVelocity(xSpeed, ySpeed, zSpeed, false);
            particle.quadSize = 0.05F;
            particle.lifetime = (int)(10.0 / (Math.random() * 0.8 + 0.2));
            this.configureParticle(particle, typeIn);
            return particle;
        }
    }
}
