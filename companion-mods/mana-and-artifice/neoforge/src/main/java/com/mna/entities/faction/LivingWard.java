package com.mna.entities.faction;

import com.mna.api.capabilities.IPlayerProgression;
import com.mna.api.entities.DamageHelper;
import com.mna.api.entities.IFactionEnemy;
import com.mna.api.faction.IFaction;
import com.mna.api.particles.MAParticleType;
import com.mna.api.particles.ParticleInit;
import com.mna.api.sound.SFX;
import com.mna.capabilities.playerdata.magic.PlayerMagicProvider;
import com.mna.capabilities.playerdata.progression.PlayerProgressionProvider;
import com.mna.effects.EffectInit;
import com.mna.entities.faction.base.BaseFlyingFactionMob;
import com.mna.factions.Factions;
import com.mna.network.ServerMessageDispatcher;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.animation.PlayState;
import com.mna.port.Effects;
import com.mna.port.capabilities.Opt;
import com.mna.port.capabilities.Opt;

public class LivingWard extends BaseFlyingFactionMob<LivingWard> {
    private static final EntityDataAccessor<Boolean> ATTACKING = SynchedEntityData.defineId(LivingWard.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DETONATING = SynchedEntityData.defineId(LivingWard.class, EntityDataSerializers.BOOLEAN);

    public LivingWard(EntityType<? extends LivingWard> mobType, Level world) {
        super(mobType, world);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide()) {
            this.spawnParticles();
        }
    }

    private void spawnParticles() {
        if (!this.isDeadOrDying()) {
            boolean detonating = (Boolean)this.entityData.get(DETONATING);
            int numParticles = detonating ? 10 : 2;
            MAParticleType particleType = detonating ? ParticleInit.BLUE_SPARKLE_VELOCITY.get() : ParticleInit.BLUE_SPARKLE_GRAVITY.get();
            float scale = detonating ? 0.1F : 0.01F;

            for (int i = 0; i < numParticles; i++) {
                Vec3 particleVelocity = Vec3.ZERO;
                if (detonating) {
                    particleVelocity = new Vec3(Math.random() - 0.5, Math.random() - 0.5, Math.random() - 0.5);
                    particleVelocity.scale(0.25);
                }

                this.level()
                    .addParticle(
                        new MAParticleType(particleType).setScale(scale),
                        this.getX() - 0.3 + Math.random() * 0.6,
                        this.getY() + Math.random() * 1.2,
                        this.getZ() - 0.3 + Math.random() * 0.6,
                        particleVelocity.x,
                        particleVelocity.y,
                        particleVelocity.z
                    );
            }
        }
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        this.goalSelector.addGoal(4, new LivingWard.DetonateGoal(this));
        this.goalSelector.addGoal(7, new LivingWard.BoltAttackGoal(this));
    }

    public void setAttacking(boolean attacking) {
        this.entityData.set(ATTACKING, attacking);
    }

    @Override
    protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(ATTACKING, false);
        builder.define(DETONATING, false);
    }

    public void onRemovedFromLevel() {
        if (this.level().isClientSide() && (Boolean)this.entityData.get(DETONATING)) {
            for (int i = 0; i < 150; i++) {
                this.level()
                    .addParticle(
                        new MAParticleType(ParticleInit.ARCANE_MAGELIGHT.get()),
                        this.getX(),
                        this.getY(),
                        this.getZ(),
                        -0.5 + Math.random(),
                        -0.5 + Math.random(),
                        -0.5 + Math.random()
                    );
            }
        }
    }

    @Override
    public IFaction getFaction() {
        return Factions.COUNCIL;
    }

    @Override
    public CompoundTag getPacketData() {
        return new CompoundTag();
    }

    @Override
    public void handlePacketData(CompoundTag nbt) {
    }

    @Override
    protected PlayState handleAnimState(AnimationState<? extends BaseFlyingFactionMob<?>> state) {
        return state.setAndContinue(RawAnimation.begin().thenLoop("animation.arcane_eye.idle"));
    }

    public static Builder getGlobalAttributes() {
        return Mob.createMobAttributes()
            .add(Attributes.MAX_HEALTH, 5.0)
            .add(Attributes.MOVEMENT_SPEED, 0.6F)
            .add(Attributes.ATTACK_DAMAGE, 6.0)
            .add(Attributes.ATTACK_SPEED, 40.0)
            .add(Attributes.ATTACK_KNOCKBACK, 0.0)
            .add(Attributes.FOLLOW_RANGE, 32.0)
            .add(Attributes.KNOCKBACK_RESISTANCE, 0.0);
    }

    public static boolean canSpawnPredicate(EntityType<? extends LivingWard> type, ServerLevelAccessor worldIn, MobSpawnType reason, BlockPos pos, RandomSource randomIn) {
        return !IFactionEnemy.canMnASpawn(worldIn, pos)
            ? false
            : worldIn.getDifficulty() != Difficulty.PEACEFUL && Monster.isDarkEnoughToSpawn(worldIn, pos, randomIn) && checkMobSpawnRules(type, worldIn, reason, pos, randomIn);
    }

    static class BoltAttackGoal extends Goal {
        private final LivingWard parentEntity;
        public int attackTimer;

        public BoltAttackGoal(LivingWard ward) {
            this.parentEntity = ward;
        }

        public boolean canUse() {
            return this.parentEntity.getTarget() != null;
        }

        public void start() {
            this.attackTimer = 0;
        }

        public void stop() {
            this.attackTimer = 0;
            this.parentEntity.setAttacking(false);
        }

        public boolean canContinueToUse() {
            return this.parentEntity.getTarget() != null && this.parentEntity.getTarget().isAlive() && this.attackTimer < 65;
        }

        public void tick() {
            LivingEntity livingentity = this.parentEntity.getTarget();
            if (livingentity != null) {
                if (livingentity.distanceToSqr(this.parentEntity) < 144.0 && this.parentEntity.getSensing().hasLineOfSight(livingentity)) {
                    this.attackTimer++;
                    if (this.attackTimer == 40) {
                        this.parentEntity.setAttacking(true);
                    }

                    if (this.attackTimer == 42) {
                        if (!this.parentEntity.isSilent()) {
                            this.parentEntity.playSound(SFX.Spell.Cast.ARCANE, 1.0F, (float)(0.9F + Math.random() * 0.2F));
                        }

                        boolean isMiss = Math.random() > 0.3F + this.parentEntity.getTier() * 0.5F;
                        Vec3 offset = new Vec3(0.0, 0.0, 0.0);
                        if (isMiss) {
                            offset = new Vec3(Math.random() - 0.5, Math.random() - 0.5, Math.random() - 0.5);
                        }

                        int color = -10545027;
                        ServerMessageDispatcher.sendParticleSpawn(
                            this.parentEntity.getX(),
                            this.parentEntity.getY(),
                            this.parentEntity.getZ(),
                            this.parentEntity.getTarget().getX() + offset.x(),
                            this.parentEntity.getTarget().getY() + this.parentEntity.getTarget().getEyeHeight() + offset.y(),
                            this.parentEntity.getTarget().getZ() + offset.z(),
                            color,
                            64.0F,
                            this.parentEntity.level().dimension(),
                            ParticleInit.LIGHTNING_BOLT.get()
                        );
                        if (!isMiss) {
                            if (this.parentEntity.getTarget().getEffect(Effects.holder(EffectInit.DAMPEN_MAGIC.get())) == null) {
                                this.parentEntity.getTarget().addEffect(new MobEffectInstance(Effects.holder(EffectInit.DAMPEN_MAGIC.get()), 100));
                            }

                            DamageSource damageType = DamageHelper.createSourcedType(
                                DamageTypes.MAGIC, this.parentEntity.level().registryAccess(), this.parentEntity
                            );
                            this.parentEntity.getTarget().hurt(damageType, 8.0F);
                            if (this.parentEntity.getTarget() instanceof Player playerTarget) {
                                Opt.of(PlayerMagicProvider.get(playerTarget))
                                    .ifPresent(m -> m.getCastingResource().consume(playerTarget, m.getCastingResource().getMaxAmount() * 0.05F));
                            }
                        }
                    } else if (this.attackTimer >= 62) {
                        this.parentEntity.setAttacking(false);
                    }
                } else if (this.attackTimer > 0) {
                    this.attackTimer--;
                }
            }
        }
    }

    static class DetonateGoal extends Goal {
        private final LivingWard parentEntity;
        private int updateCount = 0;

        public DetonateGoal(LivingWard ward) {
            this.parentEntity = ward;
        }

        public boolean canUse() {
            if (this.parentEntity.getTarget() != null && this.parentEntity.getTarget() instanceof Player) {
                boolean lowHealth = this.parentEntity.getHealth() < this.parentEntity.getHealth() * 0.35F;
                boolean targetTooClose = this.parentEntity.getTarget().distanceTo(this.parentEntity) <= 3.0F;
                return lowHealth || targetTooClose;
            } else {
                return false;
            }
        }

        public boolean canContinueToUse() {
            return this.parentEntity.getTarget() != null;
        }

        public void start() {
            this.parentEntity.entityData.set(LivingWard.DETONATING, true);
            this.parentEntity.disableFlyAway = true;
        }

        public void tick() {
            LivingEntity target = this.parentEntity.getTarget();
            if (target != null) {
                this.parentEntity.getMoveControl().setWantedPosition(target.getX(), target.getEyeY(), target.getZ(), 0.5);
                if (this.updateCount > 40) {
                    this.parentEntity
                        .level()
                        .getEntities(this.parentEntity, this.parentEntity.getBoundingBox().inflate(7.5), e -> {
                            if (e instanceof Player && e.isAlive()) {
                                IPlayerProgression progression = com.mna.port.capabilities.Opt.of(PlayerProgressionProvider.get((Player)e))
                                    .orElse(null);
                                return progression != null && progression.getAlliedFaction() != null && progression.getAlliedFaction() != Factions.COUNCIL;
                            } else {
                                return false;
                            }
                        })
                        .stream()
                        .map(e -> (Player)e)
                        .forEach(
                            p -> Opt.of(PlayerMagicProvider.get(p))
                                .ifPresent(m -> m.getCastingResource().consume(p, m.getCastingResource().getMaxAmount() * 0.5F))
                        );
                    this.parentEntity.remove(RemovalReason.KILLED);
                }

                this.updateCount++;
            }
        }
    }
}
