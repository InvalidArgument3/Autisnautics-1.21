package com.mna.guide.recipe;

import com.mna.api.guidebook.RecipeRendererBase;
import com.mna.api.rituals.IRitualReagent;
import com.mna.api.tools.MATags;
import com.mna.capabilities.playerdata.progression.PlayerProgressionProvider;
import com.mna.gui.GuiTextures;
import com.mna.recipes.rituals.RitualRecipe;
import com.mna.recipes.rituals.RitualRecipeHelper;
import com.mna.tools.render.GuiRenderUtils;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.stream.Collectors;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor.ARGB32;
import net.minecraft.world.item.ItemStack;
import org.apache.commons.lang3.mutable.MutableInt;
import com.mna.port.capabilities.Opt;

public class RecipeRitual extends RecipeRendererBase {
    private RitualRecipe pattern;
    static final int POINT_RENDER_SIZE = 13;

    public RecipeRitual(int x, int y) {
        super(x, y);
    }

    @Override
    public void init_internal(ResourceLocation recipeLocation) {
        this.pattern = RitualRecipeHelper.GetRitualRecipe(this.minecraft.level, recipeLocation);
    }

    @Override
    protected ResourceLocation backgroundTexture() {
        return null;
    }

    @Override
    protected void drawForeground(GuiGraphics pGuiGraphics, int x, int y, int mouseX, int mouseY, float partialTicks) {
        if (this.pattern != null) {
            int startX = x + this.width - 54;
            int startY = y + 60;
            int pointSize = (this.width - 80) / this.pattern.getPattern().length;
            int centerOffset = (pointSize - 13) / 2;
            int[][] pData = this.pattern.getPattern();
            IRitualReagent[][] reagents = this.pattern.getReagents();

            for (int i = 0; i < pData.length; i++) {
                for (int j = 0; j < pData[i].length; j++) {
                    if (pData[i][j] != 0) {
                        pGuiGraphics.blit(
                            GuiTextures.Widgets.GUIDE_WIDGETS, startX - j * pointSize - centerOffset, startY + i * pointSize + centerOffset, 13, 0, 13, 13
                        );
                    }
                }
            }

            RenderSystem.enableDepthTest();
            int gridWidth = pData.length * pointSize;
            int gridTop = startY + 1;
            int gridLeft = startX + pointSize - gridWidth - centerOffset - (pointSize - 13) / 2 + 1;

            for (int i = 0; i <= pData.length; i++) {
                GuiRenderUtils.line2d(
                    pGuiGraphics, gridLeft, gridTop + pointSize * i, gridLeft + gridWidth, gridTop + pointSize * i, 0.0F, ARGB32.color(255, 255, 255, 255)
                );
                GuiRenderUtils.line2d(
                    pGuiGraphics, gridLeft + pointSize * i, gridTop, gridLeft + pointSize * i, gridTop + gridWidth, 0.0F, ARGB32.color(255, 255, 255, 255)
                );
            }

            int stackStartX = (int)(this.getX() / this.scale + this.width - 54.0F);
            int stackStartY = (int)(this.getY() / this.scale + 63.0F);
            int stackPointSize = (this.width - 80) / this.pattern.getPattern().length;
            int stackCenterOffset = (pointSize - 13) / 2;

            for (int i = 0; i < reagents.length; i++) {
                for (int j = 0; j < reagents[i].length; j++) {
                    if (reagents[i][j] != null && !reagents[i][j].isDynamic()) {
                        this.renderItemStack(
                            pGuiGraphics,
                            MATags.smartLookupItem(reagents[i][j].getResourceLocation()).stream().map(item -> new ItemStack(item)).collect(Collectors.toList()),
                            stackStartX - (int)Math.floor(1.0F * this.scale) - j * stackPointSize - stackCenterOffset,
                            stackStartY - (int)Math.ceil(3.0F * this.scale) + i * stackPointSize + stackCenterOffset,
                            1.0F
                        );
                    }
                }
            }

            int tier = this.pattern.getTier();
            MutableInt playerTier = new MutableInt(0);
            Opt.of(PlayerProgressionProvider.get(this.minecraft.player)).ifPresent(p -> playerTier.setValue(p.getTier()));
            int color = tier <= playerTier.getValue() ? ARGB32.color(255, 0, 128, 0) : ARGB32.color(255, 255, 0, 0);
            Component name = Component.translatable(this.pattern.getId().toString());
            Component tierPrompt = Component.translatable("gui.mna.item-tier", new Object[]{tier});
            String patternSize = String.format("%dx%d", this.pattern.getPattern().length, this.pattern.getPattern().length);
            int stringWidth = this.minecraft.font.width(name);
            int textX = x + this.width / 2 - stringWidth / 2;
            int textY = y + 5;
            pGuiGraphics.drawString(this.minecraft.font, name, textX, textY, ARGB32.color(255, 255, 255, 255), false);
            pGuiGraphics.drawString(
                this.minecraft.font, tierPrompt, x + this.width / 2 - this.minecraft.font.width(tierPrompt) / 2, y + 15, color, false
            );
            pGuiGraphics.drawString(
                this.minecraft.font, patternSize, x + this.width / 2 - this.minecraft.font.width(patternSize) / 2, y + 35, 4210752, false
            );
            if (this.pattern.getFactionRequirement() != null) {
                int xPadding = 3;
                this.renderFactionIcon(pGuiGraphics, this.pattern.getFactionRequirement(), textX + stringWidth + xPadding, textY);
            }
        }
    }

    @Override
    public int getTier() {
        return this.pattern != null ? this.pattern.getTier() : 1;
    }
}
