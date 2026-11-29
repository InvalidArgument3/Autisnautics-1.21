package com.mna.interop.jei.ingredients;

import com.mna.recipes.manaweaving.ManaweavingPattern;
import com.mna.recipes.manaweaving.ManaweavingPatternHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

public class ManaweavePatternIngredient {
    private ResourceLocation pattern;
    private ManaweavingPattern _cached;

    public ManaweavePatternIngredient(ResourceLocation rLoc) {
        this.pattern = rLoc;
    }

    public ManaweavingPattern getPattern(Level world) {
        if (this._cached == null) {
            this._cached = ManaweavingPatternHelper.GetManaweavingRecipe(world, this.pattern);
        }

        return this._cached;
    }

    public ResourceLocation getWeaveId() {
        return this.pattern;
    }

    public ManaweavePatternIngredient copy() {
        return new ManaweavePatternIngredient(this.pattern);
    }
}
