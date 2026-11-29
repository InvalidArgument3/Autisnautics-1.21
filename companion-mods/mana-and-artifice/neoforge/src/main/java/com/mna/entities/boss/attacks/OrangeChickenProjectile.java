package com.mna.entities.boss.attacks;

import com.mna.entities.EntityInit;
import com.mna.tools.math.MathUtils;
import javax.annotation.Nullable;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.AbstractHurtingProjectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.neoforged.neoforge.event.EventHooks;
import com.mna.port.ItemHelper;

public class OrangeChickenProjectile extends AbstractHurtingProjectile {
    private static final EntityDataAccessor<Integer> TARGET_ID = SynchedEntityData.defineId(OrangeChickenProjectile.class, EntityDataSerializers.INT);
    private LivingEntity target = null;
    private int ticksInAir;

    public OrangeChickenProjectile(EntityType<? extends OrangeChickenProjectile> type, Level world) {
        super(EntityInit.ORANGE_CHICKEN.get(), world);
        this.setNoGravity(true);
    }

    public OrangeChickenProjectile(Level world, LivingEntity target) {
        this(EntityInit.ORANGE_CHICKEN.get(), world);
        if (target != null) {
            this.entityData.set(TARGET_ID, target.getId());
            this.target = target;
        }
    }

    protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder builder) {
        builder.define(TARGET_ID, -1);
    }

    protected void onHit(HitResult raytraceResultIn) {
        if (!this.level().isClientSide()) {
            this.explode();
        }
    }

    public boolean hurt(DamageSource pSource, float pAmount) {
        if (!pSource.is(DamageTypeTags.IS_EXPLOSION) || this.isRemoved()) {
            this.explode();
        }

        return true;
    }

    private void explode() {
        if (!this.level().isClientSide() && !this.isRemoved()) {
            this.remove(RemovalReason.DISCARDED);
            this.level().explode(this, this.getX(), this.getY(), this.getZ(), 5.0F, ExplosionInteraction.TNT);
            int cookies = 5 + (int)(Math.random() * 10.0);

            for (int i = 0; i < cookies; i++) {
                ItemEntity cookie = new ItemEntity(this.level(), this.getX(), this.getY(), this.getZ(), new ItemStack(Items.COOKIE));
                cookie.setDeltaMovement(new Vec3(Math.random() - 0.5, Math.random() - 0.5, Math.random() - 0.5));
                this.level().addFreshEntity(cookie);
            }
        }
    }

    public Packet<ClientGamePacketListener> getAddEntityPacket(net.minecraft.server.level.ServerEntity serverEntity) {
        return super.getAddEntityPacket(serverEntity);
    }

    @Nullable
    private LivingEntity getTarget() {
        if (this.target == null) {
            Entity e = this.level().getEntity((Integer)this.entityData.get(TARGET_ID));
            if (e instanceof LivingEntity) {
                this.target = (LivingEntity)e;
            }
        }

        return this.target;
    }

    public void tick() {
        if (!this.isRemoved()) {
            LivingEntity target = this.getTarget();
            if (target == null) {
                if (!this.level().isClientSide()) {
                    this.remove(RemovalReason.DISCARDED);
                }
            } else {
                Vec3 motion = this.getDeltaMovement();
                float homingStrength = 5.234F;
                Vec3 myPos = this.position();
                Vec3 theirPos = target.position().add(0.0, target.getBbHeight() / 2.0F, 0.0);
                float tickTheta = 15.0F * MathUtils.clamp01(homingStrength);
                if (tickTheta > 0.0F) {
                    Vec3 desiredHeading = theirPos.subtract(myPos).normalize();
                    Vec3 calculatedHeading = MathUtils.rotateTowards(this.getDeltaMovement(), desiredHeading, tickTheta).normalize().scale(1.25);
                    this.setDeltaMovement(calculatedHeading);
                }

                if (this.xRotO == 0.0F && this.yRotO == 0.0F) {
                    double f = motion.horizontalDistance();
                    this.setYRot((float)(Mth.atan2(motion.x, motion.z) * 180.0F / (float)Math.PI));
                    this.setXRot((float)(Mth.atan2(motion.y, f) * 180.0F / (float)Math.PI));
                    this.yRotO = this.getYRot();
                    this.xRotO = this.getXRot();
                }

                this.ticksInAir++;
                Vec3 Vector3d2 = this.position();
                Vec3 Vector3d3 = Vector3d2.add(motion);
                HitResult raytraceresult = this.level().clip(new ClipContext(Vector3d2, Vector3d3, Block.COLLIDER, Fluid.NONE, this));
                if (raytraceresult.getType() != Type.MISS) {
                    Vector3d3 = raytraceresult.getLocation();
                }

                EntityHitResult entityraytraceresult = this.rayTraceEntities(Vector3d2, Vector3d3);
                if (entityraytraceresult != null) {
                    raytraceresult = entityraytraceresult;
                }

                if (raytraceresult != null && raytraceresult.getType() != Type.MISS && !EventHooks.onProjectileImpact(this, raytraceresult)) {
                    this.onHit(raytraceresult);
                    this.hasImpulse = true;
                }

                motion = this.getDeltaMovement();
                double d3 = motion.x;
                double d4 = motion.y;
                double d0 = motion.z;
                double d5 = this.getX() + d3;
                double d1 = this.getY() + d4;
                double d2 = this.getZ() + d0;
                double f1 = motion.horizontalDistance();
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
                this.setPos(d5, d1, d2);
                this.checkInsideBlocks();
                if (this.tickCount > 400) {
                    this.remove(RemovalReason.DISCARDED);
                }
            }
        }
    }

    @Nullable
    protected EntityHitResult rayTraceEntities(Vec3 startVec, Vec3 endVec) {
        return ProjectileUtil.getEntityHitResult(
            this.level(),
            this,
            startVec,
            endVec,
            this.getBoundingBox().expandTowards(this.getDeltaMovement()).inflate(1.0),
            candidate -> !candidate.isSpectator() && candidate.isAlive() && candidate.isPickable() || this.ticksInAir >= 5
        );
    }
}
