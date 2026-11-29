package com.mna.entities.summon;

import com.google.common.collect.Multimap;
import com.mna.api.ManaAndArtificeMod;
import com.mna.api.entities.ai.CastSpellAtTargetGoal;
import com.mna.api.spells.base.ISpellDefinition;
import com.mna.api.tools.MATags;
import com.mna.enchantments.framework.EnchantmentInit;
import com.mna.entities.EntityInit;
import com.mna.spells.crafting.SpellRecipe;
import com.mna.tools.InventoryUtilities;
import com.mna.tools.SummonUtils;
import java.util.Arrays;
import java.util.Map;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RangedAttackGoal;
import net.minecraft.world.entity.ai.goal.RangedBowAttackGoal;
import net.minecraft.world.entity.ai.goal.RangedCrossbowAttackGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.CrossbowAttackMob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.monster.AbstractIllager.IllagerArmPose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.entity.IEntityWithComplexSpawn;
import com.mna.port.ItemHelper;

public class GreaterAnimus extends Monster implements IEntityWithComplexSpawn, Enemy, RangedAttackMob, CrossbowAttackMob {
    private final RangedAttackGoal genericRangedGoal = new RangedAttackGoal(this, 1.0, 20, 15.0F);
    private final RangedBowAttackGoal<GreaterAnimus> bowGoal = new RangedBowAttackGoal(this, 1.0, 20, 15.0F);
    private final RangedCrossbowAttackGoal<GreaterAnimus> crossbowGoal = new RangedCrossbowAttackGoal<>(this, 1.0, 20.0F);
    private final MeleeAttackGoal meleeGoal = new MeleeAttackGoal(this, 1.2, false);
    private final CastSpellAtTargetGoal<GreaterAnimus> spellGoal = new CastSpellAtTargetGoal<GreaterAnimus>(this, ItemStack.EMPTY, 0.0, -1, 16.0F, false) {
        @Override
        public void onSpellCast(ISpellDefinition spell) {
            this.getEntity().consumeMana(spell);
        }

        @Override
        public void start() {
            super.start();
            ISpellDefinition recipe = ManaAndArtificeMod.getSpellHelper().parseSpellDefinition(this.spell);
            this.attackTime = this.attackCooldown == -1 ? recipe.getCooldown(null) : this.attackCooldown;
        }
    };
    private static final EntityDataAccessor<Boolean> IS_CHARGING_CROSSBOW = SynchedEntityData.defineId(GreaterAnimus.class, EntityDataSerializers.BOOLEAN);
    private static final String NBT_HELDITEM = "held";
    private static final String NBT_MANA = "mana";
    private ItemStack heldItem;
    private float mana;
    private boolean isSpellCaster = false;

    public GreaterAnimus(EntityType<? extends Monster> type, Level world) {
        super(type, world);
        this.heldItem = ItemStack.EMPTY;
    }

    public GreaterAnimus(Level world, ItemStack stack, float mana) {
        this(EntityInit.GREATER_ANIMUS.get(), world);
        this.heldItem = stack;
        this.mana = mana;
        this.reassessLifeGoals();
    }

    public void reassessLifeGoals() {
        if (this.level() != null && !this.level().isClientSide()) {
            this.goalSelector.removeGoal(this.meleeGoal);
            this.goalSelector.removeGoal(this.bowGoal);
            this.goalSelector.removeGoal(this.spellGoal);
            if (SpellRecipe.stackContainsSpell(this.heldItem)) {
                this.spellGoal.setSpell(this.heldItem);
                this.goalSelector.addGoal(2, this.spellGoal);
                this.isSpellCaster = true;
            } else if (this.heldItem.is(Items.BOW)) {
                int i = 20;
                this.bowGoal.setMinAttackInterval(i);
                this.goalSelector.addGoal(4, this.bowGoal);
            } else if (this.heldItem.is(Items.CROSSBOW)) {
                this.goalSelector.addGoal(4, this.crossbowGoal);
            } else if (MATags.isItemIn(this.heldItem.getItem(), MATags.Items.ANIMUS_BOWS)) {
                this.goalSelector.addGoal(4, this.genericRangedGoal);
            } else {
                this.heldItem.getAttributeModifiers().forEach(EquipmentSlot.MAINHAND, (a, m) -> {
                    try {
                        AttributeInstance ai = this.getAttribute(a);
                        if (ai != null) {
                            ai.addPermanentModifier(m);
                        }
                    } catch (Throwable var4) {
                    }
                });
                this.goalSelector.addGoal(4, this.meleeGoal);
            }
        }
    }

    public static Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.FOLLOW_RANGE, 35.0).add(Attributes.MOVEMENT_SPEED, 0.33F).add(Attributes.ATTACK_DAMAGE, 3.0);
    }

    public boolean hurt(DamageSource pSource, float pAmount) {
        return !pSource.is(DamageTypes.CACTUS)
                && !pSource.is(DamageTypes.DROWN)
                && !pSource.is(DamageTypes.DRY_OUT)
                && !pSource.is(DamageTypes.FALL)
                && !pSource.is(DamageTypes.HOT_FLOOR)
                && !pSource.is(DamageTypes.STARVE)
                && !pSource.is(DamageTypes.SWEET_BERRY_BUSH)
            ? super.hurt(pSource, pAmount)
            : false;
    }

    protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(IS_CHARGING_CROSSBOW, false);
    }

    protected void registerGoals() {
        this.targetSelector.addGoal(0, new HurtByTargetGoal(this));
    }

    public Iterable<ItemStack> getArmorSlots() {
        return Arrays.asList();
    }

    public ItemStack getItemBySlot(EquipmentSlot pSlot) {
        return pSlot != EquipmentSlot.MAINHAND ? ItemStack.EMPTY : this.heldItem;
    }

    public void setItemSlot(EquipmentSlot pSlot, ItemStack pStack) {
        if (pSlot == EquipmentSlot.MAINHAND) {
            this.heldItem = pStack.copy();
        }
    }

    public HumanoidArm getMainArm() {
        return HumanoidArm.LEFT;
    }

        @Override
        public void writeSpawnData(net.minecraft.network.RegistryFriendlyByteBuf buffer) {
        net.minecraft.world.item.ItemStack.OPTIONAL_STREAM_CODEC.encode(buffer, this.heldItem);
    }

        @Override
        public void readSpawnData(net.minecraft.network.RegistryFriendlyByteBuf additionalData) {
        this.heldItem = net.minecraft.world.item.ItemStack.OPTIONAL_STREAM_CODEC.decode(additionalData);
    }

    public void addAdditionalSaveData(CompoundTag pCompound) {
        super.addAdditionalSaveData(pCompound);
        pCompound.putFloat("mana", this.mana);
        if (!this.heldItem.isEmpty()) {
            pCompound.put("held", this.heldItem.saveOptional(net.minecraft.core.RegistryAccess.EMPTY));
        }
    }

    public void readAdditionalSaveData(CompoundTag pCompound) {
        super.readAdditionalSaveData(pCompound);
        this.mana = pCompound.getFloat("mana");
        if (pCompound.contains("held")) {
            this.heldItem = ItemStack.parseOptional(net.minecraft.core.RegistryAccess.EMPTY, pCompound.getCompound("held"));
        }
    }

    public void die(DamageSource pDamageSource) {
        super.die(pDamageSource);
        if (this.isRemoved()) {
            LivingEntity summoner = SummonUtils.getSummoner(this);
            if (!this.heldItem.isEmpty() && summoner != null && summoner instanceof Player) {
                ItemStack dropStack = this.heldItem.copy();
                this.heldItem = ItemStack.EMPTY;
                var enchants = dropStack.getTagEnchantments();
                if ((enchants.getLevel(com.mna.port.Enchants.holder(Enchantments.LOYALTY)) > 0 || enchants.getLevel(EnchantmentInit.RETURNING.asHolder()) > 0) && summoner.isAlive()) {
                    dropStack = InventoryUtilities.mergeToPlayerInvPrioritizeOffhand((Player)summoner, dropStack);
                }

                if (!dropStack.isEmpty()) {
                    ItemEntity entityItem = new ItemEntity(
                        this.level(), this.position().x, this.position().y, this.position().z, dropStack
                    );
                    this.level().addFreshEntity(entityItem);
                }
            }
        }
    }

    public void performRangedAttack(LivingEntity pTarget, float pDistanceFactor) {
        ItemStack itemstack = this.getProjectile(this.getItemInHand(ProjectileUtil.getWeaponHoldingHand(this, item -> item instanceof BowItem)));
        AbstractArrow abstractarrow = this.getArrow(itemstack, pDistanceFactor);
        if (this.getMainHandItem().getItem() instanceof BowItem) {
            abstractarrow = ((BowItem)this.getMainHandItem().getItem()).customArrow(abstractarrow, itemstack, this.getMainHandItem());
        }

        double d0 = pTarget.getX() - this.getX();
        double d1 = pTarget.getY(0.3333333333333333) - abstractarrow.getY();
        double d2 = pTarget.getZ() - this.getZ();
        double d3 = Math.sqrt(d0 * d0 + d2 * d2);
        abstractarrow.shoot(d0, d1 + d3 * 0.2F, d2, 1.6F, 14 - this.level().getDifficulty().getId() * 4);
        this.playSound(SoundEvents.SKELETON_SHOOT, 1.0F, 1.0F / (this.getRandom().nextFloat() * 0.4F + 0.8F));
        this.level().addFreshEntity(abstractarrow);
    }

    protected AbstractArrow getArrow(ItemStack pArrowStack, float pDistanceFactor) {
        return ProjectileUtil.getMobArrow(this, pArrowStack, pDistanceFactor, null);
    }

    public void consumeMana(ISpellDefinition spell) {
        if (!this.level().isClientSide()) {
            this.mana = this.mana - spell.getManaCost();
            if (this.mana <= 0.0F) {
                if (this.level() instanceof net.minecraft.server.level.ServerLevel sl) this.dropAllDeathLoot(sl, this.damageSources().fellOutOfWorld());
                this.remove(RemovalReason.KILLED);
            }
        }
    }

    public void setChargingCrossbow(boolean pIsCharging) {
        this.entityData.set(IS_CHARGING_CROSSBOW, pIsCharging);
    }

    public boolean isChargingCrossbow() {
        return (Boolean)this.entityData.get(IS_CHARGING_CROSSBOW);
    }

    public IllagerArmPose getArmPose() {
        if (this.isChargingCrossbow()) {
            return IllagerArmPose.CROSSBOW_CHARGE;
        }

        if (this.isHolding(is -> is.getItem() instanceof CrossbowItem)) {
            return IllagerArmPose.CROSSBOW_HOLD;
        }

        if (this.isAggressive()) {
            if (this.isSpellCaster) {
                return IllagerArmPose.SPELLCASTING;
            } else {
                return this.isHolding(is -> is.getItem() instanceof BowItem) ? IllagerArmPose.BOW_AND_ARROW : IllagerArmPose.ATTACKING;
            }
        } else {
            return IllagerArmPose.NEUTRAL;
        }
    }

    public void shootCrossbowProjectile(LivingEntity target, ItemStack stack, Projectile projectile, float velocity) {
        if (projectile != null) {
            double dx = target.getX() - this.getX();
            double dy = target.getY(0.3333333333333333) - projectile.getY();
            double dz = target.getZ() - this.getZ();
            projectile.shoot(dx, dy, dz, velocity, 1.6F);
        }
    }

    public void onCrossbowAttackPerformed() {
    }
}
