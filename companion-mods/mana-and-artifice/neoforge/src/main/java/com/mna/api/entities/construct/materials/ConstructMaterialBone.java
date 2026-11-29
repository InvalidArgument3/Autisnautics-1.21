package com.mna.api.entities.construct.materials;

import com.mna.api.entities.construct.ConstructCapability;
import com.mna.api.entities.construct.ConstructMaterial;
import com.mna.api.entities.construct.ConstructSlot;
import com.mna.api.entities.construct.IConstruct;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.Tiers;
import com.mna.port.ItemHelper;

public class ConstructMaterialBone extends ConstructMaterial {
    public static final ResourceLocation texture = ResourceLocation.fromNamespaceAndPath("mna", "textures/entity/animated_construct/stone.png");

    @Override
    public int getHealth() {
        return 5;
    }

    @Override
    public float getBuoyancy() {
        return 1.0F;
    }

    @Override
    public float getSpeed() {
        return 0.13F;
    }

    @Override
    public ResourceLocation getTexture() {
        return texture;
    }

    @Override
    public float getExplosionResistance() {
        return 0.0F;
    }

    @Override
    public float getKnockbackResistance() {
        return 0.0F;
    }

    @Override
    public Tier getEquivalentTier() {
        return Tiers.IRON;
    }

    @Override
    public List<ItemStack> getDeathLootMaterialDrops(IConstruct<?> constrcut, DamageSource source) {
        List<Item> items = new ArrayList<>();
        items.add(Items.BONE);
        return items != null && items.size() > 0 ? Arrays.asList(new ItemStack(items.get((int)(Math.random() * items.size())), 3)) : Arrays.asList();
    }

    @Override
    public float getCooldownMultiplierFor(ConstructCapability action) {
        return 0.9F;
    }

    @Override
    public int getArmorBonus(ConstructSlot slot) {
        return 4;
    }

    @Override
    public int getToughnessBonus(ConstructSlot slot) {
        return 1;
    }

    @Override
    public float getDamageBonus() {
        return 3.0F;
    }

    @Override
    public int getIntelligenceBonus() {
        return 8;
    }

    @Override
    public int getManaStorage() {
        return 500;
    }

    @Override
    public float getRangedDamageBonus() {
        return 3.0F;
    }

    @Override
    public float getRangedManaCost() {
        return 25.0F;
    }

    @Override
    public ResourceLocation getId() {
        return ResourceLocation.fromNamespaceAndPath("mna", "bone");
    }

    @Override
    public int getBackpackCapacityBoost() {
        return 8;
    }

    @Override
    public int getCastingTierEquivalent() {
        return 3;
    }
}
