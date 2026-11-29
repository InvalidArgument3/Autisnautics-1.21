package com.mna.recipes.manaweaving;

import com.google.gson.JsonObject;
import com.mna.ManaAndArtifice;
import com.mna.recipes.AMRecipeBaseSerializer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

public class ManaweaveCacheEffectSerializer extends AMRecipeBaseSerializer<ManaweaveCacheEffect> {
    public ManaweaveCacheEffect readExtra(ResourceLocation recipeId, JsonObject json) {
        ManaweaveCacheEffect recipe = new ManaweaveCacheEffect(recipeId);
        recipe.parseJSON(json);
        return recipe;
    }

    public ManaweaveCacheEffect readExtra(ResourceLocation recipeId, FriendlyByteBuf buffer) {
        try {
            ManaweaveCacheEffect recipe = new ManaweaveCacheEffect(recipeId);
            recipe.setEffect(buffer.readResourceLocation());
            recipe.setDurationMin(buffer.readInt());
            recipe.setDurationMax(buffer.readInt());
            recipe.setMagnitude(buffer.readInt());
            return recipe;
        } catch (Exception e) {
            ManaAndArtifice.LOGGER.error("Error reading manaweave cache effect recipe from packet.", e);
            throw e;
        }
    }

    public void writeExtra(FriendlyByteBuf buffer, ManaweaveCacheEffect recipe) {
        try {
            buffer.writeResourceLocation(recipe.getEffect());
            buffer.writeInt(recipe.getDurationMin());
            buffer.writeInt(recipe.getDurationMax());
            buffer.writeInt(recipe.getMagnitude());
        } catch (Exception e) {
            ManaAndArtifice.LOGGER.error("Error writing manaweave cache effect recipe to packet.", e);
            throw e;
        }
    }
}
