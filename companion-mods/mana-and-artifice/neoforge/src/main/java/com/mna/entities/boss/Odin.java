package com.mna.entities.boss;

import com.mna.advancements.CustomAdvancementTriggers;
import com.mna.api.entities.DamageHelper;
import com.mna.api.particles.MAParticleType;
import com.mna.api.particles.ParticleInit;
import com.mna.api.sound.SFX;
import com.mna.api.spells.attributes.Attribute;
import com.mna.api.spells.collections.Components;
import com.mna.api.spells.collections.Shapes;
import com.mna.api.timing.DelayedEventQueue;
import com.mna.api.timing.TimedDelayedEvent;
import com.mna.effects.EffectInit;
import com.mna.entities.EntityInit;
import com.mna.entities.boss.attacks.ThrownAllfatherAxe;
import com.mna.entities.boss.effects.Bifrost;
import com.mna.items.ItemInit;
import com.mna.particles.types.movers.ParticleOrbitMover;
import com.mna.spells.crafting.SpellRecipe;
import java.util.EnumSet;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stat;
import net.minecraft.stats.Stats;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.BossEvent.BossBarColor;
import net.minecraft.world.BossEvent.BossBarOverlay;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.Goal.Flag;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.common.ItemAbilities;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.animation.keyframe.event.SoundKeyframeEvent;
import software.bernie.geckolib.animation.PlayState;
import net.minecraft.core.registries.BuiltInRegistries;
import net.neoforged.neoforge.common.NeoForgeMod;
import com.mna.port.Effects;
import com.mna.port.ItemHelper;

public class Odin extends BossMonster<Odin> {
    private final ServerBossEvent bossEvent = (ServerBossEvent)new ServerBossEvent(this.getDisplayName(), BossBarColor.PURPLE, BossBarOverlay.NOTCHED_20)
        .setDarkenScreen(true);
    private static final EntityDataAccessor<Byte> DATA_AXE_SLOT = SynchedEntityData.defineId(BossMonster.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Boolean> ENRAGED = SynchedEntityData.defineId(BossMonster.class, EntityDataSerializers.BOOLEAN);
    protected static final TargetingConditions TARGETING_CONDITIONS_SNOWBLIND = TargetingConditions.forCombat().range(40.0).selector(LIVING_ENTITY_SELECTOR);
    public static final byte AXE_SLOT_BACK = 0;
    public static final byte AXE_SLOT_HAND = 1;
    public static final byte AXE_SLOT_THROW = 2;
    private static final int ACTION_FROST_SPELL = 2;
    private static final int ACTION_LIGHTNING_SPELL = 4;
    private static final int ACTION_THROW_AXE = 8;
    private static final int ACTION_ENRAGE = 16;
    private static final int ACTION_OFFER = 32;
    private static final int ACTION_LEAVE = 64;
    private static final int ACTION_WRATH = 128;
    private static final int ACTION_SMITE = 256;

    public Odin(EntityType<? extends Monster> p_i48553_1_, Level p_i48553_2_) {
        super(p_i48553_1_, p_i48553_2_);
    }

    public Odin(Level world) {
        this(EntityInit.ODIN.get(), world);
    }

    public static Builder getGlobalAttributes() {
        return Monster.createMonsterAttributes()
            .add(Attributes.MAX_HEALTH, 850.0)
            .add(Attributes.MOVEMENT_SPEED, 0.6F)
            .add(Attributes.FOLLOW_RANGE, 40.0)
            .add(Attributes.ARMOR, 20.0)
            .add(Attributes.ATTACK_DAMAGE, 15.0)
            .add(Attributes.KNOCKBACK_RESISTANCE, 0.75);
    }

    public float maxUpStep() {
        return 1.6F;
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide()) {
            this.level()
                .getNearbyPlayers(TARGETING_CONDITIONS_SNOWBLIND, this, this.getBoundingBox().inflate(40.0))
                .forEach(p -> p.addEffect(new MobEffectInstance(Effects.holder(EffectInit.SNOWBLIND.get()), 100, 0)));
            BlockPos search = this.blockPosition().below();

            for (int i = -2; i <= 2; i++) {
                for (int j = -2; j <= 2; j++) {
                    BlockPos offset = search.offset(i, 0, j);
                    BlockState belowState = this.level().getBlockState(offset);
                    if (belowState.is(Blocks.WATER)) {
                        this.level().setBlock(offset, Blocks.FROSTED_ICE.defaultBlockState(), 3);
                    } else if (belowState.is(Blocks.LAVA)) {
                        this.level().setBlock(offset, Blocks.COBBLESTONE.defaultBlockState(), 3);
                    }
                }
            }
        }
    }

    @Override
    protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_AXE_SLOT, (byte)0);
        builder.define(ENRAGED, false);
    }

    public byte getAxeSlot() {
        return (Byte)this.entityData.get(DATA_AXE_SLOT);
    }

    public void setAxeSlot(byte slot) {
        this.entityData.set(DATA_AXE_SLOT, slot);
    }

    @Override
    protected ServerBossEvent getBossEvent() {
        return this.bossEvent;
    }

    @Override
    protected PlayState handleAnimState(AnimationState<? extends BossMonster<?>> state) {
        if (this.getInvulnerableTicks() > 0) {
            return state.setAndContinue(RawAnimation.begin().thenPlay("animation.odin.summon"));
        } else if (this.flagSet(32)) {
            return state.setAndContinue(RawAnimation.begin().thenLoop("animation.odin.offerAxe"));
        } else if (this.flagSet(64)) {
            return state.setAndContinue(RawAnimation.begin().thenLoop("animation.odin.bifrostLeave"));
        } else if (!this.flagSet(1)) {
            return this.getDeltaMovement().add(0.0, -this.getDeltaMovement().y, 0.0).length() > 0.02F
                ? state.setAndContinue(RawAnimation.begin().thenLoop("animation.odin.walk"))
                : state.setAndContinue(RawAnimation.begin().thenLoop("animation.odin.idle"));
        } else if (this.flagSet(4) || this.flagSet(8)) {
            return state.setAndContinue(RawAnimation.begin().thenPlay("animation.odin.axeThrow"));
        } else if (this.flagSet(2) || this.flagSet(4)) {
            return state.setAndContinue(RawAnimation.begin().thenPlay("animation.odin.spellCast"));
        } else if (this.flagSet(16)) {
            return state.setAndContinue(RawAnimation.begin().thenPlay("animation.odin.axeImbue"));
        } else {
            return this.flagSet(128)
                ? state.setAndContinue(RawAnimation.begin().thenLoop("animation.odin.axeImbue"))
                : state.setAndContinue(RawAnimation.begin().thenPlay("animation.odin.axeHit"));
        }
    }

    @Override
    public void setupSpawn() {
        this.setInvulnerableTicks(110);
        this.setHealth(this.getMaxHealth() / 3.0F);
    }

    @Override
    protected void customServerAiStep() {
        if (this.getInvulnerableTicks() > 0) {
            int j1 = this.getInvulnerableTicks() - 1;
            if (j1 <= 0) {
                this.heal(this.getMaxHealth());
            }

            this.setInvulnerableTicks(j1);
            if (this.tickCount % 10 == 0) {
                this.heal(50.0F);
            }

            if (j1 == 11) {
                this.setAxeSlot((byte)1);
            }
        }

        super.customServerAiStep();
    }

    public boolean doHurtTarget(Entity entityIn) {
        if (!this.flagSet(1) && !this.isOnCooldown(1) && (Byte)this.entityData.get(DATA_AXE_SLOT) != 2) {
            DelayedEventQueue.pushEvent(this.level(), new TimedDelayedEvent<>("", 14, entityIn, this::handleDelayCallback));
            DelayedEventQueue.pushEvent(this.level(), new TimedDelayedEvent<>("resetattack", 18, "", this::handleDelayCallback));
            this.setState(1);
            return true;
        } else {
            return true;
        }
    }

    @Override
    protected void spawnParticles() {
        if (this.flagSet(16)) {
            for (int i = 0; i < 20; i++) {
                this.level()
                    .addParticle(
                        new MAParticleType(ParticleInit.FROST.get())
                            .setMover(new ParticleOrbitMover(this.getX(), this.getY() + 3.0, this.getZ(), 0.1F, -0.01F, 1.0)),
                        this.getX(),
                        this.getY() + 3.0,
                        this.getZ(),
                        0.0,
                        0.0,
                        0.0
                    );
            }
        }

        if ((Boolean)this.entityData.get(ENRAGED)) {
            for (int i = 0; i < 4; i++) {
                this.level()
                    .addParticle(
                        new MAParticleType(ParticleInit.FROST.get())
                            .setMover(new ParticleOrbitMover(this.getX(), this.getY() + 0.25, this.getZ(), 0.5, 0.065F, 0.8F)),
                        this.getX(),
                        this.getY() + 0.25,
                        this.getZ(),
                        0.0,
                        0.0,
                        0.0
                    );
            }
        }
    }

    @Override
    public boolean hurt(DamageSource type, float amount) {
        if (this.flagSet(32)) {
            return false;
        }

        if (this.flagSet(64)) {
            return false;
        }

        if ((Boolean)this.entityData.get(ENRAGED)) {
            amount *= 0.4F;
        }

        return super.hurt(type, amount);
    }

    @Override
    public void die(DamageSource type) {
        this.setHealth(1.0F);
        this.heal(300.0F);
        if (type.getEntity() instanceof Player) {
            this.setOfferingAxe();
        } else {
            this.setLeaving();
        }
    }

    public InteractionResult interactAt(Player player, Vec3 vector, InteractionHand hand) {
        if (this.flagSet(32)) {
            this.giveAxe(player);
            this.setLeaving();
            return InteractionResult.SUCCESS;
        } else {
            return InteractionResult.PASS;
        }
    }

    @Override
    public ResourceLocation getArenaStructureID() {
        return null;
    }

    @Override
    public int getArenaStructureSegment() {
        return -1;
    }

    public boolean damageEntity(Entity entityIn) {
        float f = (float)this.getAttributeValue(Attributes.ATTACK_DAMAGE);
        float f1 = (float)this.getAttributeValue(Attributes.ATTACK_KNOCKBACK);
        boolean flag = entityIn.hurt(
            this.entityData.get(ENRAGED)
                ? DamageHelper.createSourcedType(DamageHelper.FROST, this.level().registryAccess(), this)
                : this.damageSources().mobAttack(this),
            f
        );
        if (flag) {
            if (f1 > 0.0F && entityIn instanceof LivingEntity) {
                ((LivingEntity)entityIn)
                    .knockback(
                        f1 * 0.5F, Mth.sin(this.getYRot() * (float) (Math.PI / 180.0)), -Mth.cos(this.getYRot() * (float) (Math.PI / 180.0))
                    );
                this.setDeltaMovement(this.getDeltaMovement().multiply(0.6, 1.0, 0.6));
            }

            if (entityIn instanceof Player playerentity) {
                this.maybeDisableShield(playerentity, playerentity.isUsingItem() ? playerentity.getUseItem() : ItemStack.EMPTY);
            }

            this.setLastHurtMob(entityIn);
            if (this.random.nextFloat() < 0.4F && entityIn instanceof Mob) {
                ((Mob)entityIn).setTarget(this);
            }
        }

        return flag;
    }

    private void maybeDisableShield(Player player, ItemStack playerItem) {
        if (!playerItem.isEmpty() && playerItem.getItem().canPerformAction(playerItem, ItemAbilities.SHIELD_BLOCK)) {
            float f = 0.25F + EnchantmentHelper.getEnchantmentLevel(this.level().registryAccess().holderOrThrow(net.minecraft.world.item.enchantment.Enchantments.EFFICIENCY), this) * 0.05F;
            if (this.random.nextFloat() < f) {
                player.getCooldowns().addCooldown(Items.SHIELD, 100);
                this.level().broadcastEntityEvent(player, (byte)30);
            }
        }
    }

    public void hideAxe() {
        this.entityData.set(DATA_AXE_SLOT, (byte)2);
    }

    public void showAxe() {
        this.entityData.set(DATA_AXE_SLOT, (byte)1);
    }

    private void setOfferingAxe() {
        if (!this.level().isClientSide()) {
            this.clearState();
            this.setState(32);
            this.hideBossBar();
            if (!this.level().isClientSide()) {
                this.threat.forEach((entityID, threat) -> {
                    if (this.level().getEntity(entityID) instanceof ServerPlayer player) {
                        player.sendSystemMessage(Component.translatable("entity.mna.odin.defeated"));
                        Stat<EntityType<?>> stat = Stats.ENTITY_KILLED.get(this.getType());
                        player.awardStat(stat);
                        int totalKills = player.getStats().getValue(stat);
                        ResourceLocation typeName = BuiltInRegistries.ENTITY_TYPE.getKey(this.getType());
                        CustomAdvancementTriggers.DEFEAT_BOSS.trigger(player, typeName, totalKills);
                    }
                });
            }
        }
    }

    @Override
    public void setTarget(LivingEntity target) {
        this.threat.initializeThreat(target);
        super.setTarget(target);
    }

    private void setLeaving() {
        if (!this.level().isClientSide()) {
            this.clearState();
            this.setState(64);
            this.setAxeSlot((byte)2);
            Bifrost bifrost = new Bifrost(this.level(), this.position().add(0.0, 10.0, 0.0));
            bifrost.setNoSummon();
            this.level().addFreshEntity(bifrost);
            DelayedEventQueue.pushEvent(this.level(), new TimedDelayedEvent<>("leave", 130, "leave", this::handleDelayCallback));
        }
    }

    private void giveAxe(Player player) {
        if (!this.level().isClientSide()) {
            ItemStack reward = new ItemStack(ItemInit.ALLFATHER_AXE.get());
            if (!player.addItem(reward)) {
                player.drop(reward, false, false);
            }
        }
    }

    private void handleDelayCallback(String id, Entity e) {
        if (this.flagSet(1)) {
            if (this.flagSet(16)) {
                this.entityData.set(ENRAGED, true);
                this.playSound(SFX.Entity.Odin.ENRAGE, 1.0F, 1.0F);
            } else {
                this.damageEntity(e);
                this.playSound(SFX.Entity.Odin.ATTACK, 1.0F, (float)(0.6 + Math.random() * 0.8));
            }
        }
    }

    private void handleDelayCallback(String id, String command) {
        if (command == "leave") {
            this.remove(RemovalReason.DISCARDED);
        } else {
            if (this.flagSet(16)) {
                this.clearState(16);
            }

            if (this.flagSet(8)) {
                this.clearState(8);
            }

            this.clearState(1);
            this.setCooldown(1, this.entityData.get(ENRAGED) ? 10 : 20);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag nbt) {
        super.readAdditionalSaveData(nbt);
        if (nbt.contains("axe_slot")) {
            this.setAxeSlot(nbt.getByte("axe_slot"));
        }

        this.setState(0);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag nbt) {
        super.addAdditionalSaveData(nbt);
        nbt.putByte("axe_slot", this.getAxeSlot());
    }

    protected void registerGoals() {
        SpellRecipe frost = new SpellRecipe();
        frost.setShape(Shapes.PROJECTILE).addComponent(Components.FROST_DAMAGE).addComponent(Components.SLOW);
        frost.changeShapeAttributeValue(Attribute.SPEED, 1.75F);
        frost.changeShapeAttributeValue(Attribute.RADIUS, 1.75F);
        frost.changeComponentAttributeValue(0, Attribute.DAMAGE, 20.0F);
        frost.changeComponentAttributeValue(0, Attribute.DURATION, 7.0F);
        frost.changeComponentAttributeValue(1, Attribute.MAGNITUDE, 2.0F);
        SpellRecipe lightning = new SpellRecipe();
        lightning.setShape(Shapes.PROJECTILE).addComponent(Components.LIGHTNING_DAMAGE).addComponent(Components.GRAVITY_WELL);
        lightning.changeShapeAttributeValue(Attribute.SPEED, 1.75F);
        lightning.changeShapeAttributeValue(Attribute.RADIUS, 1.75F);
        lightning.changeComponentAttributeValue(0, Attribute.DAMAGE, 20.0F);
        lightning.changeComponentAttributeValue(1, Attribute.DURATION, 10.0F);
        SpellRecipe wrath = new SpellRecipe();
        wrath.setShape(Shapes.WRATH)
            .addComponent(Components.FRAILTY)
            .addComponent(Components.LIGHTNING_DAMAGE)
            .addComponent(Components.GRAVITY_WELL)
            .addComponent(Components.PULL)
            .addComponent(Components.ICE_SPIKE);
        wrath.changeShapeAttributeValue(Attribute.DURATION, 5.0F);
        wrath.changeShapeAttributeValue(Attribute.WIDTH, 15.0F);
        wrath.changeShapeAttributeValue(Attribute.HEIGHT, 15.0F);
        wrath.changeShapeAttributeValue(Attribute.RADIUS, 3.0F);
        wrath.changeComponentAttributeValue(0, Attribute.DURATION, 30.0F);
        wrath.changeComponentAttributeValue(1, Attribute.DAMAGE, 20.0F);
        wrath.changeComponentAttributeValue(1, Attribute.LESSER_MAGNITUDE, 100.0F);
        wrath.changeComponentAttributeValue(1, Attribute.RADIUS, 5.0F);
        wrath.changeComponentAttributeValue(2, Attribute.DURATION, 10.0F);
        wrath.changeComponentAttributeValue(3, Attribute.SPEED, 3.0F);
        wrath.changeComponentAttributeValue(4, Attribute.DAMAGE, 20.0F);
        SpellRecipe smite = new SpellRecipe();
        smite.setShape(Shapes.SMITE)
            .addComponent(Components.LIGHTNING_DAMAGE)
            .addComponent(Components.GRAVITY_WELL)
            .addComponent(Components.PULL)
            .addComponent(Components.ICE_SPIKE);
        smite.changeShapeAttributeValue(Attribute.HEIGHT, 15.0F);
        smite.changeShapeAttributeValue(Attribute.RANGE, 32.0F);
        smite.changeShapeAttributeValue(Attribute.RADIUS, 3.0F);
        wrath.changeComponentAttributeValue(0, Attribute.DAMAGE, 20.0F);
        wrath.changeComponentAttributeValue(0, Attribute.LESSER_MAGNITUDE, 100.0F);
        wrath.changeComponentAttributeValue(0, Attribute.RADIUS, 5.0F);
        wrath.changeComponentAttributeValue(1, Attribute.DURATION, 10.0F);
        wrath.changeComponentAttributeValue(2, Attribute.SPEED, 3.0F);
        wrath.changeComponentAttributeValue(3, Attribute.DAMAGE, 20.0F);
        this.goalSelector.addGoal(0, new BossMonster.DoNothingGoal());
        this.goalSelector.addGoal(0, new BossMonster.DoNothingGoal(32));
        this.goalSelector.addGoal(0, new BossMonster.DoNothingGoal(64));
        this.goalSelector.addGoal(1, new Odin.Enrage());
        this.goalSelector.addGoal(1, new FloatGoal(this));
        this.goalSelector.addGoal(2, new BossMonster.CastSpellAtTargetGoal(wrath.createAsSpell(), 0.35F, 1200, 16.0F, 0.0F, false, 128, 12, 120, () -> {
            this.setState(1);
            this.setState(128);
        }, () -> {
            this.clearState(1);
            this.setCooldown(1, this.entityData.get(ENRAGED) ? 10 : 20);
        }, null).setUsePredicate(b -> (Boolean)this.entityData.get(ENRAGED)).setChannelTime(100));
        this.goalSelector.addGoal(3, new BossMonster.CastSpellAtTargetGoal(frost.createAsSpell(), 0.35F, 200, 32.0F, 2.0F, true, 2, 12, 20, () -> {
            this.setState(1);
            this.setState(2);
        }, () -> {
            this.clearState(1);
            this.setCooldown(1, this.entityData.get(ENRAGED) ? 10 : 20);
        }, null));
        this.goalSelector.addGoal(3, new BossMonster.CastSpellAtTargetGoal(smite.createAsSpell(), 0.35F, 300, 30.0F, 0.0F, true, 256, 12, 20, () -> {
            this.setState(1);
            this.setState(256);
        }, () -> {
            this.clearState(1);
            this.setCooldown(1, this.entityData.get(ENRAGED) ? 10 : 20);
        }, null));
        this.goalSelector.addGoal(4, new BossMonster.CastSpellAtTargetGoal(lightning.createAsSpell(), 0.35F, 200, 32.0F, 2.0F, true, 4, 12, 20, () -> {
            this.setState(1);
            this.setState(4);
        }, () -> {
            this.clearState(1);
            this.setCooldown(1, this.entityData.get(ENRAGED) ? 10 : 20);
        }, null).setUsePredicate(b -> (Byte)this.entityData.get(DATA_AXE_SLOT) != 1));
        this.goalSelector.addGoal(4, new Odin.ThrowAxeAtTargetGoal(0.35F, 200, 6.0F, 2.0F, true, 16, 4, this::handleDelayCallback));
        this.goalSelector.addGoal(4, new MeleeAttackGoal(this, this.getAttributeValue(Attributes.MOVEMENT_SPEED), false));
        this.goalSelector.addGoal(5, new RandomStrollGoal(this, 0.35F));
        this.goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.targetSelector.addGoal(1, new BossMonster.ThreatTableHurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, le -> true));
        this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, BossMonster.class, 10, true, false, le -> le != this));
    }

    protected SoundEvent getAmbientSound() {
        return super.getAmbientSound();
    }

    protected SoundEvent getHurtSound(DamageSource p_184601_1_) {
        return SFX.Entity.Odin.HIT;
    }

    @Override
    public void handle(SoundKeyframeEvent<BossMonster<?>> event) {
        this.level().playLocalSound(this.getX(), this.getY(), this.getZ(), SFX.Entity.Odin.DRAW, SoundSource.HOSTILE, 1.0F, 1.0F, false);
    }

    class Enrage extends Goal {
        public Enrage() {
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        public boolean canUse() {
            return Odin.this.getHealth() < Odin.this.getMaxHealth() * 0.5 && !Odin.this.flagSet(1) && !(Boolean)Odin.this.entityData.get(Odin.ENRAGED);
        }

        public void start() {
            DelayedEventQueue.pushEvent(Odin.this.level(), new TimedDelayedEvent<>("cast", 100, Odin.this, Odin.this::handleDelayCallback));
            DelayedEventQueue.pushEvent(Odin.this.level(), new TimedDelayedEvent<>("resetAttack", 100, "", Odin.this::handleDelayCallback));
            Odin.this.setState(1, 16);
        }

        public boolean canContinueToUse() {
            return Odin.this.flagSet(1);
        }
    }

    public class ThrowAxeAtTargetGoal extends Goal {
        private final double moveSpeedAmp;
        private final float maxAttackDistance;
        private final float minAttackDistance;
        private final int attackCooldown;
        private int seeTime;
        private boolean strafingClockwise;
        private boolean strafingBackwards;
        private int strafingTime = -1;
        private final boolean randomThreatTarget;
        private LivingEntity target;
        private boolean isWaitingOnAnim = false;
        private final int effectDelayTicks;
        private final int resetTicks;
        private final BiConsumer<String, String> callbackFunction;

        public ThrowAxeAtTargetGoal(
            double moveSpeedAmpIn,
            int attackCooldownIn,
            float maxAttackDistanceIn,
            float minAttackDistanceIn,
            boolean randomTargetFromThreatTable,
            int delayTicks,
            int resetTicks,
            BiConsumer<String, String> resetCallback
        ) {
            this.moveSpeedAmp = moveSpeedAmpIn;
            this.maxAttackDistance = maxAttackDistanceIn * maxAttackDistanceIn;
            this.minAttackDistance = minAttackDistanceIn * minAttackDistanceIn;
            this.attackCooldown = attackCooldownIn;
            this.effectDelayTicks = delayTicks;
            this.resetTicks = resetTicks;
            this.callbackFunction = resetCallback;
            this.randomThreatTarget = randomTargetFromThreatTable;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        public boolean canUse() {
            return Odin.this.getTarget() != null
                && !Odin.this.isOnCooldown(8)
                && !Odin.this.isOnCooldown(1)
                && Odin.this.getTarget().distanceToSqr(Odin.this) >= this.minAttackDistance
                && (Byte)Odin.this.entityData.get(Odin.DATA_AXE_SLOT) != 2;
        }

        public boolean canContinueToUse() {
            if (this.target == null
                || this.target.isDeadOrDying()
                || this.target.position().distanceToSqr(Odin.this.position()) > Odin.this.getAttributeValue(Attributes.FOLLOW_RANGE)) {
                return false;
            } else if (!Odin.this.isOnCooldown(8)) {
                return false;
            } else {
                return this.isWaitingOnAnim ? true : this.canUse() || !Odin.this.getNavigation().isDone();
            }
        }

        public void start() {
            super.start();
            if (this.randomThreatTarget) {
                this.target = Odin.this.getRandomThreatTableTarget(Odin.this.getAttributeValue(Attributes.FOLLOW_RANGE));
            } else {
                this.target = Odin.this.getTarget();
            }
        }

        public void stop() {
            super.stop();
            Odin.this.setCooldown(8, this.attackCooldown);
            this.target = null;
            this.seeTime = 0;
            this.isWaitingOnAnim = false;
        }

        private void throwCallback(String identifier, LivingEntity target) {
            Vec3 origin = Odin.this.position().add(0.0, Odin.this.getEyeHeight(), 0.0);
            Vec3 targetPos = target.position().add(0.0, target.getEyeHeight(), 0.0);
            Vec3 targetVelocity = target.position().subtract(target.xOld, target.yOld, target.zOld);
            targetVelocity = targetVelocity.subtract(0.0, target.getAttribute(Attributes.GRAVITY).getValue(), 0.0);
            if (target.onGround()) {
                targetVelocity = targetVelocity.add(0.0, -targetVelocity.y, 0.0);
            }

            double distance = origin.distanceTo(targetPos);
            double speed = 1.0;
            int ticksToArrive = (int)Math.round(distance / speed);
            Vec3 adjustedTargetPos = targetPos.add(targetVelocity.scale(ticksToArrive));
            Vec3 delta = adjustedTargetPos.subtract(origin).normalize();
            Odin.this.hideAxe();
            ThrownAllfatherAxe thrown = new ThrownAllfatherAxe(Odin.this, Odin.this.level(), null);
            thrown.shoot(delta.x, delta.y, delta.z, 1.0F, 0.0F);
            Odin.this.level().addFreshEntity(thrown);
            this.stop();
        }

        public void tick() {
            if (this.target == null) {
                this.stop();
            } else if (!this.isWaitingOnAnim) {
                LivingEntity livingentity = Odin.this.getTarget();
                if (livingentity != null) {
                    double d0 = Odin.this.distanceToSqr(livingentity.getX(), livingentity.getY(), livingentity.getZ());
                    boolean canSee = Odin.this.getSensing().hasLineOfSight(livingentity);
                    boolean positiveSeeTime = this.seeTime > 0;
                    if (canSee != positiveSeeTime) {
                        this.seeTime = 0;
                    }

                    if (canSee) {
                        this.seeTime++;
                    } else {
                        this.seeTime--;
                    }

                    if (!(d0 > this.maxAttackDistance) && this.seeTime >= 20) {
                        Odin.this.getNavigation().stop();
                        this.strafingTime++;
                    } else {
                        Odin.this.getNavigation().moveTo(livingentity, this.moveSpeedAmp);
                        this.strafingTime = -1;
                    }

                    if (this.strafingTime >= 20) {
                        if (Odin.this.getRandom().nextFloat() < 0.3) {
                            this.strafingClockwise = !this.strafingClockwise;
                        }

                        if (Odin.this.getRandom().nextFloat() < 0.3) {
                            this.strafingBackwards = !this.strafingBackwards;
                        }

                        this.strafingTime = 0;
                    }

                    if (this.strafingTime > -1) {
                        if (d0 > this.maxAttackDistance * 0.75F) {
                            this.strafingBackwards = false;
                        } else if (d0 < this.maxAttackDistance * 0.25F) {
                            this.strafingBackwards = true;
                        }

                        Odin.this.getMoveControl().strafe(this.strafingBackwards ? -0.5F : 0.5F, this.strafingClockwise ? 0.5F : -0.5F);
                        Odin.this.lookAt(livingentity, 30.0F, 30.0F);
                    } else {
                        Odin.this.getLookControl().setLookAt(livingentity, 30.0F, 30.0F);
                    }

                    if (!canSee && this.seeTime < -60) {
                        this.stop();
                    } else if (canSee) {
                        DelayedEventQueue.pushEvent(
                            Odin.this.level(), new TimedDelayedEvent<>("throw", this.effectDelayTicks, livingentity, this::throwCallback)
                        );
                        DelayedEventQueue.pushEvent(Odin.this.level(), new TimedDelayedEvent<>("resetAttack", this.resetTicks, "", this.callbackFunction));
                        Odin.this.setState(1, 8);
                        this.isWaitingOnAnim = true;
                    }
                }
            }
        }
    }
}
