package com.mna.particles;

import com.mna.api.particles.MAParticleType;
import com.mna.particles.base.MAParticleBase;
import com.mna.tools.math.Vector3;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public class FXArcane extends MAParticleBase {
    private boolean stretchRender = false;
    private boolean shrink = false;

    public FXArcane(ClientLevel world, double x, double y, double z, SpriteSet sprite) {
        super(world, x, y, z, 0.0, 0.0, 0.0);
        this.yd *= 0.2F;
        this.xd = 0.0;
        this.zd = 0.0;
        this.colorTransitions.add(new Vector3(234.0, 95.0, 64.0));
        this.colorTransitions.add(new Vector3(203.0, 8.0, 112.0));
        this.colorTransitions.add(new Vector3(151.0, 25.0, 151.0));
        this.colorTransitions.add(new Vector3(77.0, 133.0, 207.0));
        this.setColor(this.colorTransitions.get(0).x / 255.0F, this.colorTransitions.get(0).y / 255.0F, this.colorTransitions.get(0).z / 255.0F);
        this.roll = (float)(-45.0 + Math.random() * 90.0 / (Math.PI / 180.0));
        this.oRoll = this.roll;
        this.quadSize *= 0.15F;
        this.setAlpha(0.0F);
        this.lifetime = 30 + (int)Math.ceil(Math.random() * 10.0);
        this.hasPhysics = false;
        super.sprite = sprite.get((int)(Math.random() * 30.0), this.lifetime);
    }

    private void setStretchRender() {
        this.stretchRender = true;
    }

    public float getQuadSize(float partialTicks) {
        return !this.shrink ? this.quadSize * (1.0F + (float)this.age / this.lifetime * 3.0F) : this.quadSize - (float)this.age / this.lifetime;
    }

    @Override
    public void tick() {
        this.xo = this.x;
        this.yo = this.y;
        this.zo = this.z;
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

    public void render(VertexConsumer buffer, Camera renderInfo, float partialTicks) {
        if (this.stretchRender) {
            this.renderStretched(buffer, renderInfo, partialTicks);
        } else {
            super.render(buffer, renderInfo, partialTicks);
        }
    }

    protected void renderStretched(VertexConsumer buffer, Camera renderInfo, float partialTicks) {
        Vec3 vector3d = renderInfo.getPosition();
        float f = (float)(Mth.lerp(partialTicks, this.xo, this.x) - vector3d.x());
        float f1 = (float)(Mth.lerp(partialTicks, this.yo, this.y) - vector3d.y());
        float f2 = (float)(Mth.lerp(partialTicks, this.zo, this.z) - vector3d.z());
        Quaternionf quaternion;
        if (this.roll == 0.0F) {
            quaternion = renderInfo.rotation();
        } else {
            quaternion = new Quaternionf(renderInfo.rotation());
            float f3 = Mth.lerp(partialTicks, this.oRoll, this.roll);
            quaternion.mul(Axis.ZP.rotation(f3));
        }

        Vector3f vector3f1 = new Vector3f(-1.0F, -1.0F, 0.0F);
        vector3f1.rotate(quaternion);
        Vector3f[] avector3f = new Vector3f[]{
            new Vector3f(-1.0F, -2.0F, 0.0F), new Vector3f(-1.0F, 2.0F, 0.0F), new Vector3f(1.0F, 2.0F, 0.0F), new Vector3f(1.0F, -2.0F, 0.0F)
        };
        float f4 = this.getQuadSize(partialTicks);

        for (int i = 0; i < 4; i++) {
            Vector3f vector3f = avector3f[i];
            vector3f.rotate(quaternion);
            vector3f.mul(f4);
            vector3f.add(f, f1, f2);
        }

        float f7 = this.getU0();
        float f8 = this.getU1();
        float f5 = this.getV0();
        float f6 = this.getV1();
        int j = this.getLightColor(partialTicks);
        buffer.addVertex(avector3f[0].x(), avector3f[0].y(), avector3f[0].z())
            .setUv(f8, f6)
            .setColor(this.rCol, this.gCol, this.bCol, this.alpha)
            .setLight(j)
            ;
        buffer.addVertex(avector3f[1].x(), avector3f[1].y(), avector3f[1].z())
            .setUv(f8, f5)
            .setColor(this.rCol, this.gCol, this.bCol, this.alpha)
            .setLight(j)
            ;
        buffer.addVertex(avector3f[2].x(), avector3f[2].y(), avector3f[2].z())
            .setUv(f7, f5)
            .setColor(this.rCol, this.gCol, this.bCol, this.alpha)
            .setLight(j)
            ;
        buffer.addVertex(avector3f[3].x(), avector3f[3].y(), avector3f[3].z())
            .setUv(f7, f6)
            .setColor(this.rCol, this.gCol, this.bCol, this.alpha)
            .setLight(j)
            ;
    }

    @OnlyIn(Dist.CLIENT)
    public static class FXArcaneFactory extends MAParticleBase.FXParticleFactoryBase {
        public FXArcaneFactory(SpriteSet spriteSet) {
            super(spriteSet);
        }

        @Override
        public Particle createParticle(MAParticleType typeIn, ClientLevel worldIn, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed) {
            FXArcane particle = new FXArcane(worldIn, x, y, z, this.spriteSet);
            particle.setMoveVelocity(xSpeed, ySpeed, zSpeed, true);
            this.configureParticle(particle, typeIn);
            return particle;
        }
    }

    @OnlyIn(Dist.CLIENT)
    public static class FXArcaneMagelight extends MAParticleBase.FXParticleFactoryBase {
        public FXArcaneMagelight(SpriteSet spriteSet) {
            super(spriteSet);
        }

        @Override
        public Particle createParticle(MAParticleType typeIn, ClientLevel worldIn, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed) {
            FXArcane particle = new FXArcane(worldIn, x, y, z, this.spriteSet);
            particle.setMoveVelocity(xSpeed, ySpeed, zSpeed, true);
            particle.lifetime = 30;
            particle.shrink = true;
            particle.quadSize = 1.0F;
            this.configureParticle(particle, typeIn);
            return particle;
        }
    }

    @OnlyIn(Dist.CLIENT)
    public static class FXArcaneRandomFactory extends MAParticleBase.FXParticleFactoryBase {
        public FXArcaneRandomFactory(SpriteSet spriteSet) {
            super(spriteSet);
        }

        @Override
        public Particle createParticle(MAParticleType typeIn, ClientLevel worldIn, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed) {
            FXArcane particle = new FXArcane(worldIn, x, y, z, this.spriteSet);
            particle.setMoveRandomly(xSpeed, ySpeed, zSpeed);
            this.configureParticle(particle, typeIn);
            return particle;
        }
    }

    @OnlyIn(Dist.CLIENT)
    public static class FXArcaneStretchLerp extends MAParticleBase.FXParticleFactoryBase {
        public FXArcaneStretchLerp(SpriteSet spriteSet) {
            super(spriteSet);
        }

        @Override
        public Particle createParticle(MAParticleType typeIn, ClientLevel worldIn, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed) {
            FXArcane particle = new FXArcane(worldIn, x, y, z, this.spriteSet);
            particle.setMoveLerp(new Vector3(x, y, z), new Vector3(xSpeed, ySpeed, zSpeed));
            particle.setStretchRender();
            particle.lifetime = 15;
            this.configureParticle(particle, typeIn);
            return particle;
        }
    }
}
