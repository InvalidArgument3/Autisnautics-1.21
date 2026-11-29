package com.mna.entities.faction;

import com.mna.api.affinity.Affinity;
import com.mna.api.entities.IFactionEnemy;
import com.mna.api.entities.ai.CastSpellAtTargetGoal;
import com.mna.api.faction.IFaction;
import com.mna.api.particles.MAParticleType;
import com.mna.api.particles.ParticleInit;
import com.mna.api.sound.SFX;
import com.mna.api.spells.attributes.Attribute;
import com.mna.api.spells.collections.Components;
import com.mna.api.spells.collections.Shapes;
import com.mna.entities.EntityInit;
import com.mna.entities.ai.FactionTierWrapperGoal;
import com.mna.entities.ai.LerpLeap;
import com.mna.entities.faction.base.BaseFactionMob;
import com.mna.factions.Factions;
import com.mna.items.ItemInit;
import com.mna.network.ServerMessageDispatcher;
import com.mna.spells.crafting.SpellRecipe;
import java.util.ArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.HitResult.Type;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.animation.PlayState;
import com.mna.port.Nbt;
import com.mna.port.ItemHelper;

public class DemonImp extends BaseFactionMob<DemonImp> {
    private static final int ACTION_LEAP = 1000;
    private static final int ACTION_CAST_SPELL = 1001;
    private static final ItemStack Spell_T1 = new ItemStack(ItemInit.SPELL.get());
    private static final ItemStack Spell_T2 = new ItemStack(ItemInit.SPELL.get());
    private static final ItemStack Spell_T3 = new ItemStack(ItemInit.SPELL.get());
    private int castTimer = 0;

    public DemonImp(EntityType<? extends DemonImp> type, Level worldIn) {
        super(type, worldIn);
    }

    public DemonImp(Level worldIn) {
        this(EntityInit.DEMON_IMP.get(), worldIn);
    }

    public static Builder getGlobalAttributes() {
        return Mob.createMobAttributes()
            .add(Attributes.MAX_HEALTH, 20.0)
            .add(Attributes.MOVEMENT_SPEED, 0.6F)
            .add(Attributes.ATTACK_DAMAGE, 6.0)
            .add(Attributes.ATTACK_SPEED, 40.0)
            .add(Attributes.ATTACK_KNOCKBACK, 1.0)
            .add(Attributes.FOLLOW_RANGE, 32.0)
            .add(Attributes.KNOCKBACK_RESISTANCE, 0.0);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide()) {
            for (int i = 0; i < 5; i++) {
                this.level()
                    .addParticle(
                        new MAParticleType(ParticleInit.HELLFIRE.get()),
                        -0.5 + this.getX() + Math.random(),
                        this.getY() + Math.random() * this.getEyeHeight(),
                        -0.5 + this.getZ() + Math.random(),
                        this.getDeltaMovement().x,
                        0.1F,
                        this.getDeltaMovement().z
                    );
            }
        }
    }

    private DemonImp.Action getAction() {
        int ordinal = (this.getStateFlag() & 2040) >> 3 & 0xFF;
        return ordinal >= DemonImp.Action.values().length ? DemonImp.Action.IDLE : DemonImp.Action.values()[ordinal];
    }

    private DemonImp.AttackAction getAttackAction() {
        int ordinal = (this.getStateFlag() & 65535) >> 12 & 15;
        return ordinal >= DemonImp.AttackAction.values().length ? DemonImp.AttackAction.NONE : DemonImp.AttackAction.values()[ordinal];
    }

    private void setAction(DemonImp.Action action) {
        byte ordinal = (byte)((action.ordinal() & 0xFF) << 3);
        int flag = this.getStateFlag();
        flag &= -2041;
        flag |= ordinal;
        this.setState(flag);
    }

    private void setAttackAction(DemonImp.AttackAction action) {
        int ordinal = (action.ordinal() & 15) << 12;
        int flag = this.getStateFlag();
        flag &= -61441;
        flag |= ordinal;
        this.setState(flag);
    }

    public static boolean canSpawnPredicate(EntityType<? extends DemonImp> mobType, LevelAccessor levelAccessor, MobSpawnType spawnType, BlockPos pos, RandomSource rand) {
        return !IFactionEnemy.canMnASpawn(levelAccessor, pos)
            ? false
            : levelAccessor.getDifficulty() != Difficulty.PEACEFUL && levelAccessor.getBlockState(pos.below()).getBlock() != Blocks.NETHER_WART_BLOCK;
    }

    @Override
    protected PlayState handleAnimState(AnimationState<? extends BaseFactionMob<?>> state) {
        RawAnimation builder = RawAnimation.begin();
        if (this.getAction() != DemonImp.Action.IDLE) {
            label26:
            switch (this.getAction()) {
                case ATTACKING:
                    switch (this.getAttackAction()) {
                        case LEFT:
                            builder.thenPlay("animation.model.swipe_left");
                            break label26;
                        case RIGHT:
                            builder.thenPlay("animation.model.swipe_right");
                            break label26;
                        case NONE:
                        case BITE:
                        default:
                            builder.thenPlay("animation.model.bite");
                            break label26;
                    }
                case CAST_SPELL:
                    builder.thenPlay("animation.model.swipe_left");
                    break;
                case LEAP_START:
                    builder.thenPlay("animation.model.leap_start");
                    break;
                case LEAPING:
                    builder.thenPlay("animation.model.leap_loop");
                    break;
                case LEAP_LANDING:
                    builder.thenPlay("animation.model.leap_land");
            }
        }

        if (builder.getAnimationStages().size() == 0) {
            double movementSpeed = this.getDeltaMovement().add(0.0, -this.getDeltaMovement().y, 0.0).length();
            if (movementSpeed > 0.1) {
                builder.thenLoop("animation.model.run");
            } else if (movementSpeed > 0.02) {
                builder.thenLoop("animation.model.walk");
            } else {
                builder.thenLoop("animation.model.idle");
            }
        }

        return state.setAndContinue(builder);
    }

    @Override
    public IFaction getFaction() {
        return Factions.DEMONS;
    }

    @Override
    public void setTier(int tier) {
        super.setTier(tier);
        this.goalSelector.removeAllGoals(g -> g instanceof CastSpellAtTargetGoal);
        ItemStack spell = ItemStack.EMPTY;

        spell = switch (tier) {
            case 1 -> Spell_T2;
            case 2 -> Spell_T3;
            default -> Spell_T1;
        };
        if (!spell.isEmpty()) {
            CastSpellAtTargetGoal<DemonImp> spellGoal = new CastSpellAtTargetGoal<>(this, spell, 0.35, 0, 16.0F)
                .setAttackCooldown(0)
                .setStopCallback(DemonImp::onCastEnd)
                .setStartCallback(DemonImp::onTargetCastStart)
                .setResetCallback(DemonImp::onCastEnd)
                .setCanUseCallback(DemonImp::canCast)
                .setPrecastCallback(DemonImp::onTargetCasting);
            this.goalSelector.addGoal(1, spellGoal);
        }
    }

    private static void onCastEnd(DemonImp entity) {
        entity.setAction(DemonImp.Action.IDLE);
        entity.castTimer = 0;
        entity.setCooldown(1001, 300);
        entity.setCooldown(1000, 60);
    }

    private static void onTargetCastStart(DemonImp entity) {
        entity.setAction(DemonImp.Action.CAST_SPELL);
    }

    private static boolean canCast(DemonImp entity) {
        if (entity.isOnCooldown(1001)) {
            return false;
        } else if (entity.getTarget() != null && !entity.getTarget().isDeadOrDying()) {
            return entity.distanceToSqr(entity.getTarget()) < 9.0
                ? false
                : entity.getAction() == DemonImp.Action.IDLE || entity.getAction() == DemonImp.Action.CAST_SPELL;
        } else {
            return false;
        }
    }

    private static boolean onTargetCasting(DemonImp entity) {
        entity.setAction(DemonImp.Action.CAST_SPELL);
        if (entity.castTimer++ < 5) {
            return false;
        }

        entity.setAction(DemonImp.Action.IDLE);
        return true;
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector
            .addGoal(
                2,
                new FactionTierWrapperGoal(
                    1,
                    this,
                    new LerpLeap<>(
                            this,
                            10,
                            3,
                            t -> this.getTarget() != null
                                && !this.isOnCooldown(1000)
                                && this.distanceTo(this.getTarget()) > 8.0F
                                && this.getSensing().hasLineOfSight(this.getTarget())
                                && this.level()
                                        .clip(new ClipContext(this.getEyePosition(), this.getTarget().getEyePosition(), Block.COLLIDER, Fluid.NONE, (net.minecraft.world.entity.Entity) null))
                                        .getType()
                                    == Type.MISS,
                            e -> {
                                switch (e) {
                                    case DAMAGE:
                                        this.setAction(DemonImp.Action.LEAP_LANDING);
                                        if (this.getTarget() != null) {
                                            this.damageEntity(this.getTarget());
                                        }
                                        break;
                                    case LEAP:
                                        this.setAction(DemonImp.Action.LEAPING);
                                        break;
                                    case START:
                                        this.setAction(DemonImp.Action.LEAP_START);
                                        this.playSound(SFX.Entity.Imp.LEAP, 1.0F, 1.0F);
                                        break;
                                    case STOP:
                                        this.setAction(DemonImp.Action.IDLE);
                                        this.setCooldown(1000, 300);
                                        this.setCooldown(1001, 60);
                                }
                            }
                        )
                        .setLeapSpeed(4.0F)
                        .setEndWaitTicks(4)
                )
            );
        this.goalSelector.addGoal(3, new MeleeAttackGoal(this, this.getAttributeValue(Attributes.MOVEMENT_SPEED), false));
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

    public boolean doHurtTarget(Entity entityIn) {
        if (this.getAction() != DemonImp.Action.IDLE) {
            return false;
        }

        ArrayList<DemonImp.AttackAction> actionPool = new ArrayList<>();
        actionPool.add(DemonImp.AttackAction.LEFT);
        actionPool.add(DemonImp.AttackAction.RIGHT);
        actionPool.add(DemonImp.AttackAction.BITE);
        DemonImp.AttackAction selected = actionPool.get((int)(actionPool.size() * Math.random()));
        this.setAction(DemonImp.Action.ATTACKING);
        this.setAttackAction(selected);
        this.setTimer("", selected.animLength, () -> {
            this.damageEntity(entityIn);
            this.playSound(SFX.Entity.Imp.ATTACK, 1.0F, (float)(0.6 + Math.random() * 0.8));
        });
        this.setTimer("resetattack", selected.resetTime, () -> {
            this.setAttackAction(DemonImp.AttackAction.NONE);
            this.setAction(DemonImp.Action.IDLE);
        });
        ServerMessageDispatcher.sendEntityStateMessage(this);
        this.playSound(SFX.Entity.Imp.ATTACK, 1.0F, (float)(0.9 + Math.random() * 0.2));
        return true;
    }

    @Override
    public void die(DamageSource cause) {
        super.die(cause);
        if (!this.level().isClientSide() && cause.getEntity() instanceof LivingEntity && this.tier >= 3) {
            this.level().explode(this, this.getX(), this.getY(), this.getZ(), 5.0F, ExplosionInteraction.NONE);
        }
    }

    public SoundEvent getAmbientSound() {
        return SFX.Entity.Imp.IDLE;
    }

    protected SoundEvent getDeathSound() {
        return SFX.Entity.Imp.DEATH;
    }

    protected SoundEvent getHurtSound(DamageSource damageSourceIn) {
        return SFX.Entity.Imp.ATTACK;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypeTags.IS_FIRE)) {
            return false;
        }

        if (source.is(DamageTypeTags.IS_FREEZING) || source.is(DamageTypeTags.IS_LIGHTNING)) {
            amount *= 0.5F;
        }

        amount = this.applyDamageResists(source, amount);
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
        if (this.getAction() == DemonImp.Action.LEAP_LANDING) {
            f += 4.0F;
        }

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

            if (entityIn instanceof Player playerentity) {
                this.maybeDisableShield(playerentity, this.getMainHandItem(), playerentity.isUsingItem() ? playerentity.getUseItem() : ItemStack.EMPTY);
            }

            if (this.level() instanceof net.minecraft.server.level.ServerLevel _sl) { EnchantmentHelper.doPostAttackEffects(_sl, entityIn, this.damageSources().mobAttack(this)); }
            this.setLastHurtMob(entityIn);
            if (this.random.nextFloat() < 0.2F && entityIn instanceof Mob) {
                ((Mob)entityIn).setTarget(this);
            }
        }

        return flag;
    }

    private void maybeDisableShield(Player p_233655_1_, ItemStack p_233655_2_, ItemStack p_233655_3_) {
        if (!p_233655_2_.isEmpty() && !p_233655_3_.isEmpty() && p_233655_2_.getItem() instanceof AxeItem && p_233655_3_.getItem() == Items.SHIELD) {
            float f = 0.25F + EnchantmentHelper.getEnchantmentLevel(this.level().registryAccess().holderOrThrow(net.minecraft.world.item.enchantment.Enchantments.EFFICIENCY), this) * 0.05F;
            if (this.random.nextFloat() < f) {
                p_233655_1_.getCooldowns().addCooldown(Items.SHIELD, 100);
                this.level().broadcastEntityEvent(p_233655_1_, (byte)30);
            }
        }
    }

    @Override
    public CompoundTag getPacketData() {
        return new CompoundTag();
    }

    @Override
    public void handlePacketData(CompoundTag nbt) {
    }

    static {
        SpellRecipe spell = new SpellRecipe(Shapes.PROJECTILE, Components.FIRE_DAMAGE);
        spell.writeToNBT(Nbt.getOrCreateTag(Spell_T1));
        spell = new SpellRecipe(Shapes.PROJECTILE, Components.FROST_DAMAGE);
        spell.getShape().setValue(Attribute.SPEED, 2.0F);
        spell.getComponent(0).setValue(Attribute.DAMAGE, 10.0F);
        spell.addComponent(Components.LIFE_TAP);
        spell.getComponent(1).setValue(Attribute.DURATION, 30.0F);
        spell.setOverrideAffinity(Affinity.ICE);
        spell.writeToNBT(Nbt.getOrCreateTag(Spell_T2));
        spell = new SpellRecipe(Shapes.PROJECTILE, Components.FIRE_DAMAGE);
        spell.getShape().setValue(Attribute.SPEED, 3.0F);
        spell.getComponent(0).setValue(Attribute.DAMAGE, 10.0F);
        spell.addComponent(Components.LIFE_TAP);
        spell.getComponent(1).setValue(Attribute.DURATION, 30.0F);
        spell.addComponent(Components.BACKDRAFT);
        spell.setOverrideAffinity(Affinity.HELLFIRE);
        spell.writeToNBT(Nbt.getOrCreateTag(Spell_T3));
    }

    public enum Action {
        IDLE,
        ATTACKING,
        LEAP_START,
        LEAPING,
        LEAP_LANDING,
        CAST_SPELL;
    }

    public enum AttackAction {
        NONE(0, 0),
        LEFT(10, 14),
        RIGHT(10, 14),
        BITE(10, 14);

        public final int animLength;
        public final int resetTime;

        AttackAction(int animLength, int resetTime) {
            this.animLength = animLength;
            this.resetTime = resetTime;
        }
    }
}
