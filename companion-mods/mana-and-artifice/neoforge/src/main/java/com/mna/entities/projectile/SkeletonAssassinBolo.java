package com.mna.entities.projectile;

import com.mna.api.sound.SFX;
import com.mna.effects.EffectInit;
import com.mna.entities.EntityInit;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.AbstractArrow.Pickup;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.AnimatableManager.ControllerRegistrar;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;
import com.mna.port.Effects;

public class SkeletonAssassinBolo extends AbstractArrow implements GeoEntity {
    private final AnimatableInstanceCache animCache = GeckoLibUtil.createInstanceCache(this);

    public SkeletonAssassinBolo(EntityType<? extends SkeletonAssassinBolo> p_i231584_1_, Level p_i231584_2_) {
        super(p_i231584_1_, p_i231584_2_);
    }

    @Override
    protected net.minecraft.world.item.ItemStack getDefaultPickupItem() {
        return net.minecraft.world.item.ItemStack.EMPTY;
    }

    public SkeletonAssassinBolo(Level world, LivingEntity entity) {
        super(EntityInit.SKELETON_ASSASSIN_BOLO.get(), world);
        Vec3 position = entity.position().add(0.0, 1.0, 0.0);
        this.teleportTo(position.x, position.y, position.z);
        this.setOwner(entity);
        this.pickup = Pickup.DISALLOWED;
    }

    public Packet<ClientGamePacketListener> getAddEntityPacket(net.minecraft.server.level.ServerEntity serverEntity) {
        return super.getAddEntityPacket(serverEntity);
    }

    protected void onHitEntity(EntityHitResult hitResult) {
        Entity entity = hitResult.getEntity();
        if (entity instanceof LivingEntity && entity.getType() != EntityInit.SKELETON_ASSASSIN.get() && entity.getType() != EntityInit.HULKING_ZOMBIE.get()) {
            ((LivingEntity)entity).addEffect(new MobEffectInstance(Effects.holder(EffectInit.ENTANGLE.get()), 100));
            this.playSound(SFX.Entity.SkeletonAssassin.SHURIKEN_IMPACT, 1.0F, (float)(0.9 + Math.random() * 0.2));
            this.remove(RemovalReason.DISCARDED);
        }
    }

    protected ItemStack getPickupItem() {
        return ItemStack.EMPTY;
    }

    protected void tickDespawn() {
        this.remove(RemovalReason.DISCARDED);
    }

    public boolean isInGround() {
        return this.inGround;
    }

    @Override
    public void registerControllers(ControllerRegistrar registrar) {
        registrar.add(new AnimationController<>(this, state -> PlayState.STOP));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.animCache;
    }
}
