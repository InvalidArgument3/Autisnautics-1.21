package com.mna.entities.boss.attacks;

import com.mna.ManaAndArtifice;
import com.mna.api.particles.MAParticleType;
import com.mna.api.particles.ParticleInit;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.arguments.ParticleArgument;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.projectile.AbstractHurtingProjectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.IEntityWithComplexSpawn;

public class ThrownWeapon extends AbstractHurtingProjectile implements IEntityWithComplexSpawn {
    private ItemStack renderStack = ItemStack.EMPTY;
    private ParticleOptions trailParticle;
    private float renderScale = 1.0F;

    public ThrownWeapon(EntityType<? extends AbstractHurtingProjectile> type, Level world) {
        super(type, world);
        this.trailParticle = new MAParticleType(ParticleInit.FLAME.get()).setMaxAge(10);
    }

    public ThrownWeapon(EntityType<? extends AbstractHurtingProjectile> type, LivingEntity shooter, Level worldIn, ItemStack renderStack) {
        this(type, worldIn, shooter.getX(), shooter.getEyeY() - 0.1F, shooter.getZ(), renderStack);
        this.setOwner(shooter);
    }

    public ThrownWeapon(EntityType<? extends AbstractHurtingProjectile> type, Level worldIn, double x, double y, double z, ItemStack renderStack) {
        this(type, worldIn);
        this.setPos(x, y, z);
        this.setRenderStack(renderStack);
    }

    public ThrownWeapon setRenderStack(ItemStack stack) {
        this.renderStack = stack;
        return this;
    }

    public ThrownWeapon setTrailParticle(ParticleOptions particle) {
        this.trailParticle = particle;
        return this;
    }

    public ThrownWeapon setScale(float scale) {
        this.renderScale = scale;
        return this;
    }

    public ItemStack getRenderStack() {
        return this.renderStack;
    }

    public float getRenderScale() {
        return this.renderScale;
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

    protected void onHitEntity(EntityHitResult ray) {
        if (ray.getEntity() instanceof LivingEntity livingHit) {
            Entity eOwner = this.getOwner();
            if (eOwner instanceof LivingEntity) {
                livingHit.hurt(this.damageSources().mobAttack((LivingEntity)eOwner), 15.0F);
            }
        }

        if (!this.level().isClientSide()) {
            this.remove(RemovalReason.DISCARDED);
        }
    }

    protected void onHitBlock(BlockHitResult ray) {
        if (!this.level().isClientSide()) {
            this.remove(RemovalReason.DISCARDED);
        }
    }

    protected ParticleOptions getTrailParticle() {
        return this.trailParticle;
    }

    public void onRemovedFromLevel() {
        super.onRemovedFromLevel();
        if (this.level().isClientSide()) {
            for (int i = 0; i < 10; i++) {
                this.level()
                    .addParticle(
                        this.trailParticle, this.getX(), this.getY(), this.getZ(), -0.5 + Math.random(), -0.5 + Math.random(), -0.5 + Math.random()
                    );
            }
        }
    }

    protected float getInertia() {
        return 0.95F;
    }

    public void tick() {
        if (!this.isNoGravity()) {
            this.setDeltaMovement(this.getDeltaMovement().add(0.0, -0.05F, 0.0));
        }

        super.tick();
    }

    public boolean hurt(DamageSource p_70097_1_, float p_70097_2_) {
        return false;
    }

    public Packet<ClientGamePacketListener> getAddEntityPacket(net.minecraft.server.level.ServerEntity serverEntity) {
        return super.getAddEntityPacket(serverEntity);
    }

    public boolean isPickable() {
        return false;
    }

        @Override
        public void writeSpawnData(net.minecraft.network.RegistryFriendlyByteBuf buffer) {
        net.minecraft.world.item.ItemStack.OPTIONAL_STREAM_CODEC.encode(buffer, this.renderStack);
        net.minecraft.core.particles.ParticleTypes.STREAM_CODEC.encode(buffer, this.trailParticle);
        buffer.writeFloat(this.renderScale);
    }

        @Override
        public void readSpawnData(net.minecraft.network.RegistryFriendlyByteBuf additionalData) {
        this.renderStack = net.minecraft.world.item.ItemStack.OPTIONAL_STREAM_CODEC.decode(additionalData);
        this.trailParticle = net.minecraft.core.particles.ParticleTypes.STREAM_CODEC.decode(additionalData);
        this.renderScale = additionalData.readFloat();
    }
}
