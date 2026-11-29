package com.mna.gui.widgets;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import com.mna.port.SheetImageButton;
import net.minecraft.client.gui.components.Button.OnPress;
import net.minecraft.resources.ResourceLocation;

public class ImageButtonWithAlphaBlend extends SheetImageButton {
    public ImageButtonWithAlphaBlend(
        int pX,
        int pY,
        int pWidth,
        int pHeight,
        int pXTexStart,
        int pYTexStart,
        int pYDiffTex,
        ResourceLocation pResourceLocation,
        int pTextureWidth,
        int pTextureHeight,
        OnPress pOnPress
    ) {
        super(pX, pY, pWidth, pHeight, pXTexStart, pYTexStart, pYDiffTex, pResourceLocation, pTextureWidth, pTextureHeight, pOnPress);
    }

    public void renderWidget(GuiGraphics pGuiGraphics, int pMouseX, int pMouseY, float pPartialTick) {
        RenderSystem.enableBlend();
        super.renderWidget(pGuiGraphics, pMouseX, pMouseY, pPartialTick);
        RenderSystem.disableBlend();
    }
}
