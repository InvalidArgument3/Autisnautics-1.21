package com.mna.entities.boss;

import com.google.common.collect.Maps;
import com.mna.api.affinity.Affinity;
import com.mna.api.entities.DamageHelper;
import com.mna.api.entities.IFactionEnemy;
import com.mna.api.faction.IFaction;
import com.mna.api.particles.MAParticleType;
import com.mna.api.particles.ParticleInit;
import com.mna.api.sound.SFX;
import com.mna.api.spells.SpellCastingResult;
import com.mna.api.spells.attributes.Attribute;
import com.mna.api.spells.collections.Components;
import com.mna.api.spells.collections.Shapes;
import com.mna.api.spells.targeting.SpellSource;
import com.mna.api.spells.targeting.SpellTarget;
import com.mna.api.tools.RLoc;
import com.mna.effects.EffectInit;
import com.mna.entities.EntityInit;
import com.mna.entities.summon.InsectSwarm;
import com.mna.factions.Factions;
import com.mna.items.ItemInit;
import com.mna.spells.SpellCaster;
import com.mna.spells.crafting.SpellRecipe;
import com.mna.tools.EntityUtil;
import com.mna.tools.SummonUtils;
import com.mna.tools.math.MathUtils;
import com.mna.tools.math.Vector3;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import net.minecraft.commands.arguments.EntityAnchorArgument.Anchor;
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
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.BossEvent.BossBarColor;
import net.minecraft.world.BossEvent.BossBarOverlay;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.Goal.Flag;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.animation.PlayState;
import com.mna.port.Nbt;
import com.mna.port.Effects;

public class WitherLich extends BossMonster<WitherLich> implements IFactionEnemy<WitherLich> {
    private final SpellRecipe meleeSpell = new SpellRecipe();
    private final ItemStack melee;
    private final ServerBossEvent bossEvent = (ServerBossEvent)new ServerBossEvent(this.getDisplayName(), BossBarColor.YELLOW, BossBarOverlay.NOTCHED_20)
        .setDarkenScreen(true);
    private final ServerBossEvent powerWordDeathBar = (ServerBossEvent)new ServerBossEvent(
            Component.translatable("entity.mna.wither_lich.power_word_death"), BossBarColor.PURPLE, BossBarOverlay.PROGRESS
        )
        .setDarkenScreen(true);
    protected static final EntityDataAccessor<Byte> SHIELD_COUNT = SynchedEntityData.defineId(WitherLich.class, EntityDataSerializers.BYTE);
    protected static final EntityDataAccessor<Byte> TEXTURE_VARIANT = SynchedEntityData.defineId(WitherLich.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Optional<UUID>> FACTION_JOIN_PLAYER = SynchedEntityData.defineId(WitherLich.class, EntityDataSerializers.OPTIONAL_UUID);
    protected static final EntityDataAccessor<Boolean> IS_JOINING = SynchedEntityData.defineId(WitherLich.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> REACHING = SynchedEntityData.defineId(WitherLich.class, EntityDataSerializers.BOOLEAN);
    private Vector3 start;
    private Vector3 end;
    private int lerpTicks;
    private int lerpCount = 0;
    private int finishTicks = 55;
    private Player cachedPlayer;
    private int powerWordDeathTicks = 0;
    private int numSummons = 0;
    private int lichDeathTime;
    ArrayList<EntityType<? extends Mob>> summonQueue = new ArrayList<>();
    private static final int COOLDOWN_SUMMON_ID = 1024;
    private static final int COOLDOWN_FROSTBOLT_ID = 1025;
    private static final int COOLDOWN_WITHERBOLT_ID = 1026;
    private static final int COOLDOWN_FOSSILIZE_BOLT_ID = 1027;
    private static final int COOLDOWN_INSECT_SWARM_BREATH_ID = 1028;
    private static final int COOLDOWN_FROST_BREATH_ID = 1029;
    private boolean shouldShieldedStrike = false;
    private int globalSpellCooldown = 0;

    public WitherLich(EntityType<? extends WitherLich> type, Level worldIn) {
        super(type, worldIn);
        this.melee = new ItemStack(ItemInit.SPELL.get());
        this.meleeSpell.setOverrideAffinity(Affinity.ICE);
        this.meleeSpell.setShape(Shapes.TOUCH);
        this.meleeSpell.getShape().setValue(Attribute.RANGE, 8.0F);
        this.meleeSpell.addComponent(Components.LACERATE);
        this.meleeSpell.addComponent(Components.IMPALE);
        this.meleeSpell.addComponent(Components.LIFE_TAP);
        this.meleeSpell.getComponent(0).setValue(Attribute.DURATION, 5.0F);
        this.meleeSpell.getComponent(0).setValue(Attribute.MAGNITUDE, 3.0F);
        this.meleeSpell.getComponent(1).setValue(Attribute.DAMAGE, 15.0F);
        this.meleeSpell.getComponent(2).setValue(Attribute.DURATION, 15.0F);
        this.meleeSpell.getComponent(2).setValue(Attribute.LESSER_MAGNITUDE, 4.0F);
        this.meleeSpell.writeToNBT(Nbt.getOrCreateTag(this.melee));
        SummonUtils.setBonusSummons(this, 99);
        this.setNoGravity(true);
        this.moveControl = new WitherLich.MoveHelperController(this);
        this.getPersistentData().putFloat("life_tap_pct", 0.25F);
        this.entityData.set(SHIELD_COUNT, (byte)5);
        this.setCooldown(1024, 0);
        this.powerWordDeathTicks = 1;
    }

    public WitherLich(Level worldIn) {
        this(EntityInit.LICH.get(), worldIn);
    }

    public WitherLich(Level level, Vec3 position) {
        this(level);
        this.setPos(position);
    }

    private Player getFactionJoinPlayer() {
        if (this.cachedPlayer == null && ((Optional)this.entityData.get(FACTION_JOIN_PLAYER)).isPresent()) {
            this.cachedPlayer = this.level().getPlayerByUUID((UUID)((Optional)this.entityData.get(FACTION_JOIN_PLAYER)).get());
        }

        return this.cachedPlayer;
    }

    private int getDesiredSummonPower() {
        int baseline = 2;
        int shields = (Byte)this.entityData.get(SHIELD_COUNT);
        baseline *= Math.max(5 - shields, 1);
        return baseline * Math.min(Math.max(this.threat.size(), 1), 10);
    }

    private void buildSummonList() {
        this.summonQueue.clear();
        int summonPower = 0;
        int desiredSummonPower = this.getDesiredSummonPower();
        ArrayList<WitherLich.SummonCandidate> summonPool = new ArrayList<>();
        summonPool.add(new WitherLich.SummonCandidate(EntityType.ZOMBIE, 1));
        summonPool.add(new WitherLich.SummonCandidate(EntityType.SKELETON, 1));
        summonPool.add(new WitherLich.SummonCandidate(EntityType.ZOMBIE_VILLAGER, 2));
        summonPool.add(new WitherLich.SummonCandidate(EntityType.DROWNED, 2));
        summonPool.add(new WitherLich.SummonCandidate(EntityType.STRAY, 2));
        summonPool.add(new WitherLich.SummonCandidate(EntityType.WITHER_SKELETON, 3));
        summonPool.add(new WitherLich.SummonCandidate(EntityType.ZOMBIFIED_PIGLIN, 2));
        summonPool.add(new WitherLich.SummonCandidate(EntityInit.SKELETON_ASSASSIN.get(), 5));
        summonPool.add(new WitherLich.SummonCandidate(EntityInit.HULKING_ZOMBIE.get(), 10));

        while (summonPower < desiredSummonPower) {
            int delta = desiredSummonPower - summonPower;
            List<WitherLich.SummonCandidate> filtered = summonPool.stream()
                .filter(s -> s.weight <= delta)
                .sorted((a, b) -> a.weight - b.weight)
                .collect(Collectors.toList());
            if (filtered.size() == 0) {
                break;
            }

            WitherLich.SummonCandidate next = filtered.get(filtered.size() - 1);
            this.summonQueue.add(next.type);
            summonPower += next.weight;
        }
    }

    private void createSummon() {
        if (this.summonQueue.size() != 0) {
            BlockPos center = this.blockPosition();
            boolean found = false;
            int yCount = 0;

            while (!found) {
                while (yCount < 10 && this.level().isEmptyBlock(center)) {
                    center = center.below();
                    yCount++;
                }

                center = center.above();
                if (this.level().isEmptyBlock(center)) {
                    found = true;
                } else {
                    center = this.blockPosition().offset(-5 + (int)(Math.random() * 10.0), 0, -5 + (int)(Math.random() * 10.0));
                }
            }

            if (!found) {
                center = this.blockPosition();
            }

            EntityType<? extends Mob> type = this.summonQueue.get(0);
            this.summonQueue.remove(0);
            Mob summon = (Mob)type.create(this.level());
            SummonUtils.setSummon(summon, this, Integer.MAX_VALUE);
            int phase = (Byte)this.entityData.get(SHIELD_COUNT);
            float pctHealthBoost = 1.0F + Math.abs(0.2F * (5 - phase));
            float armorBoost = 2 + 2 * (5 - phase);
            summon.getAttribute(Attributes.ARMOR).addPermanentModifier(new AttributeModifier(ResourceLocation.fromNamespaceAndPath("mna", "wither_lich_summon_armorboost"), armorBoost, Operation.ADD_VALUE));
            summon.getAttribute(Attributes.MAX_HEALTH).addPermanentModifier(new AttributeModifier(ResourceLocation.fromNamespaceAndPath("mna", "wither_lich_summon_healthboost"), pctHealthBoost, Operation.ADD_MULTIPLIED_TOTAL));
            summon.setHealth(summon.getMaxHealth());
            switch (phase) {
                case 0:
                case 1:
                    summon.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, Integer.MAX_VALUE, 2));
                    summon.addEffect(new MobEffectInstance(MobEffects.REGENERATION, Integer.MAX_VALUE, 1));
                    summon.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, Integer.MAX_VALUE));
                    break;
                case 2:
                    summon.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, Integer.MAX_VALUE, 1));
                    summon.addEffect(new MobEffectInstance(MobEffects.REGENERATION, Integer.MAX_VALUE));
                    break;
                case 3:
                    summon.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, Integer.MAX_VALUE));
                    summon.addEffect(new MobEffectInstance(MobEffects.REGENERATION, Integer.MAX_VALUE));
                    break;
                case 4:
                    summon.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, Integer.MAX_VALUE));
            }

            summon.setPos(Vec3.atBottomCenterOf(center));
            this.level().addFreshEntity(summon);
            SummonUtils.addTrackedEntity(this, summon);
            this.numSummons++;
        }
    }

    private void decrementShield() {
        this.shouldShieldedStrike = false;
        this.entityData.set(SHIELD_COUNT, (byte)MathUtils.clamp((Byte)this.entityData.get(SHIELD_COUNT) - 1, 0, 5));
        this.setCooldown(1024, 0);
    }

    public boolean damageEntity(Entity entityIn) {
        SpellCastingResult success = SpellCaster.Affect(
            this.melee, this.meleeSpell, this.level(), new SpellSource(this, InteractionHand.MAIN_HAND), new SpellTarget(entityIn)
        );
        if (success.getCode().isConsideredSuccess()) {
            if (this.random.nextFloat() < 0.4F && entityIn instanceof Mob) {
                ((Mob)entityIn).setTarget(this);
            }

            return true;
        } else {
            return false;
        }
    }

    private void spellCastReset() {
        this.setAttackAction(WitherLich.AttackAction.NONE);
        this.setAction(WitherLich.Action.IDLE);
        this.globalSpellCooldown = 10 + (int)(Math.random() * 30.0);
    }

    private boolean spellCastPrecast(BossMonster<?> me) {
        this.setAction(WitherLich.Action.ATTACKING);
        this.setAttackAction(Math.random() < 0.5 ? WitherLich.AttackAction.CAST_1_LEFT : WitherLich.AttackAction.CAST_1_RIGHT);
        this.playSound(SFX.Entity.WitherLich.CAST, 1.0F, 0.8F + (float)(Math.random() * 0.4));
        return true;
    }

    private boolean spellCastPredicate(Entity target) {
        return this.getAction() == WitherLich.Action.IDLE && this.globalSpellCooldown == 0 && this.getTarget() != null && this.getTarget().isAlive();
    }

    public void decrementSummons() {
        this.numSummons--;
        if (this.numSummons <= 0) {
            this.shouldShieldedStrike = true;
            this.numSummons = 0;
        }
    }

    public Vec3 getLookVector() {
        return Vec3.directionFromRotation(this.getXRot(), this.getYHeadRot()).normalize();
    }

    private int getPowerWordDeathTime() {
        return 1200 * Math.max((Byte)this.entityData.get(SHIELD_COUNT), 1);
    }

    private WitherLich.Action getAction() {
        int ordinal = (this.getStateFlag() & 2040) >> 3 & 0xFF;
        return ordinal >= WitherLich.Action.values().length ? WitherLich.Action.IDLE : WitherLich.Action.values()[ordinal];
    }

    private WitherLich.AttackAction getAttackAction() {
        int ordinal = (this.getStateFlag() & 65535) >> 12 & 15;
        return ordinal >= WitherLich.AttackAction.values().length ? WitherLich.AttackAction.NONE : WitherLich.AttackAction.values()[ordinal];
    }

    public int getTextureVariant() {
        return (Byte)this.entityData.get(TEXTURE_VARIANT);
    }

    public WitherLich setFactionJoin(Player player, Vec3 start, Vec3 end, int lerpTicks) {
        this.cachedPlayer = player;
        this.entityData.set(FACTION_JOIN_PLAYER, Optional.of(player.getGameProfile().getId()));
        this.entityData.set(IS_JOINING, true);
        this.hideBossBar();
        this.setAction(WitherLich.Action.FJ_CONVERTING);
        this.start = new Vector3(start.x, start.y, start.z);
        this.end = new Vector3(end.x, end.y, end.z);
        this.lerpTicks = lerpTicks;
        this.powerWordDeathTicks = 0;
        return this;
    }

    private void setAction(WitherLich.Action action) {
        byte ordinal = (byte)((action.ordinal() & 0xFF) << 3);
        int flag = this.getStateFlag();
        flag &= -2041;
        flag |= ordinal;
        this.setState(flag);
    }

    private void setAttackAction(WitherLich.AttackAction action) {
        int ordinal = (action.ordinal() & 15) << 12;
        int flag = this.getStateFlag();
        flag &= -61441;
        flag |= ordinal;
        this.setState(flag);
    }

    @Override
    public void tick() {
        if (!this.isAlive()) {
            this.setAction(WitherLich.Action.DEATH);
        }

        if (this.powerWordDeathTicks > 0 && this.powerWordDeathTicks < this.getPowerWordDeathTime()) {
            this.powerWordDeathTicks++;
        }

        if (this.globalSpellCooldown > 0) {
            this.globalSpellCooldown--;
        }

        this.setNoGravity(true);
        super.tick();
        if (this.level().isClientSide() || this.getAction() != WitherLich.Action.FJ_CONVERTING) {
            float pctHeal = 0.2F * ((Byte)this.entityData.get(SHIELD_COUNT)).byteValue();
            if (pctHeal > 0.0F && this.getHealth() < this.getMaxHealth() * pctHeal) {
                this.heal(2.5F);
            }

            if (!this.level().isClientSide() && this.level().getGameTime() % 100L == 0L && this.getAction() != WitherLich.Action.SUMMON) {
                int summons = (int)SummonUtils.getSummons(this).stream().filter(e -> !(e instanceof InsectSwarm)).count();

                while (this.numSummons > summons) {
                    this.decrementSummons();
                }

                this.numSummons = summons;
                if (this.numSummons == 0) {
                    this.setCooldown(1024, 0);
                }
            }

            if (this.getTarget() != null && !this.getTarget().isAlive()) {
                this.setTarget(null);
            }
        } else if (this.getFactionJoinPlayer() == null) {
            this.remove(RemovalReason.DISCARDED);
        } else {
            this.lerpCount++;
            if (this.lerpCount <= this.lerpTicks) {
                float pct = (float)this.lerpCount / this.lerpTicks;
                Vector3 pos = Vector3.lerp(this.start, this.end, pct);
                this.setPos(pos.x, pos.y, pos.z);
                if (this.lerpCount < 20) {
                    this.lookAt(Anchor.FEET, this.end.toVec3D());
                }
            } else {
                this.entityData.set(REACHING, true);
                if (this.lerpCount - this.lerpTicks > this.finishTicks) {
                    this.remove(RemovalReason.DISCARDED);
                }
            }
        }
    }

    protected void registerGoals() {
        double moveSpeed = this.getAttributeValue(Attributes.MOVEMENT_SPEED);
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(0, new WitherLich.WitherLichFly());
        this.goalSelector.addGoal(1, new WitherLich.ShieldedStrikeGoal());
        this.goalSelector.addGoal(2, new WitherLich.SummonMinionsGoal());
        this.goalSelector.addGoal(2, new WitherLich.PowerWordDeathGoal());
        ItemStack frostBolt = new ItemStack(ItemInit.SPELL.get());
        SpellRecipe frostBoltSpell = new SpellRecipe();
        frostBoltSpell.setShape(Shapes.PROJECTILE);
        frostBoltSpell.addComponent(Components.FROST_DAMAGE);
        frostBoltSpell.getComponent(0).setValue(Attribute.DAMAGE, 20.0F);
        frostBoltSpell.addComponent(Components.SLOW);
        frostBoltSpell.getComponent(1).setValue(Attribute.DURATION, 10.0F);
        frostBoltSpell.getComponent(1).setValue(Attribute.MAGNITUDE, 2.0F);
        frostBoltSpell.writeToNBT(Nbt.getOrCreateTag(frostBolt));
        ItemStack witherBolt = new ItemStack(ItemInit.SPELL.get());
        SpellRecipe witherBoltSpell = new SpellRecipe();
        witherBoltSpell.setShape(Shapes.BOLT);
        witherBoltSpell.getShape().setValue(Attribute.RANGE, 24.0F);
        witherBoltSpell.addComponent(Components.WITHER);
        witherBoltSpell.getComponent(0).setValue(Attribute.DURATION, 10.0F);
        witherBoltSpell.getComponent(0).setValue(Attribute.MAGNITUDE, 3.0F);
        witherBoltSpell.writeToNBT(Nbt.getOrCreateTag(witherBolt));
        ItemStack fossilizeBolt = new ItemStack(ItemInit.SPELL.get());
        SpellRecipe fossilizeSpell = new SpellRecipe();
        fossilizeSpell.setShape(Shapes.CHAIN);
        fossilizeSpell.getShape().setValue(Attribute.RANGE, 32.0F);
        fossilizeSpell.getShape().setValue(Attribute.RADIUS, 10.0F);
        fossilizeSpell.getShape().setValue(Attribute.MAGNITUDE, 100.0F);
        fossilizeSpell.addComponent(Components.FOSSILIZE);
        fossilizeSpell.getComponent(0).setValue(Attribute.DURATION, 10.0F);
        fossilizeSpell.writeToNBT(Nbt.getOrCreateTag(fossilizeBolt));
        ItemStack insectSwarm = new ItemStack(ItemInit.SPELL.get());
        SpellRecipe insectSwarmSpell = new SpellRecipe();
        insectSwarmSpell.setShape(Shapes.SELF);
        insectSwarmSpell.addComponent(Components.INSECT_SWARM);
        insectSwarmSpell.writeToNBT(Nbt.getOrCreateTag(insectSwarm));
        this.goalSelector
            .addGoal(
                4,
                new CastSpellAtTargetGoal(
                        witherBolt, moveSpeed, 400, 20.0F, 0.0F, true, 1026, 8, 12, null, this::spellCastReset, this::spellCastPrecast
                    )
                    .setUsePredicate(this::spellCastPredicate)
            );
        this.goalSelector
            .addGoal(
                4,
                new CastSpellAtTargetGoal(
                        fossilizeBolt, moveSpeed, 400, 26.0F, 0.0F, true, 1027, 8, 12, null, this::spellCastReset, this::spellCastPrecast
                    )
                    .setUsePredicate(this::spellCastPredicate)
            );
        this.goalSelector
            .addGoal(
                5,
                new CastSpellAtTargetGoal(
                        frostBolt, moveSpeed, 60, 64.0F, 0.0F, true, 1025, 8, 12, null, this::spellCastReset, this::spellCastPrecast
                    )
                    .setUsePredicate(this::spellCastPredicate)
            );
        this.goalSelector
            .addGoal(
                3, new CastSpellAtTargetGoal(insectSwarm, moveSpeed, 800, 20.0F, 0.0F, false, 1028, 20, 55, null, this::spellCastReset, me -> {
                    this.setAction(WitherLich.Action.ATTACKING);
                    this.setAttackAction(WitherLich.AttackAction.BREATH_INSECTS);
                    this.playSound(SFX.Entity.WitherLich.BREATH_ATTACK, 1.0F, 0.8F + (float)(Math.random() * 0.4));
                    return true;
                }).setUninterruptable().setUsePredicate(this::spellCastPredicate)
            );
        this.goalSelector
            .addGoal(
                3,
                new CastSpellAtTargetGoal(
                        frostBolt,
                        moveSpeed,
                        600,
                        20.0F,
                        0.0F,
                        false,
                        1029,
                        20,
                        55,
                        null,
                        this::spellCastReset,
                        me -> {
                            this.setAction(WitherLich.Action.ATTACKING);
                            this.setAttackAction(WitherLich.AttackAction.BREATH_FROST);
                            this.playSound(SFX.Entity.WitherLich.BREATH_ATTACK, 1.0F, 0.8F + (float)(Math.random() * 0.4));
                            int initialDelay = 10;
                            int interval = 20;

                            for (int i = 0; i < 3; i++) {
                                int delay = initialDelay + i * interval;
                                this.setTimer(
                                    "frost_breath",
                                    delay,
                                    () -> EntityUtil.getEntitiesWithinCone(
                                            this.level(),
                                            this.position(),
                                            this.getLookVector(),
                                            20.0F,
                                            -60.0F,
                                            60.0F,
                                            e -> e != this && (!SummonUtils.isSummon(e) || SummonUtils.getSummoner(e) != this)
                                        )
                                        .forEach(e -> e.hurt(DamageHelper.createSourcedType(DamageHelper.FROST, this.level().registryAccess(), this), 15.0F))
                                );
                            }

                            return false;
                        }
                    )
                    .setUninterruptable()
                    .setUsePredicate(this::spellCastPredicate)
            );
        this.goalSelector.addGoal(7, new MeleeAttackGoal(this, moveSpeed, true));
        this.goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.targetSelector.addGoal(1, new BossMonster.ThreatTableHurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, le -> true));
        this.targetSelector
            .addGoal(
                3,
                new NearestAttackableTargetGoal<>(
                    this, Mob.class, 10, true, false, e -> e instanceof IFactionEnemy && ((IFactionEnemy)e).getFaction() != this.getFaction()
                )
            );
    }

    @Override
    public boolean hurt(DamageSource type, float amount) {
        if (!type.is(DamageTypeTags.IS_FREEZING)
            && !type.is(DamageTypeTags.IS_FALL)
            && !type.is(DamageTypes.STARVE)
            && !type.is(DamageTypes.WITHER)
            && !type.is(DamageTypes.IN_WALL)
            && !type.is(DamageTypes.FLY_INTO_WALL)) {
            if (!type.is(DamageTypes.FELL_OUT_OF_WORLD)) {
                float healthTarget = 0.2F * ((Byte)this.entityData.get(SHIELD_COUNT) - 1);
                if (healthTarget > 0.0F && this.getHealth() - amount < this.getMaxHealth() * healthTarget) {
                    if (this.numSummons == 0) {
                        this.setCooldown(1024, 0);
                    } else {
                        amount = this.getHealth() - healthTarget;
                    }
                }
            }

            return super.hurt(type, amount);
        } else {
            return false;
        }
    }

    @Override
    public void die(DamageSource pCause) {
        if (!pCause.is(DamageTypes.FELL_OUT_OF_WORLD) && (Byte)this.entityData.get(SHIELD_COUNT) > 0) {
            this.setHealth(1.0F);
        } else {
            this.setDeltaMovement(0.0, 0.0, 0.0);
            this.setAction(WitherLich.Action.DEATH);
            this.setAttackAction(WitherLich.AttackAction.NONE);
            this.removeAllEffects();
            super.die(pCause);
        }
    }

    protected void tickDeath() {
        this.lichDeathTime++;
        if (this.lichDeathTime == 107) {
            if (!this.level().isClientSide()) {
                this.addEffect(new MobEffectInstance(Effects.holder(EffectInit.MIST_FORM.get()), 200));
            }

            this.noPhysics = true;
        } else if (this.lichDeathTime > 120 && this.lichDeathTime <= 150) {
            this.setDeltaMovement(0.0, 0.5, 0.0);
        } else if (this.lichDeathTime > 150) {
            this.remove(RemovalReason.KILLED);
        }
    }

    @Override
    protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SHIELD_COUNT, (byte)5);
        builder.define(TEXTURE_VARIANT, (byte)(Math.random() * 4.0));
        builder.define(FACTION_JOIN_PLAYER, Optional.empty());
        builder.define(REACHING, false);
        builder.define(IS_JOINING, false);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag nbt) {
        super.addAdditionalSaveData(nbt);
        nbt.putByte("shieldCount", (Byte)this.entityData.get(SHIELD_COUNT));
        nbt.putByte("textureVariant", (Byte)this.entityData.get(TEXTURE_VARIANT));
        nbt.putInt("power_word_death", this.powerWordDeathTicks);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag nbt) {
        super.readAdditionalSaveData(nbt);
        if (nbt.contains("shieldCount")) {
            this.entityData.set(SHIELD_COUNT, nbt.getByte("shieldCount"));
        }

        if (nbt.contains("textureVariant")) {
            this.entityData.set(TEXTURE_VARIANT, nbt.getByte("textureVariant"));
        }

        if (nbt.contains("power_word_death")) {
            this.powerWordDeathTicks = nbt.getInt("power_word_death");
        }

        this.setAction(WitherLich.Action.IDLE);
        this.setAttackAction(WitherLich.AttackAction.NONE);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (this.powerWordDeathTicks > 0) {
            this.powerWordDeathBar.setProgress((float)this.powerWordDeathTicks / this.getPowerWordDeathTime());
        } else {
            this.powerWordDeathBar.setVisible(false);
        }
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        if (this.shouldShowBossBar()) {
            this.powerWordDeathBar.addPlayer(player);
        }
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        if (this.shouldShowBossBar()) {
            this.powerWordDeathBar.removePlayer(player);
        }
    }

    public boolean doHurtTarget(Entity entityIn) {
        if (!this.isOnCooldown(1) && this.getAction() == WitherLich.Action.IDLE) {
            ArrayList<WitherLich.AttackAction> actionPool = new ArrayList<>();
            actionPool.add(WitherLich.AttackAction.SWING_LEFT);
            actionPool.add(WitherLich.AttackAction.SWING_RIGHT);
            WitherLich.AttackAction selected = actionPool.get((int)(actionPool.size() * Math.random()));
            this.setAction(WitherLich.Action.ATTACKING);
            this.setAttackAction(selected);
            this.playSound(SFX.Entity.Odin.ATTACK, 1.0F, (float)(0.6 + Math.random() * 0.8));
            this.playSound(SFX.Entity.WitherLich.ATTACK, 1.0F, (float)(0.6 + Math.random() * 0.8));
            this.setTimer("", selected.animLength, () -> this.damageEntity(entityIn));
            this.setTimer("resetattack", selected.resetTime, () -> {
                this.setAttackAction(WitherLich.AttackAction.NONE);
                this.setAction(WitherLich.Action.IDLE);
                this.setCooldown(1, 20);
            });
            return true;
        } else {
            return true;
        }
    }

    protected SoundEvent getHurtSound(DamageSource pDamageSource) {
        return SFX.Entity.WitherLich.HIT;
    }

    protected SoundEvent getDeathSound() {
        return SFX.Entity.WitherLich.DEATH;
    }

    protected SoundEvent getAmbientSound() {
        return SFX.Entity.WitherLich.IDLE;
    }
    @Override
    protected PlayState handleAnimState(AnimationState<? extends BossMonster<?>> state) {
        RawAnimation builder = RawAnimation.begin();
        if (this.getAction() == WitherLich.Action.FJ_CONVERTING) {
            if (!(Boolean)this.entityData.get(REACHING)) {
                builder.thenLoop("animation.WitherLich.move");
            } else {
                builder.thenPlay("animation.WitherLich.reach");
            }

            return state.setAndContinue(builder);
        } else {
            if (this.getAction() == WitherLich.Action.DEATH) {
                builder.thenPlay("animation.WitherLich.death");
            } else if (this.getAction() == WitherLich.Action.SHIELDED_STRIKE) {
                builder.thenPlay("animation.WitherLich.shielded_strike");
            } else if (this.getAction() == WitherLich.Action.POWER_WORD_DEATH) {
                builder.thenPlay("animation.WitherLich.point");
            } else if (this.getAction() == WitherLich.Action.SUMMON) {
                builder.thenPlay("animation.WitherLich.cast_2h_raise");
            } else if (this.getAction() == WitherLich.Action.ATTACKING) {
                switch (this.getAttackAction()) {
                    case BREATH_FROST:
                    case BREATH_INSECTS:
                        builder.thenLoop("animation.WitherLich.breath_attack");
                        break;
                    case CAST_1_LEFT:
                        builder.thenPlay("animation.WitherLich.cast_1_left");
                        break;
                    case CAST_1_RIGHT:
                        builder.thenPlay("animation.WitherLich.cast_1_right");
                        break;
                    case SWING_LEFT:
                        builder.thenPlay("animation.WitherLich.cast_2_left");
                        break;
                    case SWING_RIGHT:
                        builder.thenPlay("animation.WitherLich.cast_2_right");
                        break;
                    case NONE:
                    default:
                        builder.thenLoop("animation.WitherLich.idle");
                }
            } else {
                double movementSpeed = this.getDeltaMovement().add(0.0, -this.getDeltaMovement().y, 0.0).length();
                if (movementSpeed > 0.2) {
                    builder.thenLoop("animation.WitherLich.move");
                } else {
                    builder.thenLoop("animation.WitherLich.idle");
                }
            }

            return state.setAndContinue(builder);
        }
    }

    public static Builder getGlobalAttributes() {
        return Monster.createMonsterAttributes()
            .add(Attributes.MAX_HEALTH, 850.0)
            .add(Attributes.MOVEMENT_SPEED, 0.7F)
            .add(Attributes.FOLLOW_RANGE, 40.0)
            .add(Attributes.ARMOR, 14.0)
            .add(Attributes.ATTACK_DAMAGE, 20.0)
            .add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    @Override
    protected ServerBossEvent getBossEvent() {
        return this.bossEvent;
    }

    @Override
    public void setupSpawn() {
        this.setInvulnerableTicks(80);
        this.setHealth(this.getMaxHealth() / 3.0F);
    }

    @Override
    protected void spawnParticles() {
        if (this.getAttackAction() == WitherLich.AttackAction.BREATH_FROST) {
            this.spawnConeParticles(new MAParticleType(ParticleInit.FROST.get().setScale(0.2F)), 25);
        } else if (this.getAttackAction() == WitherLich.AttackAction.BREATH_INSECTS) {
            this.spawnConeParticles(new MAParticleType(ParticleInit.BLUE_SPARKLE_VELOCITY.get()).setColor(69, 66, 30), 10);
        }
    }

    private void spawnConeParticles(MAParticleType particle, int count) {
        Vec3 forward = Vec3.directionFromRotation(this.getXRot(), this.getYHeadRot()).scale(0.25);
        Vec3 origin = this.position().add(forward.x, forward.y + 1.5, forward.z);

        for (int i = 0; i < count; i++) {
            Vector3f direction = new Vector3f((float)forward.x, (float)forward.y, (float)forward.z);
            direction.rotate(Axis.YP.rotationDegrees(-15 + (int)(Math.random() * 30.0)));
            direction.rotate(Axis.ZN.rotationDegrees(-15 + (int)(Math.random() * 30.0)));
            direction.normalize();
            direction.mul((float)(0.5 + Math.random()));
            this.level()
                .addParticle(
                    particle,
                    origin.x + direction.x(),
                    origin.y + direction.y(),
                    origin.z + direction.z(),
                    direction.x(),
                    direction.y(),
                    direction.z()
                );
        }
    }

    @Override
    public ResourceLocation getArenaStructureID() {
        return RLoc.create("faction/boss/cathedral");
    }

    @Override
    public int getArenaStructureSegment() {
        return 2;
    }

    @Override
    public HashMap<String, Integer> getDamageResists() {
        return Maps.newHashMap();
    }

    @Override
    public IFaction getFaction() {
        return Factions.UNDEAD;
    }

    @Override
    public Player getRaidTarget() {
        return null;
    }

    @Override
    public int getTier() {
        return 3;
    }

    @Override
    public void setRaidTarget(Player player) {
    }

    @Override
    public void setTier(int tier) {
    }

    public enum Action {
        IDLE,
        FJ_CONVERTING,
        ATTACKING,
        POWER_WORD_DEATH,
        SUMMON,
        SHIELDED_STRIKE,
        DEATH;
    }

    public enum AttackAction {
        NONE(0, 0),
        CAST_1_LEFT(10, 14),
        CAST_1_RIGHT(10, 14),
        SWING_LEFT(4, 8),
        SWING_RIGHT(4, 8),
        BREATH_FROST(48, 54),
        BREATH_INSECTS(48, 54);

        public final int animLength;
        public final int resetTime;

        AttackAction(int animLength, int resetTime) {
            this.animLength = animLength;
            this.resetTime = resetTime;
        }
    }

    static class MoveHelperController extends MoveControl {
        private final WitherLich parentEntity;
        private int courseChangeCooldown;

        public MoveHelperController(WitherLich lich) {
            super(lich);
            this.parentEntity = lich;
        }

        public void tick() {
            if (this.operation == net.minecraft.world.entity.ai.control.MoveControl.Operation.MOVE_TO) {
                float minMoveSpeed = 0.1F;
                float maxMoveSpeed = 0.6F;
                Vec3 v = new Vec3(this.wantedX, this.wantedY, this.wantedZ);
                double distSqr = v.distanceToSqr(this.parentEntity.position());
                if (distSqr < 16.0) {
                    double pct = distSqr / 16.0;
                    this.speedModifier = MathUtils.lerpf(minMoveSpeed, maxMoveSpeed, (float)pct);
                    this.parentEntity.setDeltaMovement(this.parentEntity.getDeltaMovement().scale(pct));
                    if (this.parentEntity.getTarget() != null) {
                        this.parentEntity.lookAt(Anchor.FEET, this.parentEntity.getTarget().getEyePosition());
                    }
                } else {
                    this.speedModifier = maxMoveSpeed;
                }

                if (this.courseChangeCooldown-- <= 0) {
                    this.courseChangeCooldown = this.courseChangeCooldown + this.parentEntity.getRandom().nextInt(5) + 2;
                    Vec3 vector3d = new Vec3(
                        this.wantedX - this.parentEntity.getX(),
                        this.wantedY - this.parentEntity.getY(),
                        this.wantedZ - this.parentEntity.getZ()
                    );
                    double d0 = vector3d.length();
                    vector3d = vector3d.normalize();
                    if (this.isCollided(vector3d, Mth.ceil(d0))) {
                        this.parentEntity.setDeltaMovement(this.parentEntity.getDeltaMovement().add(vector3d.scale(0.1)));
                    } else {
                        this.operation = net.minecraft.world.entity.ai.control.MoveControl.Operation.WAIT;
                    }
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

    class PowerWordDeathGoal extends Goal {
        private int tickCount = 0;
        private LivingEntity target = null;

        public PowerWordDeathGoal() {
            this.setFlags(EnumSet.of(Flag.JUMP, Flag.MOVE, Flag.LOOK));
        }

        public boolean isInterruptable() {
            return false;
        }

        public boolean canUse() {
            return WitherLich.this.powerWordDeathTicks >= WitherLich.this.getPowerWordDeathTime() && WitherLich.this.getTarget() != null;
        }

        public boolean canContinueToUse() {
            boolean hasTarget = this.target != null;
            boolean timer = this.tickCount < 80;
            return hasTarget && timer;
        }

        public void start() {
            WitherLich.this.getNavigation().stop();
            WitherLich.this.setAction(WitherLich.Action.POWER_WORD_DEATH);
            this.target = WitherLich.this.getTarget();
            WitherLich.this.playSound(SFX.Entity.WitherLich.PW_DEATH, 1.0F, 1.0F);
        }

        public void stop() {
            this.tickCount = 1;
            WitherLich.this.powerWordDeathTicks = 1;
            WitherLich.this.setAction(WitherLich.Action.IDLE);
            WitherLich.this.setAttackAction(WitherLich.AttackAction.NONE);
        }

        public boolean requiresUpdateEveryTick() {
            return true;
        }

        public void tick() {
            this.tickCount++;
            WitherLich.this.setAction(WitherLich.Action.POWER_WORD_DEATH);
            WitherLich.this.lookAt(Anchor.FEET, this.target.getEyePosition());
            if (this.tickCount == 44) {
                this.target
                    .hurt(
                        DamageHelper.createSourcedType(DamageTypes.FELL_OUT_OF_WORLD, WitherLich.this.level().registryAccess(), WitherLich.this),
                        this.target.getMaxHealth() * 0.9F
                    );
            }
        }
    }

    class ShieldedStrikeGoal extends Goal {
        private int tickCount = 0;

        public boolean canUse() {
            return WitherLich.this.shouldShieldedStrike || WitherLich.this.getAction() == WitherLich.Action.SHIELDED_STRIKE;
        }

        public boolean canContinueToUse() {
            return this.canUse() && this.tickCount < 33;
        }

        public boolean isInterruptable() {
            return false;
        }

        public boolean requiresUpdateEveryTick() {
            return true;
        }

        public void start() {
            this.tickCount = 0;
            WitherLich.this.setAction(WitherLich.Action.SHIELDED_STRIKE);
        }

        public void stop() {
            WitherLich.this.setAttackAction(WitherLich.AttackAction.NONE);
            WitherLich.this.setAction(WitherLich.Action.IDLE);
            WitherLich.this.powerWordDeathTicks = 1;
        }

        public void tick() {
            this.tickCount++;
            if (this.tickCount == 5) {
                WitherLich.this.decrementShield();
            }
        }
    }

    class SummonCandidate {
        public final EntityType<? extends Mob> type;
        public final int weight;

        public SummonCandidate(EntityType<? extends Mob> type, int weight) {
            this.type = type;
            this.weight = weight;
        }
    }

    class SummonMinionsGoal extends Goal {
        private static final int DURATION = 62;
        private int tickCount = 0;
        private int summonInterval = 1;

        public boolean requiresUpdateEveryTick() {
            return true;
        }

        public boolean canUse() {
            boolean noSummons = WitherLich.this.numSummons == 0;
            boolean offCooldown = !WitherLich.this.isOnCooldown(1024);
            boolean isIdle = WitherLich.this.getAction() == WitherLich.Action.IDLE || WitherLich.this.getAction() == WitherLich.Action.SUMMON;
            return noSummons && offCooldown && isIdle;
        }

        public boolean isInterruptable() {
            return false;
        }

        public boolean canContinueToUse() {
            return WitherLich.this.getAction() == WitherLich.Action.SUMMON || this.tickCount < 62;
        }

        public void start() {
            WitherLich.this.setAction(WitherLich.Action.SUMMON);
            WitherLich.this.buildSummonList();
            this.summonInterval = Math.max(62 / WitherLich.this.summonQueue.size(), 1);
            WitherLich.this.playSound(SFX.Entity.WitherLich.SUMMON, 1.0F, 1.0F);
        }

        public void stop() {
            WitherLich.this.setCooldown(1024, Integer.MAX_VALUE);
            WitherLich.this.setAttackAction(WitherLich.AttackAction.NONE);
            WitherLich.this.setAction(WitherLich.Action.IDLE);
            this.tickCount = 0;
        }

        public void tick() {
            this.tickCount++;
            if (this.tickCount % this.summonInterval == 0) {
                WitherLich.this.createSummon();
            }

            if (this.tickCount > 62) {
                this.stop();
            }
        }
    }

    class WitherLichFly extends Goal {
        public WitherLichFly() {
            this.setFlags(EnumSet.of(Flag.MOVE));
        }

        public boolean canUse() {
            MoveControl movementcontroller = WitherLich.this.getMoveControl();
            if (!movementcontroller.hasWanted()) {
                return true;
            } else if (WitherLich.this.getTarget() == null) {
                double d0 = movementcontroller.getWantedX() - WitherLich.this.getX();
                double d1 = movementcontroller.getWantedY() - WitherLich.this.getY();
                double d2 = movementcontroller.getWantedZ() - WitherLich.this.getZ();
                double d3 = d0 * d0 + d1 * d1 + d2 * d2;
                return d3 < 4.0 || d3 > 3600.0;
            } else {
                double dist = WitherLich.this.getTarget().distanceToSqr(WitherLich.this);
                return !WitherLich.this.getSensing().hasLineOfSight(WitherLich.this.getTarget()) || dist > 400.0;
            }
        }

        public boolean canContinueToUse() {
            return false;
        }

        public void start() {
            if (WitherLich.this.getTarget() != null) {
                Vec3 direction = WitherLich.this.position().subtract(WitherLich.this.getTarget().position()).normalize();
                direction = direction.add(0.0, -direction.y, 0.0);
                Vec3 offset = direction.scale(10.0);
                Vec3 target = WitherLich.this.getTarget().position().add(offset);
                if (WitherLich.this.getTarget().onGround()) {
                    target = target.add(0.0, 1.5, 0.0);
                }

                WitherLich.this.getMoveControl().setWantedPosition(target.x, target.y, target.z, 1.0);
            }
        }
    }
}
