package com.mna.entities.faction;

import com.mna.api.ManaAndArtificeMod;
import com.mna.api.entities.IFactionEnemy;
import com.mna.api.entities.ISpellInteractibleEntity;
import com.mna.api.faction.IFaction;
import com.mna.api.sound.SFX;
import com.mna.api.spells.base.ISpellDefinition;
import com.mna.api.spells.targeting.SpellSource;
import com.mna.api.timing.DelayedEventQueue;
import com.mna.api.timing.TimedDelayedEvent;
import com.mna.entities.EntityInit;
import com.mna.entities.ai.FactionTierWrapperGoal;
import com.mna.entities.faction.base.BaseFactionMob;
import com.mna.factions.Factions;
import com.mna.network.ServerMessageDispatcher;
import com.mna.tools.ProjectileHelper;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.Goal.Flag;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForgeMod;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.animation.PlayState;
import net.neoforged.neoforge.common.NeoForgeMod;

public class Barkling extends BaseFactionMob<Barkling> implements ISpellInteractibleEntity<Barkling> {
    private static final String INSTRUCTION_DAMAGE = "damage";
    private static final String ACTION_MELEE = "melee";
    private static final String ACTION_PARRY = "parry";
    private static final int PARRY_CD_T1 = 40;
    private static final int PARRY_CD_T2 = 20;
    private int parryCooldown = 0;
    private boolean isActing = false;
    private boolean isMeleeAttacking = false;
    private boolean isParrying = false;

    public Barkling(EntityType<? extends Barkling> type, Level worldIn) {
        super(type, worldIn);
    }

    public Barkling(Level worldIn) {
        this(EntityInit.BARKLING.get(), worldIn);
    }

    @Override
    protected PlayState handleAnimState(AnimationState<? extends BaseFactionMob<?>> state) {
        RawAnimation builder = RawAnimation.begin();
        if (this.isActing) {
            if (this.isParrying) {
                builder.thenPlay("animation.barkling.parry");
            } else if (this.swingingArm == InteractionHand.MAIN_HAND) {
                builder.thenPlay("animation.barkling.attack_1");
            } else {
                builder.thenPlay("animation.barkling.attack_2");
            }
        }

        if (this.getDeltaMovement().add(0.0, -this.getDeltaMovement().y, 0.0).length() > 0.02F) {
            if (this.getTarget() != null) {
                builder.thenLoop("animation.barkling.walk_hasTarget");
            } else {
                builder.thenLoop("animation.barkling.walk_noTarget");
            }
        } else if (this.getTarget() != null) {
            builder.thenLoop("animation.barkling.idle_hasTarget");
        } else {
            builder.thenLoop("animation.barkling.idle_noTarget");
        }

        return state.setAndContinue(builder);
    }

    @Override
    public void tick() {
        super.tick();
        this.parryCooldown--;
    }

    @Override
    public IFaction getFaction() {
        return Factions.FEY;
    }

    public void setTarget(LivingEntity pLivingEntity) {
        if (this.getTarget() != pLivingEntity) {
            super.setTarget(pLivingEntity);
            if (!this.level().isClientSide()) {
                ServerMessageDispatcher.sendEntityStateMessage(this);
            }
        }
    }

    public void swing(InteractionHand p_226292_1_, boolean p_226292_2_) {
        if (!this.isActing) {
            DelayedEventQueue.pushEvent(this.level(), new TimedDelayedEvent<>("resetattack", 20, "melee", this::handleDelayCallback));
            this.isActing = true;
            this.isMeleeAttacking = true;
            ServerMessageDispatcher.sendEntityStateMessage(this);
            this.playSound(SFX.Entity.Generic.WOOSH, 1.0F, (float)(0.9 + Math.random() * 0.2));
        }
    }

    public boolean doHurtTarget(Entity entityIn) {
        if (!this.isMeleeAttacking) {
            return true;
        }

        DelayedEventQueue.pushEvent(this.level(), new TimedDelayedEvent<>("damage", 10, entityIn, this::handleDelayCallback));
        this.isMeleeAttacking = false;
        return true;
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new FactionTierWrapperGoal(1, this, new Barkling.ParryGoal()));
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, this.getAttributeValue(Attributes.MOVEMENT_SPEED) * 1.5, false));
        this.goalSelector.addGoal(5, new RandomStrollGoal(this, 0.35F));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, this::factionTargetPlayerPredicate));
        this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Mob.class, 10, true, false, this::factionTargetHelpPredicate));
        this.targetSelector
            .addGoal(
                4,
                new NearestAttackableTargetGoal<>(
                    this, Mob.class, 10, true, false, e -> e instanceof IFactionEnemy && ((IFactionEnemy)e).getFaction() != this.getFaction()
                )
            );
    }

    public SoundEvent getAmbientSound() {
        return SoundEvents.CHORUS_FLOWER_DEATH;
    }

    protected SoundEvent getDeathSound() {
        return SoundEvents.AXE_STRIP;
    }

    protected SoundEvent getHurtSound(DamageSource damageSourceIn) {
        return SoundEvents.WOOD_PLACE;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (this.isParrying) {
            Entity e = source.getDirectEntity();
            if (source.is(DamageTypes.MOB_PROJECTILE) && e instanceof Projectile) {
                ProjectileHelper.ReflectProjectile(this, (Projectile)e, this.getTier() >= 1, (float)e.getDeltaMovement().length());
                return false;
            }
        }

        if (source.is(DamageTypes.DROWN)) {
            return false;
        }

        if (source.is(DamageTypes.IN_FIRE) || source.is(DamageTypes.ON_FIRE)) {
            amount *= 2.0F;
        }

        return super.hurt(source, amount);
    }

    public boolean damageEntity(Entity entityIn) {
        if (this.getTarget() == null) {
            return false;
        }

        double dist = this.distanceToSqr(this.getTarget());
        if (dist > 9.0) {
            return false;
        }

        float f = (float)this.getAttributeValue(Attributes.ATTACK_DAMAGE);
        float f1 = (float)this.getAttributeValue(Attributes.ATTACK_KNOCKBACK);
        if (entityIn instanceof LivingEntity) {
            if (this.level() instanceof net.minecraft.server.level.ServerLevel _sl) { f = EnchantmentHelper.modifyDamage(_sl, this.getMainHandItem(), entityIn, this.damageSources().mobAttack(this), f); }
            if (this.level() instanceof net.minecraft.server.level.ServerLevel _sl) { f1 = EnchantmentHelper.modifyKnockback(_sl, this.getMainHandItem(), entityIn, this.damageSources().mobAttack(this), f1); }
        }

        int i = EnchantmentHelper.getEnchantmentLevel(this.level().registryAccess().holderOrThrow(net.minecraft.world.item.enchantment.Enchantments.FIRE_ASPECT), this);
        if (i > 0) {
            entityIn.igniteForSeconds(i * 4);
        }

        boolean flag = entityIn.hurt(this.damageSources().mobAttack(this), f);
        if (flag) {
            if (f1 > 0.0F && entityIn instanceof LivingEntity) {
                ((LivingEntity)entityIn)
                    .knockback(
                        f1 * 0.5F, Mth.sin(this.getYRot() * (float) (Math.PI / 180.0)), -Mth.cos(this.getYRot() * (float) (Math.PI / 180.0))
                    );
                this.setDeltaMovement(this.getDeltaMovement().multiply(0.6, 1.0, 0.6));
            }

            if (this.level() instanceof net.minecraft.server.level.ServerLevel _sl) { EnchantmentHelper.doPostAttackEffects(_sl, entityIn, this.damageSources().mobAttack(this)); }
            this.setLastHurtMob(entityIn);
            if (this.random.nextFloat() < 0.2F && entityIn instanceof Mob) {
                ((Mob)entityIn).setTarget(this);
            }
        }

        return flag;
    }

    public static Builder getGlobalAttributes() {
        return Mob.createMobAttributes()
            .add(Attributes.MAX_HEALTH, 10.0)
            .add(Attributes.MOVEMENT_SPEED, 0.45F)
            .add(NeoForgeMod.SWIM_SPEED, 0.6F)
            .add(Attributes.ATTACK_DAMAGE, 6.0)
            .add(Attributes.ATTACK_SPEED, 40.0)
            .add(Attributes.ATTACK_KNOCKBACK, 1.0)
            .add(Attributes.FOLLOW_RANGE, 32.0)
            .add(Attributes.KNOCKBACK_RESISTANCE, 0.9);
    }

    private void handleDelayCallback(String identifier, Entity entity) {
        if (!this.level().isClientSide() && this.isAlive()) {
            switch (identifier) {
                case "damage":
                    this.damageEntity(entity);
            }
        }
    }

    private void handleDelayCallback(String identifier, String data) {
        if (!this.level().isClientSide()) {
            switch (data) {
                case "melee":
                    this.isMeleeAttacking = false;
                    break;
                case "parry":
                    this.parryCooldown = this.getTier() == 1 ? 40 : 20;
                    this.isParrying = false;
            }

            this.isActing = this.isMeleeAttacking || this.isParrying;
            ServerMessageDispatcher.sendEntityStateMessage(this);
        }
    }

    @Override
    public CompoundTag getPacketData() {
        CompoundTag nbt = new CompoundTag();
        nbt.putBoolean("attacking", this.isActing);
        nbt.putBoolean("parrying", this.isParrying);
        nbt.putInt("target", this.getTarget() == null ? -1 : this.getTarget().getId());
        return nbt;
    }

    @Override
    public void handlePacketData(CompoundTag nbt) {
        this.isActing = nbt.getBoolean("attacking");
        this.isParrying = nbt.getBoolean("parrying");
        int targetId = nbt.getInt("target");
        if (targetId == -1) {
            this.setTarget(null);
        }

        Entity e = this.level().getEntity(targetId);
        if (e instanceof LivingEntity) {
            this.setTarget((LivingEntity)e);
        }
    }

    @Override
    public boolean onShapeTarget(ISpellDefinition spell, SpellSource source) {
        if (!this.isParrying) {
            return false;
        }

        Vec3 fwd = Vec3.directionFromRotation(this.getRotationVector());
        return ManaAndArtificeMod.getSpellHelper().reflectSpell(this.level(), this, spell, source, this.position(), fwd, true);
    }

    public class ParryGoal extends Goal {
        private Entity dodgeEntity;

        public ParryGoal() {
            this.setFlags(EnumSet.of(Flag.JUMP, Flag.MOVE));
        }

        public boolean isInterruptable() {
            return false;
        }

        public boolean canUse() {
            if (Barkling.this.parryCooldown > 0) {
                return false;
            }

            Vec3 rt_startVec = Barkling.this.position();
            Vec3 thisFwd = Vec3.directionFromRotation(Barkling.this.getRotationVector());
            Vec3 rt_endVec = rt_startVec.add(thisFwd.scale(10.0));
            List<Entity> potentials = Barkling.this.level()
                .getEntities(Barkling.this, Barkling.this.getBoundingBox().inflate(10.0))
                .stream()
                .filter(e -> e instanceof Projectile && !e.onGround())
                .filter(e -> {
                    AABB axisalignedbb = e.getBoundingBox().inflate(5.0);
                    Optional<Vec3> optional = axisalignedbb.clip(rt_startVec, rt_endVec);
                    return optional.isPresent();
                })
                .collect(Collectors.toList());
            if (potentials.size() == 0) {
                return false;
            }

            potentials.sort(new Comparator<Entity>() {
                public int compare(Entity o1, Entity o2) {
                    Double d1 = o1.distanceToSqr(Barkling.this);
                    Double d2 = o2.distanceToSqr(Barkling.this);
                    return d1.compareTo(d2);
                }
            });
            this.dodgeEntity = potentials.get(0);
            return true;
        }

        public void start() {
            Barkling.this.getNavigation().stop();
            Barkling.this.isParrying = true;
            Barkling.this.isActing = true;
            Barkling.this.getLookControl().setLookAt(this.dodgeEntity, 30.0F, 30.0F);
            DelayedEventQueue.pushEvent(Barkling.this.level(), new TimedDelayedEvent<>("resetattack", 70, "parry", Barkling.this::handleDelayCallback));
            ServerMessageDispatcher.sendEntityStateMessage(Barkling.this);
        }

        public void tick() {
            Barkling.this.getLookControl().setLookAt(this.dodgeEntity, 30.0F, 30.0F);
        }

        public boolean canContinueToUse() {
            return Barkling.this.isParrying;
        }

        protected EntityHitResult rayTraceEntity(Vec3 startVec, Vec3 endVec, float size, Entity searchEntity) {
            return ProjectileUtil.getEntityHitResult(
                Barkling.this.level(), Barkling.this, startVec, endVec, Barkling.this.getBoundingBox().inflate(size), entity -> searchEntity == entity
            );
        }
    }
}
