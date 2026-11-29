package com.mna.entities.boss.effects;

import com.mna.api.particles.MAParticleType;
import com.mna.api.particles.ParticleInit;
import com.mna.api.sound.SFX;
import com.mna.entities.EntityInit;
import com.mna.entities.boss.Odin;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

public class Bifrost extends Entity {
    private static final Vec3 DOWN = new Vec3(0.0, -1.0, 0.0);
    private boolean summon = true;

    public Bifrost(EntityType<? extends Bifrost> type, Level world) {
        super(EntityInit.BIFROST.get(), world);
        this.setNoGravity(true);
        this.setOnGround(false);
    }

    @Override
    protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder builder) {
    }

    public Bifrost(Level worldIn, Vec3 position) {
        this(EntityInit.BIFROST.get(), worldIn);
        this.setPos(position.x(), position.y(), position.z());
    }

    public void spawnParticles(int particleCount, float partialTick) {
        for (int i = 0; i < particleCount; i++) {
            Vec3 pos;
            if (this.summon) {
                pos = this.position().add(DOWN.scale(partialTick * Math.random()));
            } else {
                pos = this.position().add(DOWN.scale(-1.0F * partialTick * Math.random()));
            }

            this.level()
                .addParticle(
                    new MAParticleType(ParticleInit.AIR_ORBIT.get())
                        .setColor((float)Math.random() * 255.0F, (float)Math.random() * 255.0F, (float)Math.random() * 255.0F)
                        .setScale(0.08F)
                        .setMaxAge(50),
                    pos.x,
                    this.summon ? pos.y : pos.y - 10.0,
                    pos.z,
                    0.6F * Math.random() + 0.1F,
                    -0.2F,
                    0.5
                );
            if (this.tickCount > 50) {
                Vec3 vel = new Vec3(Math.random() - 0.5, 0.0, Math.random() - 0.5);
                this.level()
                    .addParticle(
                        new MAParticleType(ParticleInit.AIR_VELOCITY.get())
                            .setColor((float)Math.random() * 255.0F, (float)Math.random() * 255.0F, (float)Math.random() * 255.0F)
                            .setScale(0.1F),
                        pos.x + vel.x,
                        pos.y - 10.0 + Math.random(),
                        pos.z + vel.z,
                        vel.x,
                        vel.y,
                        vel.z
                    );
            }
        }
    }

    public void onRemovedFromLevel() {
        super.onRemovedFromLevel();
    }

    public Packet<ClientGamePacketListener> getAddEntityPacket(net.minecraft.server.level.ServerEntity serverEntity) {
        return super.getAddEntityPacket(serverEntity);
    }

    public boolean isAttackable() {
        return false;
    }

    protected float getEyeHeight(Pose poseIn, EntityDimensions sizeIn) {
        return 0.0F;
    }

    protected void playStepSound(BlockPos p_20135_, BlockState p_20136_) {
    }

    public void tick() {
        if (this.tickCount == 2 && !this.level().isClientSide()) {
            this.playSound(SFX.Entity.Odin.BIFROST, 1.0F, 1.0F);
        }

        if (this.tickCount > 100) {
            if (this.summon && !this.level().isClientSide()) {
                Odin odin = new Odin(this.level());
                odin.setPos(this.getX(), this.getY() - 10.0, this.getZ());
                odin.setupSpawn();
                this.level().addFreshEntity(odin);
            }

            this.remove(RemovalReason.DISCARDED);
        }
    }

    @OnlyIn(Dist.CLIENT)
    public void lerpMotion(double x, double y, double z) {
    }

    @OnlyIn(Dist.CLIENT)
    public void lerpTo(double x, double y, double z, float yaw, float pitch, int posRotationIncrements, boolean teleport) {
        this.setPos(x, y, z);
        this.setRot(yaw, pitch);
    }

    @OnlyIn(Dist.CLIENT)
    public boolean shouldRenderAtSqrDistance(double distance) {
        double d0 = this.getBoundingBox().getSize() * 10.0;
        if (Double.isNaN(d0)) {
            d0 = 1.0;
        }

        d0 = d0 * 64.0 * getViewScale();
        return distance < d0 * d0;
    }

    public void spawnParticleBurst(String identifier, Float radius) {
        MAParticleType particle = ParticleInit.AIR_VELOCITY.get();
        int count = 100;
        double angleRads = 0.0;
        double step = (Math.PI * 2) / count;

        for (int i = 0; i < count; i++) {
            angleRads += step;
            Vec3 dir = new Vec3(Math.cos(angleRads), Math.random() * 0.1, Math.sin(angleRads)).normalize();
            Vec3 vel = dir.scale(0.3F * radius);
            dir = dir.scale(0.2);
            this.level()
                .addParticle(
                    new MAParticleType(particle).setColor((float)Math.random(), (float)Math.random(), (float)Math.random()),
                    this.getX() + dir.x,
                    this.getY() + 1.0 + Math.random(),
                    this.getZ() + dir.z,
                    vel.x,
                    vel.y,
                    vel.z
                );
        }
    }

    protected void defineSynchedData() {
    }

    protected void readAdditionalSaveData(CompoundTag nbt) {
        if (nbt.contains("summon")) {
            this.summon = nbt.getBoolean("summon");
        }
    }

    protected void addAdditionalSaveData(CompoundTag nbt) {
        nbt.putBoolean("summon", this.summon);
    }

    public void setNoSummon() {
        this.summon = false;
    }

    public boolean shouldRender(double p_145770_1_, double p_145770_3_, double p_145770_5_) {
        return true;
    }

    public AABB getBoundingBoxForCulling() {
        return this.getBoundingBox().inflate(15.0);
    }
}
