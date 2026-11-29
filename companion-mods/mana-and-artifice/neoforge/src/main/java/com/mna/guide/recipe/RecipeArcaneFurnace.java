package com.mna.guide.recipe;

import com.mna.api.guidebook.RecipeRendererBase;
import com.mna.capabilities.playerdata.progression.PlayerProgressionProvider;
import com.mna.gui.GuiTextures;
import com.mna.recipes.arcanefurnace.ArcaneFurnaceRecipe;
import java.util.Optional;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor.ARGB32;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import org.apache.commons.lang3.mutable.MutableInt;
import net.minecraft.core.registries.BuiltInRegistries;
import com.mna.port.capabilities.Opt;

public class RecipeArcaneFurnace extends RecipeRendererBase {
    private ArcaneFurnaceRecipe recipe;

    public RecipeArcaneFurnace(int xIn, int yIn) {
        super(xIn, yIn);
    }

    @Override
    protected void drawForeground(GuiGraphics pGuiGraphics, int x, int y, int mouseX, int mouseY, float partialTicks) {
        if (this.recipe != null) {
            Item input = BuiltInRegistries.ITEM.get(this.recipe.getInputItem());
            Item output = BuiltInRegistries.ITEM.get(this.recipe.getOutputItem());
            if (input != null) {
                this.renderItemStack(
                    pGuiGraphics, new ItemStack(input), (int)(this.getX() / this.scale + 27.0F), (int)(this.getY() / this.scale + 69.0F), 2.0F
                );
            }

            if (output != null) {
                this.renderItemStack(
                    pGuiGraphics, new ItemStack(output), (int)(this.getX() / this.scale + 159.0F), (int)(this.getY() / this.scale + 69.0F), 2.0F
                );
            }

            this.renderByproducts(pGuiGraphics, this.getWidth() / 2 - 23, 50, this.recipe);
            int tier = this.recipe.getTier();
            MutableInt playerTier = new MutableInt(0);
            Opt.of(PlayerProgressionProvider.get(this.minecraft.player)).ifPresent(p -> playerTier.setValue(p.getTier()));
            int color = tier <= playerTier.getValue() ? ARGB32.color(255, 0, 128, 0) : ARGB32.color(255, 255, 0, 0);
            Component name = Component.translatable(this.recipe.getResultItem().getDescriptionId().toString());
            Component tierPrompt = Component.translatable("gui.mna.item-tier", new Object[]{tier});
            int stringWidth = this.minecraft.font.width(name);
            int textX = x + this.width / 2 - stringWidth / 2;
            int textY = y + 5;
            pGuiGraphics.drawString(this.minecraft.font, name, textX, textY, ARGB32.color(255, 255, 255, 255), false);
            pGuiGraphics.drawString(
                this.minecraft.font, tierPrompt, x + this.width / 2 - this.minecraft.font.width(tierPrompt) / 2, y + 15, color, false
            );
            if (this.recipe.getFactionRequirement() != null) {
                int xPadding = 3;
                this.renderFactionIcon(pGuiGraphics, this.recipe.getFactionRequirement(), textX + stringWidth + xPadding, textY);
            }
        }
    }

    @Override
    protected ResourceLocation backgroundTexture() {
        return GuiTextures.Recipe.RUNEFORGE;
    }

    @Override
    public void init_internal(ResourceLocation recipeLocation) {
        Optional<? extends Recipe<?>> pattern = this.minecraft.level.getRecipeManager().byKey(recipeLocation).map(net.minecraft.world.item.crafting.RecipeHolder::value);
        if (pattern.isPresent() && pattern.get() instanceof ArcaneFurnaceRecipe) {
            this.recipe = (ArcaneFurnaceRecipe)pattern.get();
        }
    }

    @Override
    public int getTier() {
        return this.recipe != null ? this.recipe.getTier() : 1;
    }
}
