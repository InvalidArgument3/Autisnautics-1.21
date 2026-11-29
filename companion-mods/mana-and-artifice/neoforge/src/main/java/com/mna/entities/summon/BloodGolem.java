package com.mna.entities.summon;

import com.mna.api.affinity.Affinity;
import com.mna.api.particles.MAParticleType;
import com.mna.api.particles.ParticleInit;
import com.mna.api.sound.SFX;
import com.mna.entities.EntityInit;
import com.mna.tools.SummonUtils;
import com.mna.tools.math.MathUtils;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForgeMod;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.animation.AnimatableManager.ControllerRegistrar;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;
import net.neoforged.neoforge.common.NeoForgeMod;
import com.mna.port.ItemHelper;

public class BloodGolem extends Monster implements GeoEntity {
    protected AnimatableInstanceCache animCache = GeckoLibUtil.createInstanceCache(this);
    private int nonRotatedDeathTime = 0;

    public BloodGolem(EntityType<? extends Monster> pEntityType, Level pLevel) {
        super(pEntityType, pLevel);
    }

    public BloodGolem(Level pLevel) {
        this(EntityInit.BLOOD_GOLEM.get(), pLevel);
    }

    public void tick() {
        super.tick();
        if (!this.level().isClientSide() && SummonUtils.getSummoner(this) == null) {
            this.discard();
        } else {
            if (this.level().isClientSide() && !this.isDeadOrDying()) {
                Vec3 fwd = this.getForward().normalize().scale(0.4F);
                Vec3 side = this.getForward().normalize().cross(new Vec3(0.0, 1.0, 0.0)).scale(0.9F);
                int particleCount = this.swinging ? 5 : 1;

                for (int i = 0; i < particleCount; i++) {
                    Vec3 particleVelocity = this.swinging ? this.getForward().add(0.0, 0.25, 0.0) : Vec3.ZERO;
                    Vec3 particlePos = this.position()
                        .add(
                            (MathUtils.RandomBetween(-fwd.x, fwd.x) + MathUtils.RandomBetween(-side.x, side.x))
                                * this.getBoundingBox().getXsize(),
                            MathUtils.RandomBetween(0.25F, 1.25F) * this.getBoundingBox().getYsize(),
                            (MathUtils.RandomBetween(-fwd.z, fwd.z) + MathUtils.RandomBetween(-side.z, side.z))
                                * this.getBoundingBox().getZsize()
                        );
                    this.level()
                        .addParticle(
                            new MAParticleType(ParticleInit.DROPLET.get()).setColor(Affinity.BLOOD).setGravity(0.05F).setPhysics(true),
                            particlePos.x,
                            particlePos.y,
                            particlePos.z,
                            particleVelocity.x,
                            particleVelocity.y,
                            particleVelocity.z
                        );
                }
            }
        }
    }

    protected void tickDeath() {
        this.nonRotatedDeathTime++;
        if (this.nonRotatedDeathTime >= 20 && !this.level().isClientSide() && !this.isRemoved()) {
            this.level().broadcastEntityEvent(this, (byte)60);
            this.remove(RemovalReason.KILLED);
        }
    }

    public boolean doHurtTarget(Entity pEntity) {
        if (pEntity instanceof LivingEntity living) {
            float damage = (float)this.getAttributeValue(Attributes.ATTACK_DAMAGE);
            float knockback = (float)this.getAttributeValue(Attributes.ATTACK_KNOCKBACK);
            float preAttackHealth = living.getHealth();
            boolean didHurtTarget = living.hurt(this.damageSources().mobAttack(this), damage);
            if (didHurtTarget) {
                if (knockback > 0.0F) {
                    living.knockback(
                        knockback * 0.5F,
                        Mth.sin(this.getYRot() * (float) (Math.PI / 180.0)),
                        -Mth.cos(this.getYRot() * (float) (Math.PI / 180.0))
                    );
                    this.setDeltaMovement(this.getDeltaMovement().multiply(0.6, 1.0, 0.6));
                }

                if (pEntity instanceof Player player) {
                    this.maybeDisableShield(player, this.getMainHandItem(), player.isUsingItem() ? player.getUseItem() : ItemStack.EMPTY);
                }

                this.setLastHurtMob(pEntity);
                if (!living.getType().is(net.minecraft.tags.EntityTypeTags.UNDEAD) && living.canChangeDimensions(living.level(), living.level())) {
                    float postAttackHealth = living.getHealth();
                    float actualDamage = preAttackHealth - postAttackHealth;
                    LivingEntity summoner = SummonUtils.getSummoner(this);
                    if (summoner != null) {
                        summoner.heal(actualDamage / 4.0F);
                    }

                    this.heal(actualDamage);
                }
            }

            return didHurtTarget;
        } else {
            return super.doHurtTarget(pEntity);
        }
    }

    private void maybeDisableShield(Player pPlayer, ItemStack pMobItemStack, ItemStack pPlayerItemStack) {
        if (!pMobItemStack.isEmpty()
            && !pPlayerItemStack.isEmpty()
            && pMobItemStack.getItem() instanceof AxeItem
            && pPlayerItemStack.is(Items.SHIELD)) {
            float f = 0.25F + EnchantmentHelper.getEnchantmentLevel(this.level().registryAccess().holderOrThrow(net.minecraft.world.item.enchantment.Enchantments.EFFICIENCY), this) * 0.05F;
            if (this.random.nextFloat() < f) {
                pPlayer.getCooldowns().addCooldown(Items.SHIELD, 100);
                this.level().broadcastEntityEvent(pPlayer, (byte)30);
            }
        }
    }

    protected void registerGoals() {
        this.goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }

    public static Builder getGlobalAttributes() {
        return Mob.createMobAttributes()
            .add(Attributes.MAX_HEALTH, 24.0)
            .add(Attributes.MOVEMENT_SPEED, 0.3F)
            .add(Attributes.ATTACK_DAMAGE, 6.0)
            .add(Attributes.ATTACK_SPEED, 40.0)
            .add(Attributes.ATTACK_KNOCKBACK, 1.0)
            .add(Attributes.FOLLOW_RANGE, 32.0)
            .add(Attributes.KNOCKBACK_RESISTANCE, 0.8F)
            .add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.animCache;
    }

    @Override
    public void registerControllers(ControllerRegistrar registrar) {
        AnimationController<BloodGolem> controller = new AnimationController<>(this, state -> this.handleAnimState(state));
        registrar.add(controller);
    }

    protected PlayState handleAnimState(AnimationState<BloodGolem> state) {
        RawAnimation builder = RawAnimation.begin();
        if (this.isDeadOrDying()) {
            builder.thenPlayAndHold("animation.blood_golem.die");
        } else if (this.tickCount < 26) {
            builder.thenPlayAndHold("animation.blood_golem.summon");
        } else {
            if (this.swinging) {
                switch (this.swingingArm) {
                    case MAIN_HAND:
                        builder.thenPlay("animation.blood_golem.swing_right");
                        break;
                    case OFF_HAND:
                        builder.thenPlay("animation.blood_golem.swing_left");
                }
            }

            if (this.getDeltaMovement().add(0.0, -this.getDeltaMovement().y, 0.0).length() > 0.02F) {
                builder.thenLoop("animation.blood_golem.walk");
            } else {
                builder.thenLoop("animation.blood_golem.idle");
            }
        }

        return state.setAndContinue(builder);
    }

    protected SoundEvent getAmbientSound() {
        return SFX.Entity.BloodGolem.IDLE;
    }

    protected SoundEvent getDeathSound() {
        return SFX.Entity.BloodGolem.DEATH;
    }

    protected SoundEvent getHurtSound(DamageSource pDamageSource) {
        return SFX.Entity.BloodGolem.HIT;
    }
}
