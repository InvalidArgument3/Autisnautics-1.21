package com.mna.items.constructs.parts.arms;



import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.google.common.collect.ImmutableMultimap.Builder;
import com.mna.api.entities.construct.ConstructCapability;
import com.mna.api.entities.construct.ConstructMaterial;
import com.mna.api.entities.construct.ConstructSlot;
import com.mna.api.entities.construct.ItemConstructPart;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import com.mna.port.TierSorting;
import net.neoforged.neoforge.common.ItemAbility;
import net.neoforged.neoforge.common.ItemAbilities;
import com.mna.port.ItemHelper;

public class ConstructPartHammerArmRight extends ItemConstructPart {
    private final TagKey<Block> blocks = BlockTags.MINEABLE_WITH_PICKAXE;
    protected final float speed;
    private final float attackDamageBaseline;
    private final ItemAttributeModifiers defaultModifiers;

    public ConstructPartHammerArmRight(ConstructMaterial material, float damage, float speed) {
        super(material, ConstructSlot.RIGHT_ARM, 2);
        this.speed = material.getEquivalentTier().getSpeed();
        this.attackDamageBaseline = damage + material.getEquivalentTier().getAttackDamageBonus();
        ItemAttributeModifiers.Builder builder = ItemAttributeModifiers.builder();
        builder.add(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_ID, this.attackDamageBaseline, Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND);
        builder.add(Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_ID, speed, Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND);
        this.defaultModifiers = builder.build();
    }

    @Override
    public ConstructCapability[] getEnabledCapabilities() {
        return new ConstructCapability[]{ConstructCapability.MELEE_ATTACK, ConstructCapability.SMITH, ConstructCapability.MINE};
    }

    @Override
    public float getAttackDamage() {
        return this.getMaterial().getDamageBonus();
    }

    @Override
    public int getAttackSpeedModifier() {
        return 15;
    }

    @Override
    public float getKnockbackBonus() {
        return 2.0F;
    }

    public boolean canPerformAction(ItemStack stack, ItemAbility toolAction) {
        return ItemAbilities.DEFAULT_PICKAXE_ACTIONS.contains(toolAction);
    }

    public float getDestroySpeed(ItemStack p_41004_, BlockState p_41005_) {
        return p_41005_.is(this.blocks) ? this.speed : 1.0F;
    }

    public boolean hurtEnemy(ItemStack p_40994_, LivingEntity p_40995_, LivingEntity p_40996_) {
        p_40994_.hurtAndBreak(2, p_40996_, EquipmentSlot.MAINHAND);
        return true;
    }

    public boolean mineBlock(ItemStack p_40998_, Level p_40999_, BlockState p_41000_, BlockPos p_41001_, LivingEntity p_41002_) {
        if (!p_40999_.isClientSide && p_41000_.getDestroySpeed(p_40999_, p_41001_) != 0.0F) {
            p_40998_.hurtAndBreak(1, p_41002_, EquipmentSlot.MAINHAND);
        }

        return true;
    }

    public ItemAttributeModifiers getDefaultAttributeModifiers() {
        return this.defaultModifiers;
    }

    @Deprecated
    public boolean isCorrectToolForDrops(BlockState p_150816_) {
        if (TierSorting.isTierSorted(this.getMaterial().getEquivalentTier())) {
            return TierSorting.isCorrectTierForDrops(this.getMaterial().getEquivalentTier(), p_150816_) && p_150816_.is(this.blocks);
        } else {
            return !p_150816_.is(this.getMaterial().getEquivalentTier().getIncorrectBlocksForDrops()) && p_150816_.is(this.blocks);
        }
    }

    public boolean isCorrectToolForDrops(ItemStack stack, BlockState state) {
        return state.is(this.blocks) && TierSorting.isCorrectTierForDrops(this.getMaterial().getEquivalentTier(), state);
    }
}
