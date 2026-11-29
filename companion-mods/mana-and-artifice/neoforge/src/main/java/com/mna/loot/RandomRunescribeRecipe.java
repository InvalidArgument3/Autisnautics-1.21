package com.mna.loot;


import com.mojang.serialization.MapCodec;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import com.mna.items.ItemInit;
import com.mna.items.runes.RunescribingRecipePaper;
import com.mna.recipes.RecipeInit;
import com.mna.recipes.runeforging.RunescribingRecipe;
import java.util.List;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.LootItemConditionalFunction;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctionType;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctions;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

public class RandomRunescribeRecipe extends LootItemConditionalFunction {
    protected RandomRunescribeRecipe(List<LootItemCondition> conditionsIn) {
        super(conditionsIn);
    }

    protected ItemStack run(ItemStack stack, LootContext context) {
        ItemStack mwRecipe = new ItemStack(ItemInit.RECIPE_SCRAP_RUNESCRIBING.get());
        List<RunescribingRecipe> patterns = context.getLevel().getRecipeManager().getAllRecipesFor(RecipeInit.RUNESCRIBING_TYPE.get()).stream().map(net.minecraft.world.item.crafting.RecipeHolder::value).toList();
        if (patterns.size() == 0) {
            return ItemStack.EMPTY;
        }

        RunescribingRecipePaper.setRecipe(mwRecipe, patterns.get((int)(Math.random() * patterns.size())));
        return mwRecipe;
    }

    public LootItemFunctionType getType() {
        return LootItemFunctions.SET_CONTENTS;
    }

    public static final MapCodec<RandomRunescribeRecipe> CODEC = com.mojang.serialization.codecs.RecordCodecBuilder.mapCodec(inst -> commonFields(inst).apply(inst, RandomRunescribeRecipe::new));
}
