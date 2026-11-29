package com.mna.entities.projectile;

import com.mna.api.affinity.Affinity;
import com.mna.api.particles.MAParticleType;
import com.mna.api.particles.ParticleInit;
import com.mna.entities.EntityInit;
import com.mna.tools.TeleportHelper;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractHurtingProjectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.event.EventHooks;

public class SentryProjectile extends AbstractHurtingProjectile {
    private static final EntityDataAccessor<Byte> AFFINITY = SynchedEntityData.defineId(SentryProjectile.class, EntityDataSerializers.BYTE);
    private int ticksInAir;
    private Entity owner;

    public SentryProjectile(EntityType<? extends SentryProjectile> type, Level world) {
        super(EntityInit.SENTRY_PROJECTILE.get(), world);
        this.setNoGravity(true);
    }

    public SentryProjectile(Level worldIn, double x, double y, double z, Affinity affinity) {
        super(EntityInit.SENTRY_PROJECTILE.get(), worldIn);
        this.setPos(x, y, z);
        this.setAffinity(affinity);
    }

    protected void onHitEntity(EntityHitResult p_213868_1_) {
        if (p_213868_1_.getEntity() instanceof LivingEntity livingentity) {
            this.entityHit(livingentity);
        }

        this.remove(RemovalReason.DISCARDED);
    }

    protected void entityHit(LivingEntity living) {
        if (!this.level().isClientSide()) {
            switch (this.getAffinity()) {
                case EARTH:
                    living.hurt(living.damageSources().generic(), 5.0F);
                    break;
                case ENDER:
                    this.teleportBackwards(living);
                    break;
                case FIRE:
                case HELLFIRE:
                case LIGHTNING:
                    living.hurt(living.damageSources().inFire(), 5.0F);
                    living.igniteForSeconds(3);
                    break;
                case WATER:
                case ICE:
                    living.hurt(living.damageSources().magic(), 5.0F);
                    living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 3, false, false, true));
                    break;
                case WIND:
                    living.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 60, 0, false, false, true));
                    break;
                case ARCANE:
                case UNKNOWN:
                default:
                    living.hurt(living.damageSources().magic(), 15.0F);
            }

            this.remove(RemovalReason.DISCARDED);
        }
    }

    private void teleportBackwards(LivingEntity living) {
        Vec3 targetPos = TeleportHelper.calculateBlinkPosition(10.0, living, this.getDeltaMovement(), this.level());
        if (targetPos != null) {
            TeleportHelper.teleportEntity(living, this.level().dimension(), targetPos);
        }
    }

    public void shoot(double x, double y, double z, float velocity, float inaccuracy) {
        Vec3 Vector3d = new Vec3(x, y, z).normalize().scale(velocity);
        this.setDeltaMovement(Vector3d);
        double f = Vector3d.horizontalDistance();
        this.setYRot((float)(Mth.atan2(Vector3d.x, Vector3d.z) * 180.0F / (float)Math.PI));
        this.setXRot((float)(Mth.atan2(Vector3d.y, f) * 180.0F / (float)Math.PI));
        this.yRotO = this.getYRot();
        this.xRotO = this.getXRot();
    }

    @Nullable
    protected EntityHitResult rayTraceEntities(Vec3 startVec, Vec3 endVec) {
        return ProjectileUtil.getEntityHitResult(
            this.level(),
            this,
            startVec,
            endVec,
            this.getBoundingBox().expandTowards(this.getDeltaMovement()).inflate(1.0),
            p_213871_1_ -> !p_213871_1_.isSpectator()
                && p_213871_1_.isAlive()
                && p_213871_1_.isPickable()
                && (p_213871_1_ != this.getShooter() || this.ticksInAir >= 5)
        );
    }

    public void tick() {
        Vec3 Vector3d = this.getDeltaMovement();
        if (this.xRotO == 0.0F && this.yRotO == 0.0F) {
            double f = Vector3d.horizontalDistance();
            this.setYRot((float)(Mth.atan2(Vector3d.x, Vector3d.z) * 180.0F / (float)Math.PI));
            this.setXRot((float)(Mth.atan2(Vector3d.y, f) * 180.0F / (float)Math.PI));
            this.yRotO = this.getYRot();
            this.xRotO = this.getXRot();
        }

        if (this.isInWaterOrRain()) {
            this.clearFire();
        }

        this.ticksInAir++;
        Vec3 Vector3d2 = this.position();
        Vec3 Vector3d3 = Vector3d2.add(Vector3d);
        HitResult raytraceresult = this.level().clip(new ClipContext(Vector3d2, Vector3d3, Block.COLLIDER, Fluid.NONE, this));
        if (raytraceresult.getType() != Type.MISS) {
            Vector3d3 = raytraceresult.getLocation();
        }

        while (this.isAlive()) {
            EntityHitResult entityraytraceresult = this.rayTraceEntities(Vector3d2, Vector3d3);
            if (entityraytraceresult != null) {
                raytraceresult = entityraytraceresult;
            }

            if (raytraceresult != null && raytraceresult.getType() == Type.ENTITY) {
                Entity entity = ((EntityHitResult)raytraceresult).getEntity();
                Entity entity1 = this.getShooter();
                if (entity != null && entity1 != null && entity instanceof Player && entity1 instanceof Player && !((Player)entity1).canHarmPlayer((Player)entity)) {
                    raytraceresult = null;
                    entityraytraceresult = null;
                }
            }

            if (raytraceresult != null && raytraceresult.getType() != Type.MISS && !EventHooks.onProjectileImpact(this, raytraceresult)) {
                this.onHit(raytraceresult);
                this.hasImpulse = true;
            }

            if (entityraytraceresult == null) {
                break;
            }

            raytraceresult = null;
        }

        Vector3d = this.getDeltaMovement();
        double d3 = Vector3d.x;
        double d4 = Vector3d.y;
        double d0 = Vector3d.z;
        double d5 = this.getX() + d3;
        double d1 = this.getY() + d4;
        double d2 = this.getZ() + d0;
        double f1 = Vector3d.horizontalDistance();
        this.setYRot((float)(Mth.atan2(d3, d0) * 180.0F / (float)Math.PI));
        this.setXRot((float)(Mth.atan2(d4, f1) * 180.0F / (float)Math.PI));

        while (this.getXRot() - this.xRotO < -180.0F) {
            this.xRotO -= 360.0F;
        }

        while (this.getXRot() - this.xRotO >= 180.0F) {
            this.xRotO += 360.0F;
        }

        while (this.getYRot() - this.yRotO < -180.0F) {
            this.yRotO -= 360.0F;
        }

        while (this.getYRot() - this.yRotO >= 180.0F) {
            this.yRotO += 360.0F;
        }

        this.setXRot(Mth.lerp(0.2F, this.xRotO, this.getXRot()));
        this.setYRot(Mth.lerp(0.2F, this.yRotO, this.getYRot()));
        float f2 = 0.99F;
        if (this.isInWater()) {
            for (int j = 0; j < 4; j++) {
                this.level().addParticle(ParticleTypes.BUBBLE, d5 - d3 * 0.25, d1 - d4 * 0.25, d2 - d0 * 0.25, d3, d4, d0);
            }

            f2 = this.getWaterDrag();
        }

        this.setDeltaMovement(Vector3d.scale(f2));
        this.setPos(d5, d1, d2);
        this.checkInsideBlocks();
        if (this.tickCount > 200) {
            this.remove(RemovalReason.DISCARDED);
        }
    }

    protected void onHit(HitResult raytraceResultIn) {
        Type raytraceresult$type = raytraceResultIn.getType();
        if (raytraceresult$type == Type.ENTITY) {
            this.onHitEntity((EntityHitResult)raytraceResultIn);
        }
    }

    private Affinity getAffinity() {
        try {
            return Affinity.values()[this.entityData.get(AFFINITY)];
        } catch (Throwable t) {
            return Affinity.UNKNOWN;
        }
    }

    private void setAffinity(Affinity affinity) {
        this.entityData.set(AFFINITY, (byte)affinity.ordinal());
    }

    protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder builder) {
        builder.define(AFFINITY, (byte)Affinity.ARCANE.ordinal());
    }

    public Packet<ClientGamePacketListener> getAddEntityPacket(net.minecraft.server.level.ServerEntity serverEntity) {
        return super.getAddEntityPacket(serverEntity);
    }

    public void addAdditionalSaveData(CompoundTag compound) {
        compound.putInt("affinity", this.getAffinity().ordinal());
    }

    public void readAdditionalSaveData(CompoundTag compound) {
        if (compound.contains("affinity")) {
            try {
                this.setAffinity(Affinity.values()[compound.getInt("affinity")]);
            } catch (Throwable t) {
                this.setAffinity(Affinity.UNKNOWN);
            }
        }
    }

    @OnlyIn(Dist.CLIENT)
    public void lerpMotion(double x, double y, double z) {
        this.setDeltaMovement(x, y, z);
        if (this.xRotO == 0.0F && this.yRotO == 0.0F) {
            float f = Mth.sqrt((float)(x * x + z * z));
            this.setXRot((float)(Mth.atan2(y, f) * 180.0F / (float)Math.PI));
            this.setYRot((float)(Mth.atan2(x, z) * 180.0F / (float)Math.PI));
            this.xRotO = this.getXRot();
            this.yRotO = this.getYRot();
            this.moveTo(this.getX(), this.getY(), this.getZ(), this.getYRot(), this.getXRot());
        }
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

        d0 = d0 * 256.0 * getViewScale();
        return distance < d0 * d0;
    }

    public void spawnParticles(int particleCount, float partialTick) {
        Vec3 basePos = this.position().add(this.getDeltaMovement().scale(partialTick));
        float particle_spread = 0.05F;
        MAParticleType particle = null;

        particle = switch (this.getAffinity()) {
            case EARTH -> new MAParticleType(ParticleInit.DUST.get());
            case ENDER -> new MAParticleType(ParticleInit.ENDER_VELOCITY.get());
            case FIRE, HELLFIRE, LIGHTNING -> new MAParticleType(ParticleInit.FLAME.get());
            case WATER, ICE -> new MAParticleType(ParticleInit.WATER.get()).setScale(0.03F);
            case WIND -> new MAParticleType(ParticleInit.AIR_VELOCITY.get()).setScale(0.04F).setColor(30, 30, 30);
            default -> new MAParticleType(ParticleInit.ARCANE_MAGELIGHT.get());
        };

        for (int j = 0; j < particleCount; j++) {
            Vec3 velocity = new Vec3(0.0, 0.0, 0.0);
            Vec3 pos = basePos.add(this.getDeltaMovement().scale(Math.random()));
            this.level()
                .addParticle(
                    particle,
                    pos.x + (-particle_spread + Math.random() * particle_spread * 2.0),
                    pos.y + (-particle_spread + Math.random() * particle_spread * 2.0),
                    pos.z + (-particle_spread + Math.random() * particle_spread * 2.0),
                    velocity.x,
                    velocity.y,
                    velocity.z
                );
        }
    }

    public boolean isAttackable() {
        return false;
    }

    protected float getEyeHeight(Pose poseIn, EntityDimensions sizeIn) {
        return 0.0F;
    }

    protected void playStepSound(BlockPos p_20135_, BlockState p_20136_) {
    }

    @Nullable
    public Entity getShooter() {
        return this.owner;
    }

    public void setOwner(@Nullable Entity entityIn) {
        this.owner = entityIn;
    }

    protected float getWaterDrag() {
        return 0.6F;
    }
}
