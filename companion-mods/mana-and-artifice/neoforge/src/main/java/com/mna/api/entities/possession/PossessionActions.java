package com.mna.api.entities.possession;

import com.mna.api.spells.targeting.SpellTargetHelper;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.function.Consumer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.entity.monster.CrossbowAttackMob;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import com.mna.port.ItemHelper;

public class PossessionActions {
    private static HashMap<EntityType<?>, PossessionActions.PosessionActionCollection<?>> _registeredActions = new HashMap<>();

    public static <T extends Mob> void RegisterLeftClickAction(EntityType<T> entityType, Consumer<T> callback) {
        PossessionActions.PosessionActionCollection<T> registry = (PossessionActions.PosessionActionCollection<T>)_registeredActions.getOrDefault(
            entityType, new PossessionActions.PosessionActionCollection()
        );
        registry.AddAction(callback);
        _registeredActions.put(entityType, registry);
    }

    public static <T extends Mob> boolean Invoke(T reference) {
        PossessionActions.PosessionActionCollection<T> registry = (PossessionActions.PosessionActionCollection<T>)_registeredActions.getOrDefault(
            reference.getType(), null
        );
        if (registry == null) {
            return false;
        }

        registry.Invoke(reference);
        return true;
    }

    public static <T extends Mob> boolean InvokeDefault(T reference) {
        boolean isSkeleton = reference instanceof AbstractSkeleton;
        boolean isCrossbowUser = reference instanceof CrossbowAttackMob;
        if (isSkeleton || isCrossbowUser) {
            ItemStack itemstack = reference.getProjectile(reference.getItemInHand(ProjectileUtil.getWeaponHoldingHand(reference, item -> item == Items.BOW)));
            AbstractArrow abstractarrowentity = ProjectileUtil.getMobArrow(reference, itemstack, 1.0F, null);
            if (reference.getMainHandItem().getItem() instanceof BowItem) {
                abstractarrowentity = ((BowItem)reference.getMainHandItem().getItem()).customArrow(abstractarrowentity, itemstack, reference.getMainHandItem());
            }

            Vec3 fwd = Vec3.directionFromRotation(reference.getRotationVector());
            double d0 = fwd.x;
            double d1 = fwd.y;
            double d2 = fwd.z;
            double d3 = Mth.square(d0 * d0 + d2 * d2);
            abstractarrowentity.shoot(d0, d1 + d3 * 0.2F, d2, 1.6F, 14 - reference.level().getDifficulty().getId() * 4);
            reference.playSound(isCrossbowUser ? SoundEvents.CROSSBOW_SHOOT : SoundEvents.SKELETON_SHOOT, 1.0F, 1.0F / (reference.getRandom().nextFloat() * 0.4F + 0.8F));
            reference.level().addFreshEntity(abstractarrowentity);
            return true;
        } else {
            if (reference instanceof RangedAttackMob) {
                ((RangedAttackMob)reference).performRangedAttack(reference, 1.0F);
                return true;
            }

            float range = 8.0F;
            double damage = 1.0;
            if (reference.getAttributes().hasAttribute(Attributes.ATTACK_DAMAGE)) {
                damage = Math.max(reference.getAttribute(Attributes.ATTACK_DAMAGE).getValue(), 1.0);
            }

            HitResult targetResult = SpellTargetHelper.rayTrace(
                null,
                reference.level(),
                reference.position().add(0.0, reference.getEyeHeight(), 0.0),
                Vec3.directionFromRotation(reference.getRotationVector()),
                true,
                false,
                Block.COLLIDER,
                entity -> entity.isPickable() && entity.isAlive() && entity != reference,
                reference.getBoundingBox().inflate(range, range, range),
                range
            );
            reference.swing(InteractionHand.MAIN_HAND, true);
            if (targetResult.getType() == Type.ENTITY) {
                EntityHitResult ertr = (EntityHitResult)targetResult;
                ertr.getEntity().hurt(reference.damageSources().mobAttack(reference), (float)damage);
                return true;
            } else {
                return false;
            }
        }
    }

    static class PosessionActionCollection<T extends Entity> {
        ArrayList<Consumer<T>> actions = new ArrayList<>();

        public PosessionActionCollection() {
        }

        public void AddAction(Consumer<T> callback) {
            this.actions.add(callback);
        }

        public void Invoke(T e) {
            this.actions.forEach(a -> a.accept(e));
        }
    }
}
