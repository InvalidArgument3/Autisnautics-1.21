package com.mna.entities.boss;

import com.mna.api.sound.SFX;
import com.mna.api.timing.DelayedEventQueue;
import com.mna.api.timing.TimedDelayedEvent;
import com.mna.entities.EntityInit;
import com.mna.entities.IAnimPacketSync;
import com.mna.entities.boss.attacks.PumpkinKingEntangle;
import com.mna.entities.boss.attacks.PumpkinKingIncinerate;
import com.mna.network.ServerMessageDispatcher;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent.BossBarColor;
import net.minecraft.world.BossEvent.BossBarOverlay;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.Goal.Flag;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.entity.IEntityWithComplexSpawn;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.animation.PlayState;
import com.mna.port.ItemHelper;

public class PumpkinKing extends BossMonster<PumpkinKing> implements IEntityWithComplexSpawn, IAnimPacketSync<PumpkinKing> {
    private final ServerBossEvent bossEvent = (ServerBossEvent)new ServerBossEvent(this.getDisplayName(), BossBarColor.YELLOW, BossBarOverlay.PROGRESS).setDarkenScreen(true);
    private static final Predicate<Player> randomPlayerFlyable = p -> p.getAbilities().flying || !p.onGround();
    private static final String INSTRUCTION_DAMAGE = "damage";
    private static final String INSTRUCTION_ENTANGLE = "entangle";
    private static final String INSTRUCTION_INCINERATE = "incinerate";
    private static final int ENTANGLE_CD = 300;
    private static final int INCINERATE_CD = 300;
    private static final int ATTACK_CD = 20;
    private int entangleCooldown = 0;
    private int incinerateCooldown = 0;
    private int attackCooldown = 0;
    private boolean isAttacking = false;
    private boolean leftHandPunch = false;
    private boolean isEntangling = false;
    private boolean isIncinerating = false;

    public PumpkinKing(EntityType<? extends PumpkinKing> type, Level world) {
        super(type, world);
    }

    public PumpkinKing(Level world) {
        this(EntityInit.PUMPKIN_KING.get(), world);
    }

    protected void registerGoals() {
        this.goalSelector.addGoal(0, new BossMonster.DoNothingGoal());
        this.goalSelector.addGoal(1, new PumpkinKing.EntangleGoal());
        this.goalSelector.addGoal(1, new PumpkinKing.IncinerateGoal());
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, this.getAttributeValue(Attributes.MOVEMENT_SPEED), false));
        this.goalSelector.addGoal(5, new RandomStrollGoal(this, 0.35F));
        this.goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, le -> true));
    }

    @Override
    public void tick() {
        super.tick();
        this.entangleCooldown--;
        this.incinerateCooldown--;
        this.attackCooldown--;
    }

    public boolean doHurtTarget(Entity entityIn) {
        if (!this.isAttacking && this.attackCooldown <= 0) {
            this.playSound(SFX.Entity.PumpkinKing.ATTACK, this.getSoundVolume(), this.getVoicePitch());
            DelayedEventQueue.pushEvent(this.level(), new TimedDelayedEvent<>("damage", 10, entityIn, this::handleDelayCallback));
            DelayedEventQueue.pushEvent(this.level(), new TimedDelayedEvent<>("resetattack", 15, "", this::handleDelayCallback));
            this.isAttacking = true;
            this.leftHandPunch = Math.random() < 0.5;
            ServerMessageDispatcher.sendEntityStateMessage(this);
            return true;
        } else {
            return true;
        }
    }

    @Override
    protected ServerBossEvent getBossEvent() {
        return this.bossEvent;
    }

    private void handleDelayCallback(String identifier, Entity entity) {
        if (!this.level().isClientSide() && this.isAlive()) {
            switch (identifier) {
                case "damage":
                    this.damageEntity(entity);
                    break;
                case "incinerate":
                    ArrayList<Player> attacked = new ArrayList<>();

                    for (int i = 0; i < 10; i++) {
                        Player playerx = this.getRandomNearbyPlayer(null);
                        if (playerx == null) {
                            return;
                        }

                        if (!attacked.contains(playerx)) {
                            this.spawnIncinerate(playerx);
                            attacked.add(playerx);
                        }

                        if (attacked.size() >= 4 || attacked.size() == this.level().players().size()) {
                            return;
                        }
                    }
                    break;
                case "entangle":
                    Player player = this.getRandomNearbyPlayer(randomPlayerFlyable);
                    if (player != null) {
                        this.spawnEntangle(player);
                    }
            }
        }
    }

    private void spawnIncinerate(Player player) {
        PumpkinKingIncinerate incinerate = new PumpkinKingIncinerate(this.level());
        incinerate.setPos(player.getX(), player.getY(), player.getZ());
        this.level().addFreshEntity(incinerate);
    }

    private void spawnEntangle(Player player) {
        BlockPos spawnPos = player.blockPosition();
        int offsetAmount = 10;
        spawnPos = spawnPos.offset(-offsetAmount + (int)(Math.random() * offsetAmount * 2.0), 0, -offsetAmount + (int)(Math.random() * offsetAmount * 2.0));

        while (spawnPos.getY() > 0 && this.level().isEmptyBlock(spawnPos)) {
            spawnPos = spawnPos.below();
        }

        spawnPos = spawnPos.above();
        PumpkinKingEntangle entangle = new PumpkinKingEntangle(this.level());
        entangle.setPos(spawnPos.getX() + 0.5F, spawnPos.getY(), spawnPos.getZ() + 0.5F);
        entangle.setTarget(player);
        this.level().addFreshEntity(entangle);
    }

    public boolean damageEntity(Entity entityIn) {
        float f = (float)this.getAttributeValue(Attributes.ATTACK_DAMAGE);
        float f1 = (float)this.getAttributeValue(Attributes.ATTACK_KNOCKBACK);
        if (entityIn instanceof LivingEntity) {
            if (this.level() instanceof net.minecraft.server.level.ServerLevel _sl) {
                f = EnchantmentHelper.modifyDamage(_sl, this.getMainHandItem(), entityIn, this.damageSources().mobAttack(this), f);
                f1 = EnchantmentHelper.modifyKnockback(_sl, this.getMainHandItem(), entityIn, this.damageSources().mobAttack(this), f1);
            }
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

            if (entityIn instanceof Player playerentity) {
                this.maybeDisableShield(playerentity, playerentity.isUsingItem() ? playerentity.getUseItem() : ItemStack.EMPTY);
            }

            if (this.level() instanceof net.minecraft.server.level.ServerLevel _sl) {
                EnchantmentHelper.doPostAttackEffects(_sl, entityIn, this.damageSources().mobAttack(this));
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

    private void handleDelayCallback(String identifier, String data) {
        if (!this.level().isClientSide()) {
            this.isAttacking = false;
            if (this.isEntangling) {
                this.entangleCooldown = 300;
                if (this.incinerateCooldown <= 0) {
                    this.incinerateCooldown = 37;
                }

                this.isEntangling = false;
            } else if (this.isIncinerating) {
                this.incinerateCooldown = 300;
                this.isIncinerating = false;
            } else {
                this.attackCooldown = 20;
            }

            ServerMessageDispatcher.sendEntityStateMessage(this);
        }
    }

    @Override
    public CompoundTag getPacketData() {
        CompoundTag nbt = new CompoundTag();
        nbt.putBoolean("attacking", this.isAttacking);
        nbt.putBoolean("entangling", this.isEntangling);
        nbt.putBoolean("incinerating", this.isIncinerating);
        nbt.putBoolean("left_hand_punch", this.leftHandPunch);
        return nbt;
    }

    @Override
    public void handlePacketData(CompoundTag nbt) {
        this.isAttacking = nbt.getBoolean("attacking");
        this.isEntangling = nbt.getBoolean("entangling");
        this.isIncinerating = nbt.getBoolean("incinerating");
        this.leftHandPunch = nbt.getBoolean("left_hand_punch");
    }

    @Override
    public void setupSpawn() {
        this.setInvulnerableTicks(79);
        this.setHealth(this.getMaxHealth() / 3.0F);
        this.playSound(SFX.Entity.PumpkinKing.SPAWN, this.getSoundVolume(), this.getVoicePitch());
    }

    @Override
    public ResourceLocation getArenaStructureID() {
        return null;
    }

    @Override
    public int getArenaStructureSegment() {
        return -1;
    }

    protected SoundEvent getAmbientSound() {
        return SFX.Entity.PumpkinKing.IDLE;
    }

    protected SoundEvent getDeathSound() {
        return SFX.Entity.PumpkinKing.DEATH;
    }

    protected SoundEvent getHurtSound(DamageSource p_184601_1_) {
        return SFX.Entity.PumpkinKing.HURT;
    }

    @Override
    public boolean hurt(DamageSource type, float amount) {
        if (this.getInvulnerableTicks() > 0 && type.is(DamageTypes.FELL_OUT_OF_WORLD)) {
            return false;
        }

        if (this.isDamageCheaty(type)) {
            this.remove(RemovalReason.DISCARDED);
            return false;
        }

        if (type.is(DamageTypeTags.IS_FREEZING)) {
            amount *= 2.0F;
        }

        if (type.is(DamageTypeTags.IS_FIRE)) {
            amount = (float)(amount * 0.5);
        }

        return super.hurt(type, amount);
    }

    @Override
    protected void customServerAiStep() {
        if (this.getInvulnerableTicks() > 0) {
            int j1 = this.getInvulnerableTicks() - 1;
            if (j1 <= 0) {
                if (!this.isSilent()) {
                    this.level().globalLevelEvent(1023, this.blockPosition(), 0);
                }

                this.heal(this.getMaxHealth());
            }

            this.setInvulnerableTicks(j1);
            if (this.tickCount % 10 == 0) {
                this.heal(25.0F);
            }
        }

        super.customServerAiStep();
    }

    @Override
    protected PlayState handleAnimState(AnimationState<? extends BossMonster<?>> state) {
        if (this.getInvulnerableTicks() > 0) {
            state.getController().transitionLength(0);
            return state.setAndContinue(RawAnimation.begin().thenLoop("animation.PumpkinKing.spawn"));
        } else {
            state.getController().transitionLength(2);
            if (!this.isAttacking) {
                return this.getDeltaMovement().add(0.0, -this.getDeltaMovement().y, 0.0).length() > 0.02F
                    ? state.setAndContinue(RawAnimation.begin().thenLoop("animation.PumpkinKing.walk"))
                    : state.setAndContinue(RawAnimation.begin().thenLoop("animation.PumpkinKing.idle"));
            } else if (this.isIncinerating) {
                return state.setAndContinue(RawAnimation.begin().thenPlay("animation.PumpkinKing.incinerate"));
            } else if (this.isEntangling) {
                return state.setAndContinue(RawAnimation.begin().thenPlay("animation.PumpkinKing.entangle"));
            } else {
                return this.leftHandPunch
                    ? state.setAndContinue(RawAnimation.begin().thenPlay("animation.PumpkinKing.swipe_left").thenLoop("animation.PumpkinKing.idle"))
                    : state.setAndContinue(RawAnimation.begin().thenPlay("animation.PumpkinKing.swipe_right").thenLoop("animation.PumpkinKing.idle"));
            }
        }
    }

    public static Builder getGlobalAttributes() {
        return Monster.createMonsterAttributes()
            .add(Attributes.MAX_HEALTH, 300.0)
            .add(Attributes.MOVEMENT_SPEED, 0.6F)
            .add(Attributes.FOLLOW_RANGE, 40.0)
            .add(Attributes.ARMOR, 4.0);
    }

        @Override
        public void readSpawnData(net.minecraft.network.RegistryFriendlyByteBuf additionalData) {
        this.setYRot(additionalData.readFloat());
        this.yRotO = additionalData.readFloat();
        this.setXRot(additionalData.readFloat());
        this.xRotO = additionalData.readFloat();
        this.yBodyRot = this.getYRot();
        this.yBodyRotO = this.yRotO;
    }

        @Override
        public void writeSpawnData(net.minecraft.network.RegistryFriendlyByteBuf buffer) {
        buffer.writeFloat(this.getYRot());
        buffer.writeFloat(this.yRotO);
        buffer.writeFloat(this.getXRot());
        buffer.writeFloat(this.xRotO);
    }

    public class EntangleGoal extends Goal {
        public EntangleGoal() {
            this.setFlags(EnumSet.of(Flag.JUMP, Flag.LOOK, Flag.MOVE));
        }

        public boolean canUse() {
            return PumpkinKing.this.entangleCooldown <= 0
                && PumpkinKing.this.getTarget() != null
                && !PumpkinKing.this.isAttacking
                && PumpkinKing.this.incinerateCooldown <= 0;
        }

        public void start() {
            PumpkinKing.this.getNavigation().stop();
            PumpkinKing.this.isEntangling = true;
            PumpkinKing.this.isAttacking = true;
            PumpkinKing.this.playSound(SFX.Entity.PumpkinKing.ENTANGLE, PumpkinKing.this.getSoundVolume(), PumpkinKing.this.getVoicePitch());
            DelayedEventQueue.pushEvent(
                PumpkinKing.this.level(), new TimedDelayedEvent<>("entangle", 15, PumpkinKing.this, PumpkinKing.this::handleDelayCallback)
            );
            DelayedEventQueue.pushEvent(
                PumpkinKing.this.level(), new TimedDelayedEvent<>("entangle", 25, PumpkinKing.this, PumpkinKing.this::handleDelayCallback)
            );
            DelayedEventQueue.pushEvent(
                PumpkinKing.this.level(), new TimedDelayedEvent<>("entangle", 35, PumpkinKing.this, PumpkinKing.this::handleDelayCallback)
            );
            DelayedEventQueue.pushEvent(
                PumpkinKing.this.level(), new TimedDelayedEvent<>("entangle", 45, PumpkinKing.this, PumpkinKing.this::handleDelayCallback)
            );
            DelayedEventQueue.pushEvent(PumpkinKing.this.level(), new TimedDelayedEvent<>("resetattack", 60, "", PumpkinKing.this::handleDelayCallback));
            ServerMessageDispatcher.sendEntityStateMessage(PumpkinKing.this);
        }

        public boolean canContinueToUse() {
            return PumpkinKing.this.isEntangling;
        }
    }

    public class IncinerateGoal extends Goal {
        public IncinerateGoal() {
            this.setFlags(EnumSet.of(Flag.JUMP, Flag.LOOK, Flag.MOVE));
        }

        public boolean canUse() {
            return PumpkinKing.this.incinerateCooldown <= 0 && PumpkinKing.this.getTarget() != null && !PumpkinKing.this.isAttacking;
        }

        public void start() {
            PumpkinKing.this.getNavigation().stop();
            PumpkinKing.this.isIncinerating = true;
            PumpkinKing.this.isAttacking = true;
            PumpkinKing.this.playSound(SFX.Entity.PumpkinKing.INCINERATE, PumpkinKing.this.getSoundVolume(), PumpkinKing.this.getVoicePitch());
            DelayedEventQueue.pushEvent(
                PumpkinKing.this.level(), new TimedDelayedEvent<>("incinerate", 65, PumpkinKing.this, PumpkinKing.this::handleDelayCallback)
            );
            DelayedEventQueue.pushEvent(PumpkinKing.this.level(), new TimedDelayedEvent<>("resetattack", 82, "", PumpkinKing.this::handleDelayCallback));
            ServerMessageDispatcher.sendEntityStateMessage(PumpkinKing.this);
        }

        public boolean canContinueToUse() {
            return PumpkinKing.this.isIncinerating;
        }
    }
}
