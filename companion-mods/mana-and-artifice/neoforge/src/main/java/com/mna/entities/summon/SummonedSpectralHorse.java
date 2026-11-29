package com.mna.entities.summon;

import com.mna.tools.SummonUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.common.NeoForgeMod;

public class SummonedSpectralHorse extends AbstractHorse {
    public SummonedSpectralHorse(EntityType<? extends AbstractHorse> type, Level worldIn) {
        super(type, worldIn);
    }

    public static Builder getGlobalAttributes() {
        return LivingEntity.createLivingAttributes().add(Attributes.FOLLOW_RANGE, 16.0).add(Attributes.ATTACK_KNOCKBACK).add(Attributes.JUMP_STRENGTH, 1.25);
    }

    protected void randomizeAttributes(RandomSource randomSource) {
        this.getAttribute(Attributes.MAX_HEALTH).setBaseValue(20.0);
        this.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.35F);
        this.getAttribute(Attributes.JUMP_STRENGTH).setBaseValue(1.25);
        this.getAttribute(Attributes.GRAVITY).setBaseValue(0.05F);
    }

    public float maxUpStep() {
        return 1.75F;
    }

    public void openCustomInventoryScreen(Player pPlayer) {
    }

    public boolean canBreed() {
        return false;
    }

    protected boolean canParent() {
        return false;
    }

    public boolean shouldDropExperience() {
        return false;
    }

    @Override
    public boolean canDrownInFluidType(net.neoforged.neoforge.fluids.FluidType type) {
        return false;
    }

    public boolean canStandOnFluid(FluidState p_204042_) {
        return p_204042_.is(Fluids.WATER) && this.getForward().y > -0.2F && !this.isUnderWater();
    }

    protected float getWaterSlowDown() {
        return 1.0F;
    }

    public boolean canHoldItem(ItemStack stack) {
        return false;
    }

    public boolean canMate(Animal otherAnimal) {
        return false;
    }

    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (player == SummonUtils.getSummoner(this)) {
            this.doPlayerRide(player);
            return InteractionResult.SUCCESS;
        } else {
            return InteractionResult.FAIL;
        }
    }

    public boolean causeFallDamage(float p_149499_, float p_149500_, DamageSource p_149501_) {
        return false;
    }

    protected void playStepSound(BlockPos pos, BlockState blockIn) {
    }

    protected void playJumpSound() {
    }
}
