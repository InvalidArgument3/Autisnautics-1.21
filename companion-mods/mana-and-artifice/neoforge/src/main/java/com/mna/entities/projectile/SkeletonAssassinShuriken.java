package com.mna.entities.projectile;

import com.mna.api.entities.DamageHelper;
import com.mna.api.sound.SFX;
import com.mna.entities.EntityInit;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.AbstractArrow.Pickup;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

public class SkeletonAssassinShuriken extends AbstractArrow {
    private int ticksInGround = 0;

    public SkeletonAssassinShuriken(EntityType<? extends SkeletonAssassinShuriken> p_i231584_1_, Level p_i231584_2_) {
        super(p_i231584_1_, p_i231584_2_);
        this.setSoundEvent(SFX.Entity.SkeletonAssassin.SHURIKEN_IMPACT);
    }

    public SkeletonAssassinShuriken(Level world, LivingEntity entity) {
        super(EntityInit.SKELETON_ASSASSIN_SHURIKEN.get(), world);
        Vec3 position = entity.position().add(0.0, 1.0, 0.0);
        this.teleportTo(position.x, position.y, position.z);
        this.setOwner(entity);
        this.pickup = Pickup.DISALLOWED;
        this.setSoundEvent(SFX.Entity.SkeletonAssassin.SHURIKEN_IMPACT);
    }

    @Override
    protected net.minecraft.world.item.ItemStack getDefaultPickupItem() {
        return net.minecraft.world.item.ItemStack.EMPTY;
    }

    public Packet<ClientGamePacketListener> getAddEntityPacket(net.minecraft.server.level.ServerEntity serverEntity) {
        return super.getAddEntityPacket(serverEntity);
    }

    protected void onHitEntity(EntityHitResult hitResult) {
        Entity entity = hitResult.getEntity();
        Entity entity1 = this.getOwner();
        if (entity1 instanceof Player || entity.getType() != EntityInit.SKELETON_ASSASSIN.get() && entity.getType() != EntityInit.HULKING_ZOMBIE.get()) {
            int i = 4;
            DamageSource damagesource;
            if (entity1 != null && entity1 instanceof LivingEntity) {
                damagesource = DamageHelper.createSourcedType(DamageTypes.ARROW, this.level().registryAccess(), entity1, this);
                if (entity1 instanceof LivingEntity) {
                    ((LivingEntity)entity1).setLastHurtMob(entity);
                }
            } else {
                damagesource = DamageHelper.createSourcedType(DamageTypes.ARROW, this.level().registryAccess(), this);
            }

            boolean flag = entity.getType() == EntityType.ENDERMAN;
            int k = entity.getRemainingFireTicks();
            if (this.isOnFire() && !flag) {
                entity.igniteForSeconds(5);
            }

            if (entity.hurt(damagesource, i)) {
                if (flag) {
                    return;
                }

                if (entity instanceof LivingEntity livingentity && this.level() instanceof net.minecraft.server.level.ServerLevel _sl && entity1 instanceof LivingEntity) {
                    EnchantmentHelper.doPostAttackEffects(_sl, livingentity, damagesource);
                }

                this.playSound(SFX.Entity.SkeletonAssassin.SHURIKEN_IMPACT, 1.0F, (float)(0.9 + Math.random() * 0.2));
                this.remove(RemovalReason.DISCARDED);
            } else {
                entity.setRemainingFireTicks(k);
                this.setDeltaMovement(this.getDeltaMovement().scale(-0.1));
                this.setYRot(this.getYRot() + 180.0F);
                this.yRotO += 180.0F;
                if (!this.level().isClientSide() && this.getDeltaMovement().lengthSqr() < 1.0E-7) {
                    this.remove(RemovalReason.DISCARDED);
                }
            }
        }
    }

    protected ItemStack getPickupItem() {
        return ItemStack.EMPTY;
    }

    protected void tickDespawn() {
        this.ticksInGround++;
        if (this.ticksInGround >= 60) {
            this.remove(RemovalReason.DISCARDED);
        }
    }

    public boolean isInGround() {
        return this.inGround;
    }
}
