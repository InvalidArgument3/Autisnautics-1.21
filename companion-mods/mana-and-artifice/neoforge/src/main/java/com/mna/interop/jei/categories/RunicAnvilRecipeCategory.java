package com.mna.interop.jei.categories;

import com.mna.api.capabilities.IPlayerProgression;
import com.mna.api.tools.MATags;
import com.mna.blocks.BlockInit;
import com.mna.capabilities.playerdata.progression.PlayerProgressionProvider;
import com.mna.gui.GuiTextures;
import com.mna.interop.jei.MARecipeTypes;
import com.mna.recipes.RecipeByproduct;
import com.mna.recipes.runeforging.RuneforgingRecipe;
import com.mna.tools.render.GuiRenderUtils;
import com.mojang.blaze3d.systems.RenderSystem;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FastColor.ARGB32;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import com.mna.port.capabilities.Opt;

public class RunicAnvilRecipeCategory implements IRecipeCategory<RuneforgingRecipe> {
    private final IDrawable background;
    private final IDrawable icon;
    private final String localizedName;
    private int xSize = 152;
    private int ySize = 177;

    public RunicAnvilRecipeCategory(IGuiHelper guiHelper) {
        this.background = guiHelper.drawableBuilder(GuiTextures.Jei.RUNESMITHING, 0, 0, this.xSize, this.ySize).setTextureSize(152, 177).build();
        this.localizedName = I18n.get("gui.mna.jei.runesmithing", new Object[0]);
        this.icon = guiHelper.createDrawableIngredient(VanillaTypes.ITEM_STACK, new ItemStack(BlockInit.RUNIC_ANVIL.get()));
    }

    public RecipeType<RuneforgingRecipe> getRecipeType() {
        return MARecipeTypes.RUNEFORGING;
    }

    public Component getTitle() {
        return Component.translatable(this.localizedName);
    }

    public IDrawable getBackground() {
        return this.background;
    }

    public IDrawable getIcon() {
        return this.icon;
    }

    public void setRecipe(IRecipeLayoutBuilder builder, RuneforgingRecipe recipe, IFocusGroup focuses) {
        builder.addSlot(RecipeIngredientRole.INPUT, 33, 41)
            .addIngredients(Ingredient.of(MATags.smartLookupItem(recipe.getMaterial()).stream().map(ix -> new ItemStack(ix))));
        builder.addSlot(RecipeIngredientRole.INPUT, 33, 72)
            .addIngredients(Ingredient.of(MATags.smartLookupItem(recipe.getPatternResource()).stream().map(ix -> new ItemStack(ix))));
        builder.addSlot(RecipeIngredientRole.OUTPUT, 122, 60).addIngredient(VanillaTypes.ITEM_STACK, recipe.getResultItem());
        int byproductX = this.xSize / 2 + 33;
        int byproductY = 88;
        int byproductCount = Math.min(recipe.getByproducts().size(), 2);

        for (int i = 0; i < byproductCount; i++) {
            builder.addSlot(RecipeIngredientRole.OUTPUT, byproductX, byproductY)
                .addIngredients(Ingredient.of(((RecipeByproduct)recipe.getByproducts().get(i)).getItems().stream()));
            byproductY += 19;
        }
    }

    public void draw(RuneforgingRecipe recipe, IRecipeSlotsView recipeSlotsView, GuiGraphics pGuiGraphics, double mouseX, double mouseY) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.font != null) {
            int tier = recipe.getTier();
            int playerTier = (Opt.of(PlayerProgressionProvider.get(mc.player)).resolve().get()).getTier();
            int color = tier <= playerTier ? ARGB32.color(255, 0, 128, 0) : ARGB32.color(255, 255, 0, 0);
            Component name = Component.translatable(recipe.getResultItem().getDescriptionId().toString());
            Component tierPrompt = Component.translatable("gui.mna.item-tier", new Object[]{tier});
            int stringWidth = mc.font.width(name);
            int textX = this.xSize / 2 - stringWidth / 2;
            int textY = 5;
            pGuiGraphics.drawString(mc.font, name, textX, textY, ARGB32.color(255, 255, 255, 255), false);
            pGuiGraphics.drawString(mc.font, tierPrompt, this.xSize / 2 - mc.font.width(tierPrompt) / 2, 15, color, false);
            GuiRenderUtils.renderFactionIcon(pGuiGraphics, recipe.getFactionRequirement(), textX + stringWidth + 3, textY);
            GuiRenderUtils.renderByproducts(pGuiGraphics, this.xSize / 2 + 29, 86, recipe, false);
            String hits = String.format("x %d", recipe.getHits());
            pGuiGraphics.drawString(
                mc.font,
                I18n.get(hits, new Object[0]),
                this.xSize / 2 - mc.font.width(hits) / 2 + 10,
                65,
                ARGB32.color(255, 71, 71, 71),
                false
            );
            RenderSystem.enableBlend();
        }
    }
}
