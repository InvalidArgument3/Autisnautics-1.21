package com.mna.entities.faction;

import com.mna.api.entities.IFactionEnemy;
import com.mna.api.entities.ai.TargetEnemyFactionGoal;
import com.mna.api.faction.IFaction;
import com.mna.api.particles.MAParticleType;
import com.mna.api.particles.ParticleInit;
import com.mna.api.sound.SFX;
import com.mna.api.spells.targeting.SpellTargetHelper;
import com.mna.capabilities.playerdata.progression.PlayerProgressionProvider;
import com.mna.effects.EffectInit;
import com.mna.entities.EntityInit;
import com.mna.entities.faction.base.BaseFlyingFactionMob;
import com.mna.factions.Factions;
import java.util.ArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.animation.AnimationController.SoundKeyframeHandler;
import software.bernie.geckolib.animation.keyframe.event.SoundKeyframeEvent;
import software.bernie.geckolib.animation.PlayState;
import com.mna.port.Effects;
import com.mna.port.ItemHelper;
import com.mna.port.capabilities.Opt;

public class Chatterer extends BaseFlyingFactionMob<Chatterer> implements SoundKeyframeHandler<Chatterer> {
    private static final EntityDataAccessor<Integer> TARGET_ID = SynchedEntityData.defineId(Chatterer.class, EntityDataSerializers.INT);
    private static final int CHATTER_ID = 1000;
    private static final int PARALYZE_DIST = 10;

    public Chatterer(EntityType<? extends Chatterer> type, Level world) {
        super(type, world);
        this.randomFlyCooldown = 220;
    }

    public Chatterer(Level world) {
        this(EntityInit.CHATTERER.get(), world);
    }

    private void checkForParalysis() {
        if (!this.level().isClientSide()) {
            ArrayList<Player> players = new ArrayList<>();
            this.level().players().forEach(px -> {
                double dist = px.distanceToSqr(this);
                boolean isBlind = px.hasEffect(MobEffects.BLINDNESS);
                if (!isBlind) {
                    if (dist < 100.0 && px.isAlive()) {
                        if (this.getRaidTarget() == px) {
                            players.add(px);
                        } else if (!px.isCreative() && !px.isSpectator()) {
                            Opt.of(PlayerProgressionProvider.get(px)).ifPresent(pr -> {
                                if (pr.getAlliedFaction() != Factions.UNDEAD) {
                                    players.add(px);
                                }
                            });
                        }
                    }
                }
            });

            for (Player p : players) {
                EntityHitResult hitResult = SpellTargetHelper.rayTraceEntities(
                    this.level(), p, p.getEyePosition(), p.getEyePosition().add(p.getForward().scale(10.0)), p.getBoundingBox().inflate(10.0), e -> e == this
                );
                if (p.hasEffect(MobEffects.GLOWING) || hitResult != null && hitResult.getType() == Type.ENTITY) {
                    this.setAction(Chatterer.Action.PARALYZED);
                    this.addEffect(new MobEffectInstance(Effects.holder(EffectInit.GRAVITY_WELL.get()), 60));
                    this.setTimer("paralyze", 60, () -> {
                        this.setAction(Chatterer.Action.IDLE);
                        this.checkForParalysis();
                    }, false);
                    return;
                }
            }

            if (this.getAction() == Chatterer.Action.PARALYZED) {
                this.setAction(Chatterer.Action.IDLE);
            }
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().getGameTime() % 10L == 0L) {
            this.checkForParalysis();
        }

        if (this.level().isClientSide() && this.getAction() != Chatterer.Action.PARALYZED) {
            RandomSource random = this.level().getRandom();
            Vec3 pos = this.position().add(this.getForward().scale(-0.25));

            for (int i = 0; i < 30; i++) {
                int color = random.nextInt(50);
                this.level()
                    .addParticle(
                        new MAParticleType(ParticleInit.ENDER_VELOCITY.get())
                            .setColor(color, color, color)
                            .setMaxAge(10 + random.nextInt(10))
                            .setScale(0.05F + (float)(random.nextGaussian() * 0.05)),
                        pos.x - 0.1 + random.nextGaussian() * 0.2 + this.getDeltaMovement().x,
                        pos.y - 0.35 + random.nextGaussian() * 0.2 + this.getDeltaMovement().y,
                        pos.z - 0.1 + random.nextGaussian() * 0.2 + this.getDeltaMovement().z,
                        0.0,
                        0.0,
                        0.0
                    );
            }
        }
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        this.goalSelector.addGoal(2, new Chatterer.SummonReinforcements());
        this.goalSelector.addGoal(3, new Chatterer.Chatter());
    }

    @Override
    protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(TARGET_ID, -1);
    }
    public static Builder getGlobalAttributes() {
        return Mob.createMobAttributes()
            .add(Attributes.MAX_HEALTH, 12.0)
            .add(Attributes.MOVEMENT_SPEED, 0.55F)
            .add(Attributes.ATTACK_DAMAGE, 1.0)
            .add(Attributes.ATTACK_SPEED, 40.0)
            .add(Attributes.ATTACK_KNOCKBACK, 0.0)
            .add(Attributes.FOLLOW_RANGE, 32.0)
            .add(Attributes.KNOCKBACK_RESISTANCE, -1.0);
    }

    public static boolean canSpawnPredicate(EntityType<? extends Chatterer> type, ServerLevelAccessor worldIn, MobSpawnType reason, BlockPos pos, RandomSource randomIn) {
        return IFactionEnemy.canMnASpawn(worldIn, pos)
            && worldIn.getDifficulty() != Difficulty.PEACEFUL
            && Monster.isDarkEnoughToSpawn(worldIn, pos, randomIn)
            && pos.getY() < worldIn.getMinBuildHeight() + 64
            && checkMobSpawnRules(type, worldIn, reason, pos, randomIn);
    }

    @Override
    public IFaction getFaction() {
        return Factions.UNDEAD;
    }

    @Override
    public CompoundTag getPacketData() {
        return new CompoundTag();
    }

    @Override
    public void handlePacketData(CompoundTag nbt) {
    }

    private Chatterer.Action getAction() {
        int ordinal = (this.getStateFlag() & 2040) >> 3 & 0xFF;
        return ordinal >= Chatterer.Action.values().length ? Chatterer.Action.IDLE : Chatterer.Action.values()[ordinal];
    }

    private void setAction(Chatterer.Action action) {
        byte ordinal = (byte)((action.ordinal() & 0xFF) << 3);
        int flag = this.getStateFlag();
        flag &= -2041;
        flag |= ordinal;
        this.setState(flag);
    }

    @Override
    protected float keepDistanceFromAttackTarget() {
        return 6.0F;
    }

    @Override
    protected void addControllerListeners(AnimationController<Chatterer> controller) {
        controller.transitionLength(2);
        controller.setSoundKeyframeHandler(this);
    }

    @Override
    protected PlayState handleAnimState(AnimationState<? extends BaseFlyingFactionMob<?>> state) {
        RawAnimation builder = RawAnimation.begin();
        if (this.getAction() != Chatterer.Action.IDLE) {
            switch (this.getAction()) {
                case CHATTERING:
                    builder.thenPlay("animation.chatterer.chatter");
                    break;
                case DESTRUCTING:
                    builder.thenPlayAndHold("animation.chatterer.destruct");
                    break;
                case PARALYZED:
                    builder.thenPlay("animation.chatterer.paralyzed");
            }
        }

        if (builder.getAnimationStages().size() == 0) {
            if (this.getDeltaMovement().length() > 0.1F) {
                builder.thenLoop("animation.chatterer.move");
            } else if (this.getTarget() != null && this.getTarget().isAlive()) {
                builder.thenLoop("animation.chatterer.idle_hostile");
            } else {
                builder.thenLoop("animation.chatterer.idle");
            }
        }

        return state.setAndContinue(builder);
    }

    @Override
    public void handle(SoundKeyframeEvent<Chatterer> event) {
        if (event.getKeyframeData().getSound().contains("click")) {
            this.level()
                .playLocalSound(
                    this.getX(),
                    this.getY(),
                    this.getZ(),
                    SFX.Entity.Chatterer.CLACK,
                    this.getSoundSource(),
                    1.0F,
                    (float)(0.95 + Math.random() * 0.1),
                    false
                );
        }
    }

    public enum Action {
        IDLE,
        CHATTERING,
        PARALYZED,
        DESTRUCTING;
    }

    private class Chatter extends Goal {
        public boolean canUse() {
            if (!Chatterer.this.isOnCooldown(1000) && Chatterer.this.getTarget() != null && Chatterer.this.getAction() == Chatterer.Action.IDLE) {
                LivingEntity target = Chatterer.this.getTarget();
                if (Chatterer.this.distanceTo(target) > 8.0F) {
                    return false;
                } else if (!target.hasEffect(MobEffects.BLINDNESS)) {
                    return true;
                } else if (Chatterer.this.getTier() > 0 && !target.hasEffect(Effects.holder(EffectInit.FORTIFICATION.get()))) {
                    return true;
                } else {
                    return Chatterer.this.getTier() == 1 && !target.hasEffect(MobEffects.POISON)
                        ? true
                        : Chatterer.this.getTier() == 2 && !target.hasEffect(MobEffects.WITHER);
                }
            } else {
                return false;
            }
        }

        public boolean canContinueToUse() {
            return false;
        }

        public void start() {
            Chatterer.this.setCooldown(1000, 60);
            Chatterer.this.setAction(Chatterer.Action.CHATTERING);
            LivingEntity target = Chatterer.this.getTarget();
            Chatterer.this.setTimer("chatter", 36, () -> {
                if (Chatterer.this.getAction() == Chatterer.Action.CHATTERING) {
                    Chatterer.this.setAction(Chatterer.Action.IDLE);
                    if (!(Chatterer.this.distanceTo(target) > 8.0F)) {
                        if (!target.hasEffect(MobEffects.BLINDNESS)) {
                            Chatterer.this.setCooldown(1000, 80);
                            target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 300, 0));
                        } else if (Chatterer.this.getTier() > 0 && !target.hasEffect(Effects.holder(EffectInit.FORTIFICATION.get()))) {
                            Chatterer.this.setCooldown(1000, 100);
                            target.addEffect(new MobEffectInstance(Effects.holder(EffectInit.FORTIFICATION.get()), 200, 0));
                        } else if (Chatterer.this.getTier() == 1 && !target.hasEffect(MobEffects.POISON)) {
                            Chatterer.this.setCooldown(1000, 100);
                            target.addEffect(new MobEffectInstance(MobEffects.POISON, 200, 1));
                        } else if (Chatterer.this.getTier() == 2 && !target.hasEffect(MobEffects.WITHER)) {
                            Chatterer.this.setCooldown(1000, 100);
                            target.addEffect(new MobEffectInstance(MobEffects.WITHER, 200, 1));
                        }
                    }
                }
            });
        }
    }

    private class SummonReinforcements extends Goal {
        public boolean canUse() {
            if (Chatterer.this.getTarget() != null && Chatterer.this.getAction() == Chatterer.Action.IDLE) {
                LivingEntity target = Chatterer.this.getTarget();
                if (Chatterer.this.distanceTo(target) > 16.0F) {
                    return false;
                } else if (!target.hasEffect(MobEffects.BLINDNESS)) {
                    return false;
                } else if (Chatterer.this.getTier() > 0 && !target.hasEffect(Effects.holder(EffectInit.FORTIFICATION.get()))) {
                    return false;
                } else {
                    return Chatterer.this.getTier() == 1 && !target.hasEffect(MobEffects.POISON)
                        ? false
                        : Chatterer.this.getTier() != 2 || target.hasEffect(MobEffects.WITHER);
                }
            } else {
                return false;
            }
        }

        public boolean canContinueToUse() {
            return false;
        }

        public void start() {
            Chatterer.this.setAction(Chatterer.Action.DESTRUCTING);
            if (!Chatterer.this.level().isClientSide()) {
                Chatterer.this.setTimer("destruct", 75, () -> {
                    int tier = Chatterer.this.getTier();
                    int numSkeletons = 0;
                    int numZombies = 0;
                    ArrayList<Mob> spawns = new ArrayList<>();
                    spawns.add(new SkeletonAssassin(Chatterer.this.level()));
                    if (tier == 0) {
                        numZombies = 1 + (int)(Math.random() * 2.0);
                    } else if (tier == 1) {
                        numZombies = 1 + (int)(Math.random() * 2.0);
                        numSkeletons = 1 + (int)(Math.random() * 1.0);
                    } else {
                        numZombies = 1 + (int)(Math.random() * 3.0);
                        numSkeletons = 1 + (int)(Math.random() * 2.0);
                        if (Math.random() < 0.5) {
                            spawns.add(new HulkingZombie(Chatterer.this.level()));
                        }
                    }

                    for (int i = 0; i < numZombies; i++) {
                        spawns.add(new Zombie(Chatterer.this.level()));
                    }

                    for (int i = 0; i < numSkeletons; i++) {
                        Skeleton skeleton = new Skeleton(EntityType.SKELETON, Chatterer.this.level());
                        skeleton.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
                        spawns.add(skeleton);
                    }

                    spawns.forEach(z -> {
                        z.setPos(Chatterer.this.position().add(-1.0 + Math.random() * 2.0, 0.0, -1.0 + Math.random() * 2.0));
                        z.setTarget(Chatterer.this.getTarget());
                        z.targetSelector.removeAllGoals(g -> true);
                        z.targetSelector.addGoal(0, new TargetEnemyFactionGoal(z, LivingEntity.class, true, true, Factions.UNDEAD));
                        Chatterer.this.level().addFreshEntity(z);
                    });
                    Chatterer.this.discard();
                });
            }
        }
    }
}
