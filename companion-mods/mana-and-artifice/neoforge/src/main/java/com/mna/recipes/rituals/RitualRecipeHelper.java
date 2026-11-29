package com.mna.recipes.rituals;

import com.mna.recipes.RecipeInit;
import java.util.Collection;
import java.util.Optional;
import java.util.stream.Collectors;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

public class RitualRecipeHelper {
    public static RitualRecipe GetRitualRecipe(Level world, ResourceLocation rLoc) {
        if (world == null) {
            return null;
        }

        Optional<RitualRecipe> recipe = world.getRecipeManager()
            .getAllRecipesFor(RecipeInit.RITUAL_TYPE.get())
            .stream()
            .filter(r -> r.id().toString().equals(rLoc.toString()))
            .map(net.minecraft.world.item.crafting.RecipeHolder::value)
            .findFirst();
        return recipe.isPresent() ? recipe.get() : null;
    }

    public static Collection<RitualRecipe> getAllRituals(Level world) {
        return world.getRecipeManager().getAllRecipesFor(RecipeInit.RITUAL_TYPE.get())
            .stream()
            .map(net.minecraft.world.item.crafting.RecipeHolder::value)
            .sorted((c1, c2) -> c2.getLowerBound() - c1.getLowerBound())
            .collect(Collectors.toList());
    }
}
