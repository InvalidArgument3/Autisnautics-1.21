package com.mna.recipes;

import com.google.common.collect.ImmutableList;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mna.Registries;
import com.mna.api.faction.IFaction;
import com.mna.api.recipes.IMARecipe;
import java.util.ArrayList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CustomRecipe;

public abstract class AMRecipeBase extends CustomRecipe implements IMARecipe {
    protected int tier = 1;
    protected IFaction requiredFaction = null;
    protected ImmutableList<RecipeByproduct> byproducts = ImmutableList.of();
    /** 1.21.1 recipes have no id any more (they live in a RecipeHolder); the mod still needs one. */
    protected ResourceLocation id;

    public AMRecipeBase(ResourceLocation idIn) {
        super(CraftingBookCategory.MISC);
        this.id = idIn;
    }

    public void setId(ResourceLocation idIn) {
        this.id = idIn;
    }

    public static void syncFromRecipeManager(net.minecraft.world.item.crafting.RecipeManager manager) {
        if (manager == null) {
            return;
        }
        com.mna.recipes.manaweaving.ManaweavingPatternSerializer.ALL_RECIPES.clear();
        com.mna.recipes.manaweaving.ManaweavingRecipeSerializer.ALL_RECIPES.clear();
        com.mna.recipes.manaweaving.TransmutationRecipeSerializer.ALL_RECIPES.clear();
        com.mna.recipes.runeforging.RunescribingRecipeSerializer.ALL_RECIPES.clear();
        com.mna.tools.manaweave.RecognitionEngine.instance.clearTrainingData();
        for (net.minecraft.world.item.crafting.RecipeHolder<?> holder : manager.getRecipes()) {
            if (holder.value() instanceof AMRecipeBase base) {
                ResourceLocation realId = holder.id();
                base.setId(realId);
                if (base instanceof com.mna.recipes.manaweaving.ManaweavingPattern p) {
                    com.mna.recipes.manaweaving.ManaweavingPatternSerializer.ALL_RECIPES.put(realId, p);
                    byte[][] pat = p.get();
                    if (pat != null && pat.length == 11) {
                        com.mna.tools.manaweave.RecognitionEngine.instance.registerTrainingDataSample(realId, pat);
                    }
                } else if (base instanceof com.mna.recipes.manaweaving.ManaweavingRecipe r) {
                    com.mna.recipes.manaweaving.ManaweavingRecipeSerializer.ALL_RECIPES.put(realId, r);
                } else if (base instanceof com.mna.recipes.manaweaving.TransmutationRecipe r) {
                    com.mna.recipes.manaweaving.TransmutationRecipeSerializer.ALL_RECIPES.put(realId, r);
                } else if (base instanceof com.mna.recipes.runeforging.RunescribingRecipe r) {
                    com.mna.recipes.runeforging.RunescribingRecipeSerializer.ALL_RECIPES.put(realId, r);
                }
            }
        }
    }

    @Override
    public ResourceLocation getRegistryId() {
        return this.id;
    }

    /** 1.20.1 {@code Recipe#getId()} stood in for this everywhere in the mod. */
    public ResourceLocation getId() {
        return this.id;
    }

    public final void parseJSON(JsonObject object) {
        this.parseExtraJson(object);
        if (object.has("tier")) {
            this.tier = object.get("tier").getAsInt();
        }

        if (object.has("requiredFaction")) {
            ResourceLocation factionRLoc = ResourceLocation.parse(object.get("requiredFaction").getAsString());
            this.setRequiredFaction(factionRLoc);
        }

        if (object.has("byproducts")) {
            JsonArray byproductArray = object.get("byproducts").getAsJsonArray();
            ArrayList<RecipeByproduct> parsedByproducts = new ArrayList<>();
            byproductArray.forEach(elem -> {
                if (elem instanceof JsonObject) {
                    RecipeByproduct byproduct = RecipeByproduct.FromJSON((JsonObject)elem);
                    if (byproduct != null) {
                        parsedByproducts.add(byproduct);
                    }
                }
            });
            this.byproducts = ImmutableList.copyOf(parsedByproducts);
        }

        this.runValidation();
    }

    public final ArrayList<ItemStack> rollByproducts(RandomSource randomSource) {
        return this.rollByproducts(randomSource, 1);
    }

    public final ArrayList<ItemStack> rollByproducts(RandomSource randomSource, int stackSize) {
        ArrayList<ItemStack> byproductRolls = new ArrayList<>();
        this.byproducts.forEach(bp -> {
            for (int i = 0; i < bp.getRolls() * stackSize; i++) {
                if (randomSource.nextFloat() <= bp.getChance()) {
                    int numItems = bp.getItems().size();
                    int idx = randomSource.nextInt(numItems);
                    ItemStack selected = bp.getItems().get(idx);
                    byproductRolls.add(selected.copy());
                }
            }
        });
        return byproductRolls;
    }

    public final ImmutableList<RecipeByproduct> getByproducts() {
        return this.byproducts;
    }

    protected abstract void parseExtraJson(JsonObject var1);

    @Override
    public final int getTier() {
        return this.tier;
    }

    @Override
    public abstract ItemStack getGuiRepresentationStack();

    public ItemStack getResultItem(RegistryAccess pRegistryAccess) {
        return this.getResultItem();
    }

    public IFaction getFactionRequirement() {
        return this.requiredFaction;
    }

    public void setRequiredFaction(ResourceLocation factionID) {
        this.requiredFaction = Registries.Factions.get().getValue(factionID);
    }

    protected void runValidation() {
    }
}
