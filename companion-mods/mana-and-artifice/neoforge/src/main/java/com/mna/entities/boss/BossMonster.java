package com.mna.entities.boss;

import com.google.common.collect.Maps;
import com.mna.ManaAndArtifice;
import com.mna.advancements.CustomAdvancementTriggers;
import com.mna.api.spells.attributes.Attribute;
import com.mna.api.spells.targeting.SpellSource;
import com.mna.api.spells.targeting.SpellTarget;
import com.mna.api.tools.CollectionUtils;
import com.mna.effects.EffectInit;
import com.mna.entities.ai.ThreatTable;
import com.mna.entities.constructs.animated.Construct;
import com.mna.spells.SpellCaster;
import com.mna.spells.crafting.SpellRecipe;
import com.mna.tools.StructureUtils;
import com.mna.tools.SummonUtils;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import javax.annotation.Nullable;
import net.minecraft.commands.arguments.EntityAnchorArgument.Anchor;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stat;
import net.minecraft.stats.Stats;
import net.minecraft.util.Tuple;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.Goal.Flag;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.fluids.FluidType;
import org.apache.commons.lang3.mutable.MutableInt;
import org.apache.commons.lang3.mutable.MutableObject;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.animation.AnimatableManager.ControllerRegistrar;
import software.bernie.geckolib.animation.AnimationController.CustomKeyframeHandler;
import software.bernie.geckolib.animation.AnimationController.SoundKeyframeHandler;
import software.bernie.geckolib.animation.keyframe.event.CustomInstructionKeyframeEvent;
import software.bernie.geckolib.animation.keyframe.event.SoundKeyframeEvent;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;
import net.minecraft.core.registries.BuiltInRegistries;
import com.mna.port.Nbt;
import net.neoforged.neoforge.common.NeoForgeMod;

public abstract class BossMonster<T extends BossMonster<?>>
    extends Monster
    implements GeoEntity,
    CustomKeyframeHandler<BossMonster<?>>,
    SoundKeyframeHandler<BossMonster<?>> {
    protected AnimatableInstanceCache animCache = GeckoLibUtil.createInstanceCache(this);
    private static final EntityDataAccessor<Integer> DATA_ID_TARGET = SynchedEntityData.defineId(BossMonster.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_ID_INV = SynchedEntityData.defineId(BossMonster.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_STATE = SynchedEntityData.defineId(BossMonster.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_SHOW_BOSS_BAR = SynchedEntityData.defineId(BossMonster.class, EntityDataSerializers.BOOLEAN);
    protected static final Predicate<LivingEntity> LIVING_ENTITY_SELECTOR = entity -> entity.isAlive() && entity.attackable();
    protected static final TargetingConditions TARGETING_CONDITIONS = TargetingConditions.forCombat().range(20.0).selector(LIVING_ENTITY_SELECTOR);
    private static final TargetingConditions HURT_BY_TARGETING = TargetingConditions.forCombat().ignoreLineOfSight().ignoreInvisibilityTesting();
    protected static final int ACTION_ATTACK = 1;
    private final Map<Integer, Integer> cooldowns = Maps.newHashMap();
    private final Map<String, Tuple<MutableInt, Runnable>> timers = Maps.newHashMap();
    private BoundingBox arenaBB;
    protected ThreatTable threat;
    protected LivingEntity target;
    protected boolean killedByPlayer = false;

    protected BossMonster(EntityType<? extends Monster> p_i48553_1_, Level p_i48553_2_) {
        super(p_i48553_1_, p_i48553_2_);
        this.threat = new ThreatTable(e -> e == this ? false : !(e instanceof Player) || !((Player)e).isCreative() && !((Player)e).isSpectator());
    }

    public void tick() {
        super.tick();
        this.cooldowns.keySet().forEach(c -> {
            int cd = this.cooldowns.get(c);
            if (cd > 0) {
                this.cooldowns.put(c, cd - 1);
            }
        });
        List<String> timersToRemove = new ArrayList<>();
        this.timers.forEach((k, v) -> {
            ((MutableInt)this.timers.get(k).getA()).subtract(1);
            if (((MutableInt)this.timers.get(k).getA()).getValue() <= 0) {
                timersToRemove.add(k);
            }
        });
        timersToRemove.forEach(id -> {
            ((Runnable)this.timers.get(id).getB()).run();
            this.timers.remove(id);
        });
        if (this.arenaBB != null && !this.level().isClientSide() && this.level().getGameTime() % 100L == 0L) {
            if (!this.arenaBB.isInside(this.blockPosition())) {
                BlockPos newPos = this.arenaBB.getCenter();
                this.setPos(new Vec3(newPos.getX(), newPos.getY(), newPos.getZ()));
            }

            this.threat.forEach((id, threat) -> {
                Entity e = this.level().getEntity(id);
                if (e != null && e instanceof LivingEntity && e.isAlive() && !this.arenaBB.isInside(e.blockPosition())) {
                    this.remove(RemovalReason.DISCARDED);
                }
            });
        }

        if (this.level().isClientSide()) {
            this.spawnParticles();
        } else if (this.level().getGameTime() % 300L == 0L) {
            this.level()
                .getEntities(
                    this,
                    this.getBoundingBox().inflate(32.0),
                    e -> e.isAlive()
                        && e instanceof LivingEntity
                        && !this.threat.isOn((LivingEntity)e)
                        && this.getSensing().hasLineOfSight(e)
                        && !SummonUtils.isTargetFriendly(e, this)
                )
                .stream()
                .map(e -> (LivingEntity)e)
                .forEach(e -> this.threat.addThreat(e, 1.0F, this.getTarget()));
        }
    }

    public boolean canBeLeashed(Player player) {
        return false;
    }

    public boolean canBeAffected(MobEffectInstance pPotioneffect) {
        return !Arrays.asList(
                EffectInit.REDUCE.get(),
                EffectInit.ENLARGE.get(),
                EffectInit.CHOOSING_WELLSPRING.get(),
                EffectInit.LIFT.get(),
                EffectInit.SILENCE.get(),
                EffectInit.CIRCLE_OF_POWER.get(),
                EffectInit.COLD_DARK.get(),
                EffectInit.MIND_CONTROL.get(),
                EffectInit.POSSESSION.get()
            )
            .contains(pPotioneffect.getEffect());
    }

    public boolean canChangeDimensions(net.minecraft.world.level.Level oldLevel, net.minecraft.world.level.Level newLevel) {
        return false;
    }

    public void setCustomName(@Nullable Component p_200203_1_) {
        super.setCustomName(p_200203_1_);
        this.getBossEvent().setName(this.getDisplayName());
    }

    protected void customServerAiStep() {
        super.customServerAiStep();
        if (this.doesRegenerate() && this.tickCount % this.getPassiveHealRate() == 0) {
            this.heal(this.getPassiveHealAmount());
        }

        this.getBossEvent().setProgress(this.getHealth() / this.getMaxHealth());
    }

    public void makeStuckInBlock(BlockState p_213295_1_, Vec3 p_213295_2_) {
    }

    public void startSeenByPlayer(ServerPlayer p_184178_1_) {
        super.startSeenByPlayer(p_184178_1_);
        if ((Boolean)this.entityData.get(DATA_SHOW_BOSS_BAR)) {
            this.getBossEvent().addPlayer(p_184178_1_);
        }
    }

    public void stopSeenByPlayer(ServerPlayer p_184203_1_) {
        super.stopSeenByPlayer(p_184203_1_);
        this.getBossEvent().removePlayer(p_184203_1_);
    }

    protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ID_INV, 0);
        builder.define(DATA_STATE, this.defaultState());
        builder.define(DATA_SHOW_BOSS_BAR, true);
        builder.define(DATA_ID_TARGET, -1);
    }

    public LivingEntity getTarget() {
        if (this.target == null) {
            int targetID = (Integer)this.entityData.get(DATA_ID_TARGET);
            if (targetID != -1) {
                Entity e = this.level().getEntity(targetID);
                if (e instanceof LivingEntity) {
                    this.target = (LivingEntity)e;
                }
            }
        }

        return this.target;
    }

    public void setTarget(LivingEntity pLivingEntity) {
        if (pLivingEntity == null) {
            this.entityData.set(DATA_ID_TARGET, -1);
        } else {
            this.entityData.set(DATA_ID_TARGET, pLivingEntity.getId());
        }

        this.target = pLivingEntity;
    }

    public void addAdditionalSaveData(CompoundTag nbt) {
        super.addAdditionalSaveData(nbt);
        nbt.putInt("Invul", this.getInvulnerableTicks());
        nbt.putInt("state", (Integer)this.entityData.get(DATA_STATE));
    }

    public void readAdditionalSaveData(CompoundTag nbt) {
        super.readAdditionalSaveData(nbt);
        this.setInvulnerableTicks(nbt.getInt("Invul"));
        if (this.hasCustomName()) {
            this.getBossEvent().setName(this.getDisplayName());
        }

        this.entityData.set(DATA_STATE, nbt.getInt("state"));
    }

    public boolean hurt(DamageSource type, float amount) {
        if (this.getInvulnerableTicks() > 0 && !type.is(DamageTypes.FELL_OUT_OF_WORLD)) {
            return false;
        }

        if (!this.isDamageCheaty(type) && !this.isSourceTooFar(type)) {
            boolean success = super.hurt(type, amount);
            if (success && type.getEntity() != null && type.getEntity() instanceof LivingEntity living && living.getId() != this.getId()) {
                this.threat.addThreat(living, amount, this.getTarget());
            }

            return success;
        } else {
            this.teleportToTarget(type);
            return false;
        }
    }

    public void die(DamageSource pCause) {
        if (!CommonHooks.onLivingDeath(this, pCause)) {
            if (!this.isRemoved() && !this.dead) {
                if (!this.level().isClientSide() && this.hasCustomName()) {
                    ManaAndArtifice.LOGGER.info("Named entity {} died: {}", this, this.getCombatTracker().getDeathMessage().getString());
                }

                this.dead = true;
                this.getCombatTracker().recheckStatus();
                LivingEntity living = this.getKillCredit();
                if (this.isSleeping()) {
                    this.stopSleeping();
                }

                if (living != null) {
                    if (this.deathScore >= 0) {
                        living.awardKillScore(this, this.deathScore, pCause);
                    }

                    Player killBlowCredit = null;
                    boolean validKill = false;
                    if (living instanceof Player killingPlayer) {
                        validKill = true;
                        killBlowCredit = killingPlayer;
                    } else if (living instanceof Construct construct) {
                        validKill = true;
                        killBlowCredit = construct.getOwner();
                    } else if (SummonUtils.isSummon(pCause.getEntity()) && SummonUtils.getSummoner(living) instanceof Player summonOwner) {
                        validKill = true;
                        killBlowCredit = summonOwner;
                    }

                    if (validKill) {
                        ArrayList<Player> players = this.threat.players(this.level());
                        if (killBlowCredit != null && !players.contains(killBlowCredit)) {
                            players.add(killBlowCredit);
                        }

                        players.forEach(p -> {
                            if (p instanceof ServerPlayer serverPlayer) {
                                Stat<EntityType<?>> stat = Stats.ENTITY_KILLED.get(this.getType());
                                serverPlayer.awardStat(stat);
                                int totalKills = serverPlayer.getStats().getValue(stat);
                                ResourceLocation typeName = BuiltInRegistries.ENTITY_TYPE.getKey(this.getType());
                                CustomAdvancementTriggers.DEFEAT_BOSS.trigger(serverPlayer, typeName, totalKills);
                            }
                        });
                        this.killedByPlayer = true;
                        if (this.level() instanceof ServerLevel serverLevel) {
                            this.gameEvent(GameEvent.ENTITY_DIE);
                            this.dropAllDeathLoot(serverLevel, pCause);
                            this.level().broadcastEntityEvent(this, (byte)3);
                        }
                    }
                }

                this.setPose(Pose.DYING);
            }
        }
    }

    public void onAddedToLevel() {
        super.onAddedToLevel();
        if (this.level() instanceof ServerLevel && this.getArenaStructureID() != null) {
            this.arenaBB = StructureUtils.getStructureBoundingBoxAt(
                (ServerLevel)this.level(), this.blockPosition(), this.getArenaStructureID(), this.getArenaStructureSegment()
            );
        }
    }

    protected int defaultState() {
        return 0;
    }

    protected boolean isDamageCheaty(DamageSource type) {
        return type.is(DamageTypes.CRAMMING)
            || type.is(DamageTypes.LAVA)
            || type.is(DamageTypes.IN_WALL)
            || type.is(DamageTypes.FALLING_ANVIL);
    }

    protected boolean isSourceTooFar(DamageSource type) {
        Entity e = type.getEntity();
        return e == null ? false : this.position().distanceToSqr(e.position()) > 1024.0;
    }

    protected abstract ServerBossEvent getBossEvent();

    protected void setCooldown(int id, int ticks) {
        this.cooldowns.put(id, ticks);
    }

    protected boolean isOnCooldown(int id) {
        return this.cooldowns.getOrDefault(id, 0) > 0;
    }

    protected float getPassiveHealAmount() {
        return 1.0F;
    }

    protected int getPassiveHealRate() {
        return 40;
    }

    protected boolean doesRegenerate() {
        return this.getInvulnerableTicks() > 0 ? false : this.getPassiveHealRate() > 0 && this.getPassiveHealAmount() > 0.0F;
    }

    protected void setState(int... flags) {
        int finalFlag = 0;

        for (int i : flags) {
            finalFlag |= i;
        }

        this.entityData.set(DATA_STATE, finalFlag);
    }

    protected void clearState(int... flags) {
        int finalFlag = (Integer)this.entityData.get(DATA_STATE);

        for (int i : flags) {
            finalFlag &= ~i;
        }

        this.entityData.set(DATA_STATE, finalFlag);
    }

    protected void clearState() {
        this.entityData.set(DATA_STATE, 0);
    }

    protected boolean flagSet(int flag) {
        int data = (Integer)this.entityData.get(DATA_STATE);
        return (data & flag) != 0;
    }

    protected int getStateFlag() {
        return (Integer)this.entityData.get(DATA_STATE);
    }

    protected void onFlagChanged(int newFlags) {
    }

    protected void showBossBar() {
        this.entityData.set(DATA_SHOW_BOSS_BAR, true);
        this.getBossEvent().setVisible(true);
    }

    protected void hideBossBar() {
        this.entityData.set(DATA_SHOW_BOSS_BAR, false);
        this.getBossEvent().setVisible(false);
    }

    protected boolean shouldShowBossBar() {
        return (Boolean)this.entityData.get(DATA_SHOW_BOSS_BAR);
    }

    public void onSyncedDataUpdated(EntityDataAccessor<?> param) {
        super.onSyncedDataUpdated(param);
        if (param == DATA_STATE) {
            this.onFlagChanged((Integer)this.entityData.get(DATA_STATE));
        } else if (param == DATA_ID_TARGET) {
            this.target = null;
        }
    }

    @Override
    public void registerControllers(ControllerRegistrar registrar) {
        AnimationController<BossMonster<?>> controller = new AnimationController<>(this, state -> this.handleAnimState(state));
        this.addControllerListeners(controller);
        registrar.add(controller);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.animCache;
    }

    protected void addControllerListeners(AnimationController<BossMonster<?>> controller) {
        controller.setSoundKeyframeHandler(this);
        controller.setCustomInstructionKeyframeHandler(this);
        controller.transitionLength(5);
    }

    @Override
    public void handle(CustomInstructionKeyframeEvent<BossMonster<?>> event) {
    }

    @Override
    public void handle(SoundKeyframeEvent<BossMonster<?>> event) {
    }

    protected abstract PlayState handleAnimState(AnimationState<? extends BossMonster<?>> var1);

    protected void teleportToTarget(DamageSource type) {
        Entity e = type.getEntity();
        if (e != null) {
            if (e instanceof LivingEntity) {
                this.threat.initializeThreat((LivingEntity)e);
            }

            this.teleportTo(e.getX(), e.getY(), e.getZ());
        }
    }

    @Nullable
    protected Player getRandomNearbyPlayer(Predicate<Player> predicate) {
        List<Player> nearbyPlayers = this.level().getNearbyPlayers(TARGETING_CONDITIONS, this, this.getBoundingBox().inflate(20.0));
        MutableObject<Player> selection = new MutableObject(null);
        if (predicate != null) {
            CollectionUtils.getRandom(nearbyPlayers.stream().filter(p -> predicate.test(p)).collect(Collectors.toList())).ifPresent(p -> selection.setValue(p));
        }

        if (selection.getValue() == null) {
            CollectionUtils.getRandom(nearbyPlayers).ifPresent(p -> selection.setValue(p));
        }

        return (Player)selection.getValue();
    }

    public int getInvulnerableTicks() {
        return (Integer)this.entityData.get(DATA_ID_INV);
    }

    public void setInvulnerableTicks(int ticks) {
        this.entityData.set(DATA_ID_INV, ticks);
    }

    public abstract void setupSpawn();

    @Nullable
    protected LivingEntity getRandomThreatTableTarget(double distance) {
        return this.getRandomThreatTableTarget(distance, null);
    }

    @Nullable
    protected LivingEntity getRandomThreatTableTarget(double distance, @Nullable Predicate<LivingEntity> selectionPredicate) {
        int entityID = this.threat.getRandomThreatEntry(this.level(), this, distance, selectionPredicate);
        if (entityID == -1) {
            return this.getTarget();
        }

        Entity e = this.level().getEntity(entityID);
        return e != null && e instanceof LivingEntity && this.getSensing().hasLineOfSight(e) ? (LivingEntity)e : this.getTarget();
    }

    protected void spawnParticles() {
    }

    protected void setTimer(String id, int delay, Runnable callback) {
        this.setTimer(id, delay, callback, true);
    }

    protected void setTimer(String id, int delay, Runnable callback, boolean runIfExists) {
        if (runIfExists && this.timers.containsKey(id)) {
            ((Runnable)this.timers.get(id).getB()).run();
        }

        this.timers.put(id, new Tuple<>(new MutableInt(delay), callback));
    }

    @Nullable
    public abstract ResourceLocation getArenaStructureID();

    public abstract int getArenaStructureSegment();

    public Packet<ClientGamePacketListener> getAddEntityPacket(net.minecraft.server.level.ServerEntity serverEntity) {
        return super.getAddEntityPacket(serverEntity);
    }

    public void checkDespawn() {
    }

    public boolean isPushable() {
        return false;
    }

    public boolean isPushedByFluid(FluidType type) {
        return false;
    }

    public class AdjustableSpeedMeleeAttackGoal extends Goal {
        protected int attackRate;
        protected float reachMultiplier = 1.0F;
        protected final PathfinderMob mob;
        private final double speedModifier;
        private final boolean followingTargetEvenIfNotSeen;
        private Path path;
        private double pathedTargetX;
        private double pathedTargetY;
        private double pathedTargetZ;
        private int ticksUntilNextPathRecalculation;
        private int ticksUntilNextAttack;
        private long lastCanUseCheck;
        private int failedPathFindingPenalty = 0;
        private boolean canPenalize = true;

        public AdjustableSpeedMeleeAttackGoal(PathfinderMob pMob, double pSpeedModifier, boolean pFollowingTargetEvenIfNotSeen, int attackRate) {
            this.mob = pMob;
            this.attackRate = attackRate;
            this.speedModifier = pSpeedModifier;
            this.followingTargetEvenIfNotSeen = pFollowingTargetEvenIfNotSeen;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        public BossMonster<T>.AdjustableSpeedMeleeAttackGoal setReachMultiplier(float multiplier) {
            this.reachMultiplier = multiplier;
            return this;
        }

        public boolean canUse() {
            long i = this.mob.level().getGameTime();
            if (i - this.lastCanUseCheck < 20L) {
                return false;
            }

            this.lastCanUseCheck = i;
            LivingEntity livingentity = this.mob.getTarget();
            if (livingentity == null) {
                return false;
            }

            if (!livingentity.isAlive()) {
                return false;
            }

            if (this.canPenalize) {
                if (--this.ticksUntilNextPathRecalculation <= 0) {
                    this.path = this.mob.getNavigation().createPath(livingentity, 0);
                    this.ticksUntilNextPathRecalculation = 4 + this.mob.getRandom().nextInt(7);
                    return this.path != null;
                } else {
                    return true;
                }
            } else {
                this.path = this.mob.getNavigation().createPath(livingentity, 0);
                return this.path != null
                    ? true
                    : this.getAttackReachSqr(livingentity) >= this.mob.distanceToSqr(livingentity.getX(), livingentity.getY(), livingentity.getZ());
            }
        }

        public boolean canContinueToUse() {
            LivingEntity livingentity = this.mob.getTarget();
            if (livingentity == null) {
                return false;
            } else if (!livingentity.isAlive()) {
                return false;
            } else if (!this.followingTargetEvenIfNotSeen) {
                return !this.mob.getNavigation().isDone();
            } else {
                return !this.mob.isWithinRestriction(livingentity.blockPosition())
                    ? false
                    : !(livingentity instanceof Player) || !livingentity.isSpectator() && !((Player)livingentity).isCreative();
            }
        }

        public void start() {
            this.mob.getNavigation().moveTo(this.path, this.speedModifier);
            this.mob.setAggressive(true);
            this.ticksUntilNextPathRecalculation = 0;
            this.ticksUntilNextAttack = 0;
        }

        public void stop() {
            LivingEntity livingentity = this.mob.getTarget();
            if (!EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(livingentity)) {
                this.mob.setTarget((LivingEntity)null);
            }

            this.mob.setAggressive(false);
            this.mob.getNavigation().stop();
        }

        public boolean requiresUpdateEveryTick() {
            return true;
        }

        public void tick() {
            LivingEntity livingentity = this.mob.getTarget();
            if (livingentity != null) {
                this.mob.getLookControl().setLookAt(livingentity, 30.0F, 30.0F);
                double d0 = this.mob.distanceToSqr(livingentity.getX(), livingentity.getY(), livingentity.getZ());
                this.ticksUntilNextPathRecalculation = Math.max(this.ticksUntilNextPathRecalculation - 1, 0);
                if ((this.followingTargetEvenIfNotSeen || this.mob.getSensing().hasLineOfSight(livingentity))
                    && this.ticksUntilNextPathRecalculation <= 0
                    && (
                        this.pathedTargetX == 0.0 && this.pathedTargetY == 0.0 && this.pathedTargetZ == 0.0
                            || livingentity.distanceToSqr(this.pathedTargetX, this.pathedTargetY, this.pathedTargetZ) >= 1.0
                            || this.mob.getRandom().nextFloat() < 0.05F
                    )) {
                    this.pathedTargetX = livingentity.getX();
                    this.pathedTargetY = livingentity.getY();
                    this.pathedTargetZ = livingentity.getZ();
                    this.ticksUntilNextPathRecalculation = 4 + this.mob.getRandom().nextInt(7);
                    if (this.canPenalize) {
                        this.ticksUntilNextPathRecalculation = this.ticksUntilNextPathRecalculation + this.failedPathFindingPenalty;
                        if (this.mob.getNavigation().getPath() != null) {
                            Node finalPathPoint = this.mob.getNavigation().getPath().getEndNode();
                            if (finalPathPoint != null
                                && livingentity.distanceToSqr(finalPathPoint.x, finalPathPoint.y, finalPathPoint.z) < 1.0) {
                                this.failedPathFindingPenalty = 0;
                            } else {
                                this.failedPathFindingPenalty += 10;
                            }
                        } else {
                            this.failedPathFindingPenalty += 10;
                        }
                    }

                    if (d0 > 1024.0) {
                        this.ticksUntilNextPathRecalculation += 10;
                    } else if (d0 > 256.0) {
                        this.ticksUntilNextPathRecalculation += 5;
                    }

                    if (!this.mob.getNavigation().moveTo(livingentity, this.speedModifier)) {
                        this.ticksUntilNextPathRecalculation += 15;
                    }

                    this.ticksUntilNextPathRecalculation = this.adjustedTickDelay(this.ticksUntilNextPathRecalculation);
                }

                this.ticksUntilNextAttack = Math.max(this.ticksUntilNextAttack - 1, 0);
                this.checkAndPerformAttack(livingentity, d0);
            }
        }

        protected void checkAndPerformAttack(LivingEntity pEnemy, double pDistToEnemySqr) {
            double d0 = this.getAttackReachSqr(pEnemy);
            if (pDistToEnemySqr <= d0 && this.ticksUntilNextAttack <= 0) {
                this.resetAttackCooldown();
                this.mob.swing(InteractionHand.MAIN_HAND);
                this.mob.doHurtTarget(pEnemy);
            }
        }

        protected void resetAttackCooldown() {
            this.ticksUntilNextAttack = this.adjustedTickDelay(this.attackRate);
        }

        protected boolean isTimeToAttack() {
            return this.ticksUntilNextAttack <= 0;
        }

        protected int getTicksUntilNextAttack() {
            return this.ticksUntilNextAttack;
        }

        protected int getAttackInterval() {
            return this.adjustedTickDelay(this.attackRate);
        }

        protected double getAttackReachSqr(LivingEntity pAttackTarget) {
            return (this.mob.getBbWidth() * 2.0F * this.mob.getBbWidth() * 2.0F + pAttackTarget.getBbWidth()) * this.reachMultiplier;
        }
    }

    public class CastSpellAtTargetGoal extends Goal {
        private final double moveSpeedAmp;
        private final float maxAttackDistance;
        private final float minAttackDistance;
        private final int attackCooldown;
        private int seeTime;
        private boolean strafingClockwise;
        private boolean strafingBackwards;
        private int strafingTime = -1;
        private ItemStack spell;
        private final int actionId;
        private Predicate<BossMonster<?>> additionalUsePredicate;
        private Predicate<LivingEntity> targetPredicate;
        private boolean interruptable = true;
        private int maximumChannelTime = -1;
        private final boolean randomThreatTarget;
        private LivingEntity target;
        private boolean isWaitingOnAnim = false;
        private final int effectDelayTicks;
        private final int resetTicks;
        private final Runnable startCallback;
        private final Runnable resetCallback;
        private final Predicate<BossMonster<?>> precastCallback;

        public CastSpellAtTargetGoal(
            ItemStack spell,
            double moveSpeedAmpIn,
            int attackCooldownIn,
            float maxAttackDistanceIn,
            float minAttackDistanceIn,
            boolean randomTargetFromThreatTable,
            int cooldownId,
            int delayTicks,
            int resetTicks,
            Runnable startCallback,
            Runnable resetCallback,
            Predicate<BossMonster<?>> precastCallback
        ) {
            this.moveSpeedAmp = moveSpeedAmpIn;
            this.maxAttackDistance = maxAttackDistanceIn * maxAttackDistanceIn;
            this.minAttackDistance = minAttackDistanceIn * minAttackDistanceIn;
            this.spell = spell;
            this.actionId = cooldownId;
            this.attackCooldown = attackCooldownIn;
            this.effectDelayTicks = delayTicks;
            this.resetTicks = resetTicks;
            this.resetCallback = resetCallback;
            this.startCallback = startCallback;
            this.precastCallback = precastCallback;
            this.randomThreatTarget = randomTargetFromThreatTable;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        public BossMonster<T>.CastSpellAtTargetGoal setUsePredicate(Predicate<BossMonster<?>> predicate) {
            this.additionalUsePredicate = predicate;
            return this;
        }

        public BossMonster<T>.CastSpellAtTargetGoal setTargetPredicate(Predicate<LivingEntity> targetPredicate) {
            this.targetPredicate = targetPredicate;
            return this;
        }

        public BossMonster<T>.CastSpellAtTargetGoal setUninterruptable() {
            this.interruptable = false;
            return this;
        }

        public BossMonster<T>.CastSpellAtTargetGoal setChannelTime(int ticks) {
            this.maximumChannelTime = ticks;
            return this;
        }

        public boolean isInterruptable() {
            return this.interruptable;
        }

        public boolean canUse() {
            boolean hasTarget = BossMonster.this.getTarget() != null;
            boolean notOnCooldown = !BossMonster.this.isOnCooldown(this.actionId) && !BossMonster.this.isOnCooldown(1);
            boolean closeEnough = hasTarget && BossMonster.this.getTarget().distanceToSqr(BossMonster.this) >= this.minAttackDistance;
            return notOnCooldown && closeEnough && (this.additionalUsePredicate == null || this.additionalUsePredicate.test(BossMonster.this));
        }

        public boolean canContinueToUse() {
            if (this.target == null
                || this.target.isDeadOrDying()
                || this.target.position().distanceToSqr(BossMonster.this.position()) > BossMonster.this.getAttributeValue(Attributes.FOLLOW_RANGE)) {
                return false;
            } else if (BossMonster.this.isUsingItem()) {
                return BossMonster.this.getUseItemRemainingTicks() > 0;
            } else if (this.isWaitingOnAnim) {
                return true;
            } else {
                return !BossMonster.this.isOnCooldown(this.actionId) ? false : this.canUse() || !BossMonster.this.getNavigation().isDone();
            }
        }

        public void start() {
            super.start();
            this.target = null;
            if (this.randomThreatTarget) {
                for (int i = 0; i < 5; i++) {
                    this.target = BossMonster.this.getRandomThreatTableTarget(BossMonster.this.getAttributeValue(Attributes.FOLLOW_RANGE), this.targetPredicate);
                }
            }

            if (this.target == null) {
                this.target = BossMonster.this.getTarget();
            }

            if (this.startCallback != null) {
                this.startCallback.run();
            }
        }

        public void stop() {
            super.stop();
            this.target = null;
            BossMonster.this.setCooldown(this.actionId, this.attackCooldown);
            this.seeTime = 0;
            this.isWaitingOnAnim = false;
            BossMonster.this.stopUsingItem();
        }

        public void tick() {
            if (this.target == null) {
                this.stop();
            } else if (!this.isWaitingOnAnim && (this.maximumChannelTime <= -1 || !BossMonster.this.isUsingItem())) {
                LivingEntity livingentity = BossMonster.this.getTarget();
                if (livingentity != null) {
                    double d0 = BossMonster.this.distanceToSqr(livingentity.getX(), livingentity.getY(), livingentity.getZ());
                    boolean canSee = BossMonster.this.getSensing().hasLineOfSight(livingentity);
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
                        BossMonster.this.getNavigation().stop();
                        this.strafingTime++;
                    } else {
                        BossMonster.this.getNavigation().moveTo(livingentity, this.moveSpeedAmp);
                        this.strafingTime = -1;
                    }

                    if (this.strafingTime >= 20) {
                        if (BossMonster.this.getRandom().nextFloat() < 0.3) {
                            this.strafingClockwise = !this.strafingClockwise;
                        }

                        if (BossMonster.this.getRandom().nextFloat() < 0.3) {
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

                        BossMonster.this.getMoveControl().strafe(this.strafingBackwards ? -0.5F : 0.5F, this.strafingClockwise ? 0.5F : -0.5F);
                        BossMonster.this.lookAt(livingentity, 30.0F, 30.0F);
                    } else {
                        BossMonster.this.getLookControl().setLookAt(livingentity, 30.0F, 30.0F);
                    }

                    if (!canSee && this.seeTime < -60) {
                        this.stop();
                    } else if (canSee) {
                        LivingEntity cachedTarget = this.target;
                        boolean runDelay = true;
                        if (this.precastCallback != null) {
                            runDelay = this.precastCallback.test(BossMonster.this);
                        }

                        BossMonster.this.navigation.stop();
                        if (runDelay) {
                            BossMonster.this.setTimer(
                                "cast",
                                this.effectDelayTicks,
                                () -> {
                                    SpellRecipe recipe = SpellRecipe.fromNBT(Nbt.getTag(this.spell));
                                    if (recipe.isValid() && cachedTarget != null) {
                                        Vec3 origin = BossMonster.this.position().add(0.0, BossMonster.this.getEyeHeight(), 0.0);
                                        Vec3 targetPos = cachedTarget.position().add(0.0, cachedTarget.getEyeHeight(), 0.0);
                                        Vec3 targetVelocity = cachedTarget.position()
                                            .subtract(cachedTarget.xOld, cachedTarget.yOld, cachedTarget.zOld);
                                        targetVelocity = targetVelocity.subtract(0.0, cachedTarget.getAttribute(Attributes.GRAVITY).getValue(), 0.0);
                                        if (cachedTarget.onGround()) {
                                            targetVelocity = targetVelocity.add(0.0, -targetVelocity.y, 0.0);
                                        }

                                        double distance = origin.distanceTo(targetPos);
                                        double speed = recipe.getShape().getValue(Attribute.SPEED);
                                        int ticksToArrive = (int)Math.round(distance / speed);
                                        if (recipe.isChanneled()) {
                                            BossMonster.this.setItemInHand(InteractionHand.MAIN_HAND, this.spell.copy());
                                            BossMonster.this.startUsingItem(InteractionHand.MAIN_HAND);
                                        }

                                        Vec3 adjustedTargetPos = targetPos.add(targetVelocity.scale(ticksToArrive));
                                        Vec3 delta = adjustedTargetPos.subtract(origin).normalize();
                                        SpellTarget targetHint = new SpellTarget(cachedTarget);
                                        SpellCaster.Affect(
                                            this.spell,
                                            SpellRecipe.fromNBT(Nbt.getTag(this.spell)),
                                            BossMonster.this.level(),
                                            new SpellSource(BossMonster.this, InteractionHand.MAIN_HAND, origin, delta),
                                            targetHint
                                        );
                                    }
                                }
                            );
                        }

                        BossMonster.this.setTimer("reset", this.resetTicks, () -> {
                            this.isWaitingOnAnim = false;
                            if (this.resetCallback != null) {
                                this.resetCallback.run();
                            }
                        });
                        this.isWaitingOnAnim = true;
                    }
                }
            } else {
                BossMonster.this.navigation.stop();
                if (this.target != null) {
                    BossMonster.this.lookAt(Anchor.FEET, this.target.position());
                }
            }
        }
    }

    class DoNothingGoal extends Goal {
        private final int actionId;

        public DoNothingGoal() {
            this(-1);
        }

        public DoNothingGoal(int actionId) {
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP, Flag.LOOK));
            this.actionId = actionId;
        }

        public boolean canUse() {
            return this.actionId == -1 ? BossMonster.this.getInvulnerableTicks() > 0 : BossMonster.this.flagSet(this.actionId);
        }
    }

    public class ThreatTableHurtByTargetGoal extends TargetGoal {
        private boolean alertSameType;
        private int timestamp;
        private final Class<?>[] toIgnoreDamage;
        private Class<?>[] toIgnoreAlert;

        public ThreatTableHurtByTargetGoal(PathfinderMob owner, Class<?>... ignoreDamageFrom) {
            super(owner, true);
            this.toIgnoreDamage = ignoreDamageFrom;
            this.setFlags(EnumSet.of(Flag.TARGET));
        }

        public boolean canUse() {
            int i = this.mob.getLastHurtByMobTimestamp();
            LivingEntity livingentity = this.mob.getLastHurtByMob();
            if (i != this.timestamp && livingentity != null) {
                if (livingentity.getType() == EntityType.PLAYER && this.mob.level().getGameRules().getBoolean(GameRules.RULE_UNIVERSAL_ANGER)) {
                    return false;
                }

                for (Class<?> oclass : this.toIgnoreDamage) {
                    if (oclass.isAssignableFrom(livingentity.getClass())) {
                        return false;
                    }
                }

                if (this.canAttack(livingentity, BossMonster.HURT_BY_TARGETING)) {
                    return BossMonster.this.threat.shouldSwitchTarget(BossMonster.this.getTarget(), livingentity);
                }
            }

            return false;
        }

        public BossMonster<T>.ThreatTableHurtByTargetGoal setAlertOthers(Class<?>... p_220794_1_) {
            this.alertSameType = true;
            this.toIgnoreAlert = p_220794_1_;
            return this;
        }

        public void start() {
            this.mob.setTarget(this.mob.getLastHurtByMob());
            this.targetMob = this.mob.getTarget();
            this.timestamp = this.mob.getLastHurtByMobTimestamp();
            this.unseenMemoryTicks = 300;
            if (this.alertSameType) {
                this.alertOthers();
            }

            super.start();
        }

        protected void alertOthers() {
            double d0 = this.getFollowDistance();
            AABB axisalignedbb = AABB.unitCubeFromLowerCorner(this.mob.position()).inflate(d0, 10.0, d0);

            label56:
            for (Mob mobentity : this.mob.level().getEntitiesOfClass(this.mob.getClass(), axisalignedbb)) {
                if (this.mob != mobentity
                    && mobentity.getTarget() == null
                    && (!(this.mob instanceof TamableAnimal) || ((TamableAnimal)this.mob).getOwner() == ((TamableAnimal)mobentity).getOwner())
                    && !mobentity.isAlliedTo(this.mob.getLastHurtByMob())) {
                    if (this.toIgnoreAlert != null) {
                        boolean flag = false;
                        Class[] var8 = this.toIgnoreAlert;
                        int var9 = var8.length;
                        int var10 = 0;

                        while (true) {
                            if (var10 < var9) {
                                Class<?> oclass = var8[var10];
                                if (mobentity.getClass() != oclass) {
                                    var10++;
                                    continue;
                                }

                                flag = true;
                            }

                            if (!flag) {
                                break;
                            }
                            continue label56;
                        }
                    }

                    this.alertOther(mobentity, this.mob.getLastHurtByMob());
                }
            }
        }

        protected void alertOther(Mob other, LivingEntity target) {
            other.setTarget(target);
        }
    }
}
