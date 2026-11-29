package com.mna.gui.item;

import com.google.common.collect.Lists;
import com.mna.gui.GuiTextures;
import com.mna.gui.base.GuiJEIDisable;
import com.mna.gui.containers.item.ContainerSpellRecipe;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FastColor.ARGB32;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag.Default;

public class GuiSpellRecipe extends GuiJEIDisable<ContainerSpellRecipe> {
    private static final int ITEMSTACK_WIDTH = 16;
    private static final int CYCLE_TICKS = 40;

    public GuiSpellRecipe(ContainerSpellRecipe screenContainer, Inventory inv, Component titleIn) {
        super(screenContainer, inv, titleIn);
        this.imageWidth = 213;
        this.imageHeight = 256;
    }

    protected void renderBg(GuiGraphics pGuiGraphics, float pPartialTick, int pMouseX, int pMouseY) {
        super.renderBackground(pGuiGraphics, 0, 0, 0);
        int i = this.leftPos;
        int j = this.topPos;
        pGuiGraphics.blit(GuiTextures.Items.SPELL_RECIPE, i, j, 0.0F, 0.0F, this.imageWidth, this.imageHeight, 256, 256);
        int x = this.leftPos + 6;
        int y = this.topPos + 24 + 9;
        int column_width = 24;

        for (List<ItemStack> stacks : ((ContainerSpellRecipe)this.menu).getReagents()) {
            this.renderItemStack(pGuiGraphics, stacks, x, y, pMouseX, pMouseY, 1.0F);
            x += 16 + column_width;
            if (x >= this.leftPos + this.imageWidth - 16 - column_width) {
                y += 19;
                x = this.leftPos + 6;
            }
        }
    }

    protected void renderLabels(GuiGraphics pGuiGraphics, int pMouseX, int pMouseY) {
        int y = 10;
        String rawText = Component.translatable("item.mna.enchanted_vellum.subtitle").getString();

        for (FormattedText itp : this.font.getSplitter().splitLines(rawText, this.imageWidth - 10, Style.EMPTY)) {
            pGuiGraphics.drawString(this.font, itp.getString(), 8, y, ARGB32.color(255, 71, 71, 71), false);
            y += 9;
        }
    }

    protected final int renderItemStack(GuiGraphics pGuiGraphics, List<ItemStack> stackToRender, int x, int y, int mouseX, int mouseY, float scale) {
        if (stackToRender != null && stackToRender.size() != 0) {
            ItemStack stack = this.getCurrentIndex(stackToRender);
            pGuiGraphics.renderItem(stack, x, y);
            StringBuilder sb = new StringBuilder();
            sb.append(" x ");
            sb.append(stack.getCount());
            pGuiGraphics.drawString(this.font, sb.toString(), x + 16, y + 3, ARGB32.color(255, 71, 71, 71), false);
            int adjustedX = (int)(x * scale + 16.0F * scale);
            int adjustedY = (int)(y * scale + 16.0F * scale);
            if (adjustedX >= mouseX && adjustedX <= mouseX + 16.0F * scale && adjustedY >= mouseY && adjustedY <= mouseY + 16.0F * scale) {
                List<Component> toolTip = stack.getTooltipLines(net.minecraft.world.item.Item.TooltipContext.EMPTY, null, Default.NORMAL);
                if (toolTip != null) {
                    pGuiGraphics.renderTooltip(this.font, Lists.transform(toolTip, Component::getVisualOrderText), (int)(mouseX / scale), (int)(mouseY / scale));
                }
            }

            return x + 16 + this.font.width(sb.toString());
        } else {
            return 0;
        }
    }

    private ItemStack getCurrentIndex(List<ItemStack> stacks) {
        return stacks.size() == 1 ? stacks.get(0) : stacks.get((int)(this.minecraft.level.getGameTime() / 40L % stacks.size()));
    }
}
