package com.mna.api.items;

import com.mna.api.recipes.IMARecipe;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import org.apache.commons.lang3.mutable.MutableBoolean;
import org.apache.commons.lang3.mutable.MutableInt;

public interface ITieredItem<T extends Item> {
    int TIER_NOT_CHECKED = -1;
    int TIER_NO_RECIPE = -2;
    String TAG_HIDE_TIER_IN_TOOLTIP = "hideTier";

    void setCachedTier(int var1);

    int getCachedTier();

    default int getTier(Level world, ItemStack stack) {
        if (stack.getEnchantments().size() > 0) {
            return this.resolveTier(world, stack);
        }

        if (this.getCachedTier() == -1) {
            this.setCachedTier(this.resolveTier(world, stack));
        }

        return this.getCachedTier();
    }

    default int resolveTier(Level world, ItemStack stack) {
        List<Recipe<?>> recipes = world.getRecipeManager().getRecipes().parallelStream().map(net.minecraft.world.item.crafting.RecipeHolder::value).filter(r -> {
            if (r == null) {
                return false;
            }

            ItemStack res = r.getResultItem(world.registryAccess());
            return res != null && res.getItem() == this;
        }).collect(Collectors.toList());
        if (recipes.size() == 0) {
            return -2;
        }

        net.minecraft.world.item.enchantment.ItemEnchantments itemEnchantments = stack.getTagEnchantments();
        if (itemEnchantments.size() == 1) {
            recipes = recipes.stream().filter(r -> {
                net.minecraft.world.item.enchantment.ItemEnchantments enchs = r.getResultItem(world.registryAccess()).getTagEnchantments();
                if (enchs.size() != 1) {
                    return false;
                }

                MutableBoolean match = new MutableBoolean(false);
                itemEnchantments.entrySet().forEach(e -> enchs.entrySet().forEach(e2 -> {
                    if (e.getKey().equals(e2.getKey()) && e.getIntValue() == e2.getIntValue()) {
                        match.setTrue();
                    }
                }));
                return match.getValue();
            }).collect(Collectors.toList());
        }

        MutableInt lowest = new MutableInt(-2);
        recipes.stream().sorted((a, b) -> {
            if (a instanceof IMARecipe aR && b instanceof IMARecipe bR) {
                return aR.getTier() < bR.getTier() ? -1 : (aR.getTier() > bR.getTier() ? 1 : 0);
            } else {
                return 0;
            }
        }).findFirst().ifPresent(r -> {
            if (r instanceof IMARecipe mR) {
                lowest.setValue(mR.getTier());
            } else {
                lowest.setValue(0);
            }
        });
        return lowest.getValue();
    }
}
