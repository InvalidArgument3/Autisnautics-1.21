package com.mna.entities.summon;

import com.mna.ManaAndArtifice;
import com.mna.api.entities.ISummonTargetPredicate;
import com.mna.api.particles.MAParticleType;
import com.mna.api.particles.ParticleInit;
import com.mna.entities.ai.RetaliateOnAttackGoal;
import com.mna.tools.SummonUtils;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.FlyingMob;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.ai.control.MoveControl.Operation;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.Goal.Flag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class InsectSwarm extends FlyingMob implements ISummonTargetPredicate {
    public InsectSwarm(EntityType<? extends FlyingMob> type, Level world) {
        super(type, world);
        this.moveControl = new InsectSwarm.MoveHelperController(this);
    }

    public void tick() {
        super.tick();
        if (!this.level().isClientSide()) {
            if (this.getTarget() != null && (this.getTarget().hasEffect(MobEffects.POISON) || !this.getTarget().isAlive())) {
                this.setTarget(null);
            }

            LivingEntity owner = SummonUtils.getSummoner(this);
            if (owner == null || !owner.isAlive()) {
                this.remove(RemovalReason.DISCARDED);
            }
        }
    }

    public boolean canBeCollidedWith() {
        return false;
    }

    protected void registerGoals() {
        this.goalSelector.addGoal(5, new InsectSwarm.SwarmFlyGoal(this));
        this.targetSelector.addGoal(1, new RetaliateOnAttackGoal(this));
    }

    public boolean canBeAffected(MobEffectInstance pPotioneffect) {
        return pPotioneffect.getEffect() != MobEffects.POISON && pPotioneffect.getEffect() != MobEffects.WITHER ? super.canBeAffected(pPotioneffect) : false;
    }

    public static Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 30.0).add(Attributes.ATTACK_DAMAGE, 1.0).add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    public boolean doHurtTarget(Entity pEntity) {
        if (pEntity instanceof LivingEntity) {
            ((LivingEntity)pEntity).addEffect(new MobEffectInstance(MobEffects.POISON, 120, 1));
        }

        return true;
    }

    public void spawnParticle() {
        if (!ManaAndArtifice.instance.proxy.isGamePaused()) {
            float height = this.getType().getHeight();
            float width = this.getType().getWidth();
            float offsetAvg = (height + width) / 2.0F;
            float halfOffsetAvg = offsetAvg / 2.0F;

            for (int i = 0; i < 2; i++) {
                Vec3 pos = new Vec3(
                    this.getX() - halfOffsetAvg + Math.random() * offsetAvg,
                    this.getY() + Math.random() * offsetAvg,
                    this.getZ() - halfOffsetAvg + Math.random() * offsetAvg
                );
                Vec3 vel = pos.subtract(this.position()).subtract(0.0, height * Math.random(), 0.0).normalize().scale(-0.05F);
                this.level()
                    .addParticle(
                        new MAParticleType(ParticleInit.BLUE_SPARKLE_VELOCITY.get()).setColor(69, 66, 30),
                        pos.x,
                        pos.y,
                        pos.z,
                        vel.x,
                        vel.y,
                        vel.z
                    );
            }
        }
    }

    @Override
    public boolean shouldSummonTarget(Entity candidate, boolean isFriendly) {
        return !isFriendly && candidate instanceof LivingEntity
            ? ((LivingEntity)candidate).canBeAffected(new MobEffectInstance(MobEffects.POISON)) && !((LivingEntity)candidate).hasEffect(MobEffects.POISON)
            : false;
    }

    static class MoveHelperController extends MoveControl {
        private final InsectSwarm parentEntity;
        private int courseChangeCooldown;

        public MoveHelperController(InsectSwarm parent) {
            super(parent);
            this.parentEntity = parent;
        }

        public void tick() {
            if (this.operation == Operation.MOVE_TO && this.courseChangeCooldown-- <= 0) {
                this.courseChangeCooldown = this.courseChangeCooldown + this.parentEntity.getRandom().nextInt(5) + 2;
                Vec3 vector3d = new Vec3(
                    this.wantedX - this.parentEntity.getX(), this.wantedY - this.parentEntity.getY(), this.wantedZ - this.parentEntity.getZ()
                );
                double d0 = vector3d.length();
                vector3d = vector3d.normalize();
                if (this.isCollided(vector3d, Mth.ceil(d0))) {
                    this.parentEntity.setDeltaMovement(this.parentEntity.getDeltaMovement().add(vector3d.scale(0.1)));
                } else {
                    this.operation = Operation.WAIT;
                }
            }
        }

        private boolean isCollided(Vec3 p_220673_1_, int p_220673_2_) {
            AABB axisalignedbb = this.parentEntity.getBoundingBox();

            for (int i = 1; i < p_220673_2_; i++) {
                axisalignedbb = axisalignedbb.move(p_220673_1_);
                if (!this.parentEntity.level().noCollision(this.parentEntity, axisalignedbb)) {
                    return false;
                }
            }

            return true;
        }
    }

    static class SwarmFlyGoal extends Goal {
        private final InsectSwarm parentEntity;

        public SwarmFlyGoal(InsectSwarm pixie) {
            this.parentEntity = pixie;
            this.setFlags(EnumSet.of(Flag.MOVE));
        }

        public boolean canUse() {
            MoveControl movementcontroller = this.parentEntity.getMoveControl();
            if (!movementcontroller.hasWanted()) {
                return true;
            } else if (this.parentEntity.getTarget() == null) {
                double d0 = movementcontroller.getWantedX() - this.parentEntity.getX();
                double d1 = movementcontroller.getWantedY() - this.parentEntity.getY();
                double d2 = movementcontroller.getWantedZ() - this.parentEntity.getZ();
                double d3 = d0 * d0 + d1 * d1 + d2 * d2;
                return d3 < 4.0 || d3 > 3600.0;
            } else {
                double dist = this.parentEntity.getTarget().distanceToSqr(this.parentEntity);
                return !this.parentEntity.getSensing().hasLineOfSight(this.parentEntity.getTarget()) || dist > 25.0 || dist < 4.0;
            }
        }

        public boolean canContinueToUse() {
            return false;
        }

        public void start() {
            if (this.parentEntity.getTarget() == null) {
                boolean setRandom = true;
                if (SummonUtils.isSummon(this.parentEntity)) {
                    LivingEntity summoner = SummonUtils.getSummoner(this.parentEntity);
                    if (summoner != null && summoner.distanceTo(this.parentEntity) > 16.0F) {
                        setRandom = false;
                        this.parentEntity
                            .getMoveControl()
                            .setWantedPosition(summoner.getX(), summoner.getEyeY(), summoner.getZ(), this.parentEntity.getAttributeValue(Attributes.MOVEMENT_SPEED));
                    }
                }

                if (setRandom) {
                    RandomSource random = this.parentEntity.getRandom();
                    double d0 = this.parentEntity.getX() + (random.nextFloat() * 2.0F - 1.0F) * 16.0F;
                    double d1 = this.parentEntity.getY() + (random.nextFloat() * 2.0F - 1.0F) * 16.0F;
                    double d2 = this.parentEntity.getZ() + (random.nextFloat() * 2.0F - 1.0F) * 16.0F;
                    int count = 0;
                    int y = (int)d1;
                    boolean ground = false;

                    while (count < 16) {
                        BlockPos bpTestPos = BlockPos.containing(d0, y, d2);
                        if (this.parentEntity.level().isEmptyBlock(bpTestPos)) {
                            count++;
                            y--;
                        } else {
                            if (!this.parentEntity.level().isWaterAt(bpTestPos)) {
                                ground = true;
                                break;
                            }

                            count++;
                            y++;
                            ground = true;
                        }
                    }

                    if (!ground) {
                        d1 -= 16.0;
                    }

                    this.parentEntity.getMoveControl().setWantedPosition(d0, d1, d2, 1.0);
                }
            } else {
                Vec3 target = this.parentEntity.getTarget().getEyePosition();
                this.parentEntity.getMoveControl().setWantedPosition(target.x, target.y, target.z, 1.0);
            }
        }
    }
}
